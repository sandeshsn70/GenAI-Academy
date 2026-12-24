import { api } from "../api.js";
import { signedIn } from "../auth.js";
import { action, esc, message, store, tag } from "../ui.js";

const STARTER = {
  python: "# Read from standard input, print the answer\n",
  java: "public class Main {\n    public static void main(String[] args) {\n        var in = new java.util.Scanner(System.in);\n    }\n}\n"
};

export async function list(view) {
  const items = await api("/challenges");
  view.innerHTML = `<h1>Coding challenges</h1><div class="grid">${items.map(c => `<a class="card" href="#/challenge/${c.id}">
    ${tag(c.difficulty)} ${tag(c.topic)}<h3>${esc(c.title)}</h3></a>`).join("") || "<p class='muted'>None published yet.</p>"}</div>`;
}

const block = (title, text) => text ? `<h3>${title}</h3><p class="pre">${esc(text)}</p>` : "";

export async function challenge(view, id) {
  const c = await api(`/challenges/${id}`);
  const key = lang => `ga.code.${id}.${lang}`;
  view.innerHTML = `<h1>${esc(c.title)}</h1><p>${tag(c.difficulty)} ${tag(c.topic)} ${tag(c.classification)} ${c.solved ? "✓ Solved" : ""}
      ${c.sourceUrl && /^https?:/i.test(c.sourceUrl) ? `<a href="${esc(c.sourceUrl)}" target="_blank" rel="noopener noreferrer">source ${c.sourceYear ?? ""}</a>` : ""}</p>
    <p class="pre">${esc(c.statement)}</p>${block("Input", c.inputFormat)}${block("Output", c.outputFormat)}${block("Constraints", c.constraints)}
    ${c.samples.map(s => `<h3>Example</h3><pre>${esc(s.input)}</pre><p>Output</p><pre>${esc(s.expected)}</pre>`).join("")}
    ${c.hints ? `<details><summary>Hint</summary><p class="pre">${esc(c.hints)}</p></details>` : ""}
    ${c.solution ? `<details><summary>Solution</summary><pre>${esc(c.solution)}</pre><p class="pre">${esc(c.explanation)}</p></details>` : ""}
    ${message}${signedIn() ? `<form class="panel wide"><label>Language<select name="language"><option value="python">Python</option><option value="java">Java (class Main)</option></select></label>
      <label>Your code<textarea name="code" rows="18" class="code" spellcheck="false" maxlength="20000" required></textarea></label>
      <div class="actions"><button value="run" class="ghost">Run examples</button><button value="submit">Submit</button></div></form>
      <div id="result" role="status"></div>` : `<p class="banner"><a href="#/account">Sign in</a> to run and submit code.</p>`}`;
  const form = view.querySelector("form");
  if (!form) return;
  const { language, code } = form.elements;
  const load = () => code.value = store.read(key(language.value), STARTER[language.value]);
  language.onchange = load;
  code.oninput = () => store.write(key(language.value), code.value);
  load();
  action(view, form, "onsubmit", async e => {
    const out = view.querySelector("#result");
    out.textContent = "Running...";
    try {
      const r = await api(`/challenges/${id}/submissions`, { method: "POST",
        body: { language: language.value, code: code.value, samplesOnly: e.submitter.value === "run" } });
      out.innerHTML = `<h2>${tag(r.verdict)} ${r.passed}/${r.total} tests</h2>${r.compileError ? `<pre>${esc(r.compileError)}</pre>` : ""}
        ${r.samples.map(s => `<p>${s.passed ? "✓" : "✗"} Your output</p><pre>${esc(s.stdout)}${esc(s.stderr)}</pre>`).join("")}`;
    } catch (err) { out.textContent = ""; throw err; }
  });
}
