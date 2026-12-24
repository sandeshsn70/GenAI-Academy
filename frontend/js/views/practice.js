import { api } from "../api.js";
import { esc, message, tag } from "../ui.js";

const select = (name, label, values) => `<label>${label}<select name="${name}"><option value="">All</option>${values.map(v => `<option value="${v}">${v.replaceAll("_", " ").toLowerCase()}</option>`).join("")}</select></label>`;

export async function practice(view) {
  const topic = sessionStorage.getItem("ga.topic") || "";
  sessionStorage.removeItem("ga.topic");
  view.innerHTML = `<h1>Problem solving</h1><p class="muted">Scenarios, output prediction, pseudocode, debugging, prompts, SQL and system design. For code you can run, see Coding challenges.</p>
    <form class="panel row"><label>Topic<input name="topic" value="${esc(topic)}"></label>
      ${select("difficulty", "Difficulty", ["BEGINNER", "EASY", "MEDIUM", "HARD", "ADVANCED"])}
      ${select("category", "Type", ["MCQ", "SCENARIO", "OUTPUT", "PSEUDOCODE", "DEBUGGING", "PROMPT", "SYSTEM_DESIGN", "SQL", "ALGORITHM"])}
      ${select("classification", "Source", ["VERIFIED_PYQ", "CANDIDATE_REPORTED", "PYQ_INSPIRED", "ORIGINAL"])}
      <button>Filter</button></form>${message}<div id="list"></div><button class="ghost" id="more" hidden>Load more</button>`;
  const form = view.querySelector("form"), list = view.querySelector("#list"), more = view.querySelector("#more");
  let page = 0;

  async function open(box, id) {
    const q = await api(`/questions/${id}`);
    const answered = q.kind !== "OPEN";
    box.innerHTML = `${answered ? `<fieldset>${q.options.map(o => `<label class="option"><input type="${q.kind === "MULTI" ? "checkbox" : "radio"}" name="p${id}" value="${o.id}"><span>${esc(o.body)}</span></label>`).join("")}</fieldset>`
      : `<label>Your answer<textarea rows="6"></textarea></label>`}
      ${q.hint ? `<details><summary>Hint</summary>${esc(q.hint)}</details>` : ""}
      <button>${answered ? "Check" : "Show model answer"}</button><p role="status"></p>`;
    box.querySelector("button").onclick = async () => {
      const selected = [...box.querySelectorAll("input:checked")].map(i => +i.value);
      const out = box.querySelector("[role=status]");
      try {
        const r = await api(`/questions/${id}/check`, { method: "POST", body: { selected } });
        box.querySelectorAll("input").forEach(i => i.closest("label").classList.toggle("right", r.correctIds.includes(+i.value)));
        out.textContent = (r.open ? "Compare with your answer: " : r.correct ? "Correct. " : "Not correct. ") + r.explanation;
      } catch (e) { out.textContent = e.message; }
    };
  }

  async function load(reset) {
    if (reset) { page = 0; list.innerHTML = ""; }
    const items = await api(`/questions?${new URLSearchParams([...new FormData(form), ["page", page]])}`);
    for (const q of items) {
      const el = document.createElement("article");
      el.className = "card";
      el.innerHTML = `<p>${tag(q.topic)} ${tag(q.difficulty)} ${tag(q.category)} ${tag(q.classification)}</p><p class="pre">${esc(q.prompt)}</p><div><button class="ghost">Answer</button></div>`;
      el.querySelector("button").onclick = () => open(el.querySelector("div"), q.id).catch(e => view.querySelector("#message").textContent = e.message);
      list.append(el);
    }
    if (!list.children.length) list.innerHTML = "<p class='muted'>No questions match these filters.</p>";
    more.hidden = items.length < 20;
    page++;
  }
  form.onsubmit = e => { e.preventDefault(); load(true); };
  more.onclick = () => load(false);
  await load(true);
}
