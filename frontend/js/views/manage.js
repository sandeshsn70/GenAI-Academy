// One editor for questions, tests, decks, levels and challenges.
import { api } from "../api.js";
import { signedIn } from "../auth.js";
import { signInForm } from "./account.js";
import { adminNav } from "./admin.js";
import { action, esc, message } from "../ui.js";

const DIFF = ["BEGINNER", "EASY", "MEDIUM", "HARD", "ADVANCED"];
const CLASSES = ["ORIGINAL", "PYQ_INSPIRED", "CANDIDATE_REPORTED", "VERIFIED_PYQ"];
const STATUS = ["DRAFT", "PUBLISHED"];
const text = (name, label, value = "", required = false) => ({ name, label, type: "text", value, required });
const area = (name, label, value = "") => ({ name, label, type: "area", value });
const num = (name, label, value) => ({ name, label, type: "number", value });
const pick = (name, label, options, value = options[0]) => ({ name, label, type: "select", options, value });

// Text formats for nested lists, with their parsers.
const lines = v => v.split("\n").map(s => s.trim()).filter(Boolean);
const csv = { name: "content", label: "CSV or JSON to import", type: "area" };
const kinds = {
  questions: {
    title: "Questions", label: q => q.prompt, note: q => `${q.topic} · ${q.kind}`,
    fields: [area("prompt", "Question"), pick("kind", "Answer type", ["SINGLE", "MULTI", "OPEN"]),
      { name: "options", label: "Options, one per line. Start correct ones with *", type: "area", value: [],
        show: v => v.map(o => (o.correct ? "* " : "") + o.body).join("\n"),
        parse: v => lines(v).map(s => ({ body: s.replace(/^\*\s*/, ""), correct: s.startsWith("*") })) },
      area("explanation", "Explanation / model answer"), text("hint", "Hint"), text("topic", "Topic", "Generative AI"),
      pick("difficulty", "Difficulty", DIFF), pick("category", "Type", ["MCQ", "SCENARIO", "OUTPUT", "PSEUDOCODE", "DEBUGGING", "PROMPT", "SYSTEM_DESIGN", "SQL", "ALGORITHM"]),
      pick("classification", "Source class", CLASSES), text("sourceUrl", "Source URL (required for verified or reported)"),
      num("sourceYear", "Source year"), { name: "practice", label: "Show in Problem solving", type: "check", value: false }]
  },
  assessments: {
    title: "Quizzes and mocks", label: a => a.title, note: a => `${a.kind} · ${a.area} · ${a.status}${a.lessonId ? " · lesson quiz" : ""}`,
    fields: [text("title", "Title", "", true), area("description", "Description"), pick("kind", "Kind", ["QUIZ", "MOCK"]),
      pick("area", "Area", ["GENERAL", "CAPGEMINI"]), pick("difficulty", "Difficulty", DIFF), pick("status", "Status", STATUS),
      { name: "sections", label: "Sections, one per line as  Name: question ids  (e.g. Basics: 1,2,3)", type: "area", value: [],
        show: v => v.map(s => `${s.title}: ${s.questionIds.join(",")}`).join("\n"),
        parse: v => lines(v).map(s => ({ title: s.slice(0, s.lastIndexOf(":")).trim() || "Questions",
          questionIds: s.slice(s.lastIndexOf(":") + 1).split(",").map(x => +x.trim()).filter(Boolean) })) },
      num("durationMinutes", "Duration in minutes (mocks)"), num("marksPerQuestion", "Marks per question", 1),
      num("negativeMarks", "Negative marks", 0), num("passPercent", "Passing %", 60),
      { name: "randomize", label: "Shuffle questions and options", type: "check", value: true },
      { name: "startsAt", label: "Opens", type: "when" }, { name: "endsAt", label: "Closes", type: "when" }]
  },
  decks: {
    title: "Flashcard decks", label: d => d.title, note: d => `${d.topic} · ${d.status}`,
    fields: [text("title", "Title", "", true), text("topic", "Topic", "Generative AI", true), pick("status", "Status", STATUS),
      { name: "cards", label: "Cards as JSON", type: "area", value: [{ front: "", back: "", topic: "", difficulty: "BEGINNER" }],
        show: v => JSON.stringify(v.map(({ id, ...c }) => c), null, 1), parse: v => JSON.parse(v) }]
  },
  levels: {
    title: "Levels", label: l => `Level ${l.number}: ${l.title}`, note: l => l.status,
    fields: [num("number", "Level number", 0), text("title", "Title", "", true), area("theory", "Theory"),
      num("lessonId", "Lesson id for video and visualizer"), num("assessmentId", "Quiz id"),
      num("passPercent", "Passing %", 60), num("xpReward", "XP reward", 100), pick("status", "Status", STATUS)]
  },
  challenges: {
    title: "Challenges", label: c => c.title, note: c => `${c.difficulty} · ${c.status}`,
    fields: [text("title", "Title", "", true), num("levelId", "Level (database id from the Levels list)"), area("statement", "Problem statement"),
      area("inputFormat", "Input format"), area("outputFormat", "Output format"), area("constraints", "Constraints"),
      area("hints", "Hints"), area("solution", "Solution code"), area("explanation", "Solution explanation"),
      pick("difficulty", "Difficulty", DIFF), text("topic", "Topic", "Basics", true), pick("classification", "Source class", CLASSES),
      text("sourceUrl", "Source URL"), num("sourceYear", "Source year"), num("timeLimitMs", "Time limit per test (ms)", 2000),
      pick("status", "Status", STATUS),
      { name: "tests", label: "Test cases as JSON. sample:true ones are shown to students", type: "area",
        value: [{ input: "", expected: "", sample: true }], show: v => JSON.stringify(v, null, 1), parse: v => JSON.parse(v) }]
  }
};

function control(f, value) {
  const attrs = `name="${f.name}" ${f.required ? "required" : ""}`;
  if (f.type === "area") return `<textarea ${attrs} rows="5">${esc(f.show ? f.show(value ?? []) : value)}</textarea>`;
  if (f.type === "select") return `<select ${attrs}>${f.options.map(o => `<option ${o === value ? "selected" : ""}>${o}</option>`).join("")}</select>`;
  if (f.type === "check") return `<input type="checkbox" ${attrs} ${value ? "checked" : ""}>`;
  if (f.type === "when") {
    const d = value ? new Date(value) : null;
    return `<input type="datetime-local" ${attrs} value="${d ? new Date(d - d.getTimezoneOffset() * 60000).toISOString().slice(0, 16) : ""}">`;
  }
  return `<input type="${f.type}" ${f.type === "number" ? 'step="any"' : ""} ${attrs} value="${esc(value)}">`;
}

function collect(form, fields) {
  return Object.fromEntries(fields.map(f => {
    const el = form.elements[f.name];
    if (f.type === "check") return [f.name, el.checked];
    if (f.type === "number") return [f.name, el.value === "" ? null : +el.value];
    if (f.type === "when") return [f.name, el.value ? new Date(el.value).toISOString() : null];
    if (!f.parse) return [f.name, el.value];
    try { return [f.name, f.parse(el.value)]; }
    catch { throw new Error(`${f.label}: check the format`); }
  }));
}

export async function manage(view, kind, id) {
  if (!signedIn()) return signInForm(view, "Admin sign in");
  const spec = kinds[kind], base = `/admin/${kind}`;
  if (!id) {
    const items = await api(base);
    const importable = kind === "questions";
    view.innerHTML = `${adminNav}<div class="actions"><h1>${spec.title}</h1><a class="button" href="#/admin/${kind}/new">New</a></div>${message}
      <ul class="rows">${items.map(i => `<li><a href="#/admin/${kind}/${i.id}">#${i.id} ${esc(spec.label(i))}</a><small>${esc(spec.note(i))}</small></li>`).join("")}</ul>
      ${importable ? `<form class="panel">${csv.label}<textarea name="content" rows="8" required placeholder="prompt,option1,option2,correct,explanation,topic,practice"></textarea><button>Import</button></form>` : ""}`;
    if (importable) action(view, view.querySelector("form"), "onsubmit", async e => {
      const content = e.target.elements.content.value;
      const format = content.trim().startsWith("[") ? "json" : "csv";
      const r = await api(`${base}/import`, { method: "POST", body: { format, content } });
      e.target.reset();
      view.querySelector("#message").textContent = `Imported ${r.imported} questions.`;
    });
    return;
  }
  // Deck details come from the public endpoint, which also serves drafts to admins.
  const item = id === "new" ? null : await api(kind === "decks" ? `/decks/${id}` : `${base}/${id}`);
  view.innerHTML = `${adminNav}<p><a href="#/admin/${kind}">Back to ${spec.title.toLowerCase()}</a></p><h1>${item ? `Edit #${id}` : "New"}</h1>${message}
    <form class="panel wide">${spec.fields.map(f => `<label>${f.label}${control(f, item ? item[f.name] : f.value)}</label>`).join("")}
      <div class="actions"><button>Save</button>${item ? `<button type="button" class="danger" id="delete">Delete</button>` : ""}
      ${item && kind === "assessments" ? `<a class="button ghost" href="#/test/${id}">Preview</a>` : ""}
      ${item && kind === "challenges" ? `<a class="button ghost" href="#/challenge/${id}">Preview</a>` : ""}
      ${item && kind === "levels" ? `<a class="button ghost" href="#/level/${id}">Preview</a>` : ""}
      ${item && kind === "decks" ? `<a class="button ghost" href="#/deck/${id}">Preview</a>` : ""}</div></form>`;
  action(view, view.querySelector("form"), "onsubmit", async e => {
    const body = collect(e.target, spec.fields);
    const saved = await api(item ? `${base}/${id}` : base, { method: item ? "PUT" : "POST", body });
    if (!item) location.hash = `#/admin/${kind}/${saved.id}`;
    else view.querySelector("#message").textContent = "Saved.";
  });
  const del = view.querySelector("#delete");
  if (del) action(view, del, "onclick", async () => {
    if (!confirm("Delete this permanently?")) return;
    await api(`${base}/${id}`, { method: "DELETE" });
    location.hash = `#/admin/${kind}`;
  });
}

export async function report(view, kind) {
  if (!signedIn()) return signInForm(view, "Admin sign in");
  const data = await api(`/admin/${kind}`);
  const table = (heads, rows) => `<div class="scroll"><table><tr>${heads.map(h => `<th>${h}</th>`).join("")}</tr>${rows.map(r => `<tr>${r.map(c => `<td>${esc(c ?? "-")}</td>`).join("")}</tr>`).join("")}</table></div>`;
  view.innerHTML = adminNav + (kind === "students"
    ? `<h1>Student progress</h1>${table(["Name", "XP", "Lessons", "Levels", "Last active"], data.map(s => [s.displayName, s.xp, s.lessons, s.levels, s.lastActive]))}`
    : `<h1>Analytics</h1><div class="grid">${Object.entries(data.totals).map(([k, v]) => `<div class="card"><small>${k.replace(/([A-Z])/g, " $1").toLowerCase()}</small><h3>${v}</h3></div>`).join("")}</div>
       <h2>Tests</h2>${table(["Test", "Attempts", "Average %"], data.tests.map(t => [t.title, t.attempts, t.averagePercent]))}`);
}
