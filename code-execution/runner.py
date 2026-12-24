#!/usr/bin/env python3
"""Runs untrusted Java/Python in throwaway Docker containers. Deploy on its own host.

POST /run  {"language": "python"|"java", "code": str, "inputs": [str], "timeLimitMs": int}
Header     X-Exec-Token: $EXEC_TOKEN
The expected outputs are never sent here; the backend does the comparison.
"""
import hmac, json, os, shlex, shutil, subprocess, tempfile, threading, time, uuid
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

TOKEN = os.environ.get("EXEC_TOKEN", "")
IMAGES = {"python": os.environ.get("PYTHON_IMAGE", "python:3.12-alpine"),
          "java": os.environ.get("JAVA_IMAGE", "eclipse-temurin:21-jdk")}
PYTHON = os.environ.get("PYTHON_CMD", "python3")
JAVA_HOME = os.environ.get("JAVA_BIN_DIR", "/opt/java/openjdk/bin")
RUNTIME = os.environ.get("DOCKER_RUNTIME", "")          # "runsc" to use gVisor
EXTRA = shlex.split(os.environ.get("EXEC_EXTRA_ARGS", ""))  # used by local tests only
OUTPUT_LIMIT = 64 * 1024
SLOTS = threading.BoundedSemaphore(int(os.environ.get("EXEC_CONCURRENCY", "2")))


def docker_args(name, image, workdir, writable):
    args = ["docker", "run", "--rm", "-i", "--name", name, "--pull", "never",
            "--network", "none", "--memory", "256m", "--memory-swap", "256m", "--cpus", "1",
            "--pids-limit", "64", "--cap-drop", "ALL", "--security-opt", "no-new-privileges",
            "--read-only", "--tmpfs", "/tmp:rw,size=16m", "--user", "65534:65534",
            "--ulimit", "fsize=8000000", "--log-driver", "none",
            "-v", f"{workdir}:/work:{'rw' if writable else 'ro'}", "-w", "/work"]
    if RUNTIME:
        args += ["--runtime", RUNTIME]
    return args + EXTRA + [image]


def execute(image, command, workdir, stdin, seconds, writable=False):
    """Returns (status, stdout, stderr, millis). Output and time are both capped."""
    name = "exec-" + uuid.uuid4().hex
    started = time.monotonic()
    with tempfile.TemporaryFile() as source:
        source.write(stdin.encode())
        source.seek(0)
        proc = subprocess.Popen(docker_args(name, image, workdir, writable) + command,
                                stdin=source, stdout=subprocess.PIPE, stderr=subprocess.PIPE)
    out, err, flooded = bytearray(), bytearray(), threading.Event()

    def kill():
        # Stop the attached client first: removal can block while its output stream is still open.
        proc.kill()
        subprocess.run(["docker", "rm", "-f", name], capture_output=True, timeout=30)

    def drain(pipe, into):
        while chunk := pipe.read1(8192):
            into.extend(chunk[:OUTPUT_LIMIT - len(into)])
            if len(into) >= OUTPUT_LIMIT and not flooded.is_set():
                flooded.set()
                threading.Thread(target=kill, daemon=True).start()  # keep draining meanwhile

    readers = [threading.Thread(target=drain, args=a, daemon=True)
               for a in ((proc.stdout, out), (proc.stderr, err))]
    for r in readers:
        r.start()
    timed_out = False
    try:
        proc.wait(timeout=seconds)
    except subprocess.TimeoutExpired:
        timed_out = True
        kill()
        proc.wait()
    for r in readers:
        r.join(timeout=5)
    proc.stdout.close()
    proc.stderr.close()
    if flooded.is_set() or timed_out:
        # The killed client can leave the container running; make sure it is gone.
        subprocess.run(["docker", "rm", "-f", name], capture_output=True, timeout=30)
    millis = int((time.monotonic() - started) * 1000)
    if flooded.is_set():
        status = "OUTPUT_LIMIT"
    elif timed_out:
        status = "TIME_LIMIT"
    elif proc.returncode == 137:
        status = "MEMORY_LIMIT"
    elif proc.returncode != 0:
        status = "RUNTIME_ERROR"
    else:
        status = "OK"
    return status, out.decode(errors="replace"), err.decode(errors="replace")[:4000], millis


def judge(language, code, inputs, time_limit_ms):
    # Container start-up counts against the wall clock, so allow for it.
    seconds = time_limit_ms / 1000 + float(os.environ.get("STARTUP_ALLOWANCE_S", "2"))
    workdir = tempfile.mkdtemp(prefix="job-")
    try:
        os.chmod(workdir, 0o777)
        filename = "Main.java" if language == "java" else "main.py"
        with open(os.path.join(workdir, filename), "w", encoding="utf-8") as f:
            f.write(code)
        os.chmod(os.path.join(workdir, filename), 0o644)
        if language == "java":
            status, out, err, _ = execute(IMAGES["java"], [f"{JAVA_HOME}/javac", "-J-Xmx160m", "-d", "/work", "Main.java"],
                                          workdir, "", 30, writable=True)
            if status != "OK":
                return {"compileError": (err or out or status)[:4000], "results": []}
            command = [f"{JAVA_HOME}/java", "-Xmx128m", "-Xss16m", "-XX:+UseSerialGC", "-cp", "/work", "Main"]
        else:
            command = [PYTHON, "-I", "-B", "main.py"]
        results = []
        for text in inputs:
            status, out, err, millis = execute(IMAGES[language], command, workdir, text, seconds)
            results.append({"status": status, "stdout": out, "stderr": err, "millis": millis})
            if status != "OK":
                break
        return {"compileError": None, "results": results}
    finally:
        shutil.rmtree(workdir, ignore_errors=True)


def validate(body):
    language, code, inputs = body.get("language"), body.get("code"), body.get("inputs")
    limit = body.get("timeLimitMs", 2000)
    if language not in IMAGES or not isinstance(code, str) or not 0 < len(code) <= 20000:
        raise ValueError("language or code is invalid")
    if not isinstance(inputs, list) or not 0 < len(inputs) <= 20 or not all(
            isinstance(i, str) and len(i) <= 100_000 for i in inputs):
        raise ValueError("inputs are invalid")
    if not isinstance(limit, int) or not 100 <= limit <= 10000:
        raise ValueError("timeLimitMs must be between 100 and 10000")
    return language, code, inputs, limit


class Handler(BaseHTTPRequestHandler):
    timeout = 10

    def reply(self, status, body):
        data = json.dumps(body).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def do_POST(self):
        if self.path != "/run":
            return self.reply(404, {"detail": "not found"})
        if not hmac.compare_digest(self.headers.get("X-Exec-Token", "").encode(), TOKEN.encode()):
            return self.reply(401, {"detail": "bad token"})
        try:
            length = int(self.headers.get("Content-Length", 0))
            if not 0 < length <= 2_500_000:
                raise ValueError("body size")
            request = validate(json.loads(self.rfile.read(length)))
        except (ValueError, AttributeError) as e:
            return self.reply(400, {"detail": str(e)})
        if not SLOTS.acquire(timeout=20):
            return self.reply(503, {"detail": "busy, try again"})
        try:
            self.reply(200, judge(*request))
        finally:
            SLOTS.release()


if __name__ == "__main__":
    if len(TOKEN) < 16:
        raise SystemExit("Set EXEC_TOKEN (at least 16 characters)")
    ThreadingHTTPServer((os.environ.get("BIND", "127.0.0.1"), int(os.environ.get("PORT", "9000"))), Handler).serve_forever()
