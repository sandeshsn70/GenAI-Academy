"""Integration test: needs Docker and the images. Run: python -m unittest -v test_runner"""
import unittest
import runner


def run(language, code, stdin="", limit=2000):
    return runner.judge(language, code, [stdin], limit)


class SandboxTest(unittest.TestCase):
    def status(self, code, **kw):
        return run("python", code, **kw)["results"][0]["status"]

    def test_python_and_java_echo(self):
        self.assertEqual(run("python", "print(input()[::-1])", "abc")["results"][0]["stdout"], "cba\n")
        java = "public class Main { public static void main(String[] a){ System.out.println(6*7); } }"
        self.assertEqual(run("java", java)["results"][0]["stdout"], "42\n")

    def test_compile_error(self):
        self.assertIsNotNone(run("java", "public class Main {")["compileError"])

    def test_limits(self):
        self.assertEqual(self.status("while True: pass", limit=500), "TIME_LIMIT")
        self.assertEqual(self.status("while True: print('x'*1000)"), "OUTPUT_LIMIT")
        self.assertIn(self.status("x = bytearray(600_000_000)\nfor i in range(0, len(x), 4096): x[i] = 1"),
                      ("MEMORY_LIMIT", "RUNTIME_ERROR"))

    def test_isolation(self):
        net = "import socket\nsocket.create_connection(('1.1.1.1', 80), 1)"
        self.assertEqual(self.status(net), "RUNTIME_ERROR")
        self.assertEqual(self.status("open('/work/x', 'w')"), "RUNTIME_ERROR")
        self.assertEqual(run("python", "import os\nprint(os.getuid())")["results"][0]["stdout"], "65534\n")


if __name__ == "__main__":
    unittest.main()
