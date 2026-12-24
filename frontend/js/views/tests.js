import { api } from "../api.js";
import { action, card, esc, message, progress } from "../ui.js";

const testCard = t => card(`#/test/${t.id}`, t.title, `${t.kind === "MOCK" ? "Mock test" : "Quiz"} · ${t.questionCount} questions${t.durationMinutes ? ` · ${t.durationMinutes} min` : ""}`, t.description);

async function grid(area) {
  const all = await api(`/assessments?area=${area}`);
  return ["MOCK", "QUIZ"].map(kind => `<h2>${kind === "MOCK" ? "Mock assessments" : "Quizzes"}</h2>
    <div class="grid">${all.filter(t => t.kind === kind).map(testCard).join("") || "<p class='muted'>None published yet.</p>"}</div>`).join("");
}

export async function tests(view) {
  const history = progress.attempts();
  view.innerHTML = `<h1>Quizzes and mock tests</h1>${await grid("")}
    ${history.length ? `<h2>Your guest attempts</h2><ul class="rows">${history.map(a => `<li><a href="#/attempt/${a.id}">${esc(a.title)}</a><small>${a.percent}%</small></li>`).join("")}</ul>` : ""}`;
}

const TOPICS = ["Generative AI", "AI literacy", "LLMs", "RAG", "Prompt engineering", "Transformers", "Embeddings", "Hallucinations",
  "AI agents", "Machine learning", "Deep learning", "SQL", "DBMS", "DSA", "Pseudocode", "Debugging", "AI-assisted coding"];

export async function capgemini(view) {
  view.innerHTML = `<h1>Capgemini preparation</h1>
    <p class="banner">Independent practice material, not affiliated with or endorsed by Capgemini. Each question shows where it came from.</p>
    ${await grid("CAPGEMINI")}
    <h2>Practise by topic</h2><p>${TOPICS.map(t => `<a class="tag" href="#/practice" data-topic="${t}">${t}</a>`).join(" ")}</p>`;
  view.querySelectorAll("[data-topic]").forEach(a => a.onclick = () => sessionStorage.setItem("ga.topic", a.dataset.topic));
}

export async function intro(view, id) {
  view.innerHTML = `<h1>Ready?</h1>${message}<p>The timer, if this test has one, starts when you press Start and keeps running if you leave.</p>
    <button id="start">Start</button>`;
  action(view, view.querySelector("#start"), "onclick", async () => {
    const a = await api(`/assessments/${id}/attempts`, { method: "POST" });
    location.hash = `#/attempt/${a.id}`;
  });
}
