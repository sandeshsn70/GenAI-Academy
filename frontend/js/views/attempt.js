import { api } from "../api.js";
import { action, esc, message, progress, tag } from "../ui.js";

const CLASS = { VERIFIED_PYQ: "Verified PYQ", CANDIDATE_REPORTED: "Candidate-reported", PYQ_INSPIRED: "PYQ-inspired practice", ORIGINAL: "Original practice" };
const source = q => `<span class="tag">${CLASS[q.classification]}</span>${q.sourceUrl && /^https?:/i.test(q.sourceUrl)
  ? ` <a href="${esc(q.sourceUrl)}" target="_blank" rel="noopener noreferrer">source${q.sourceYear ? ` (${q.sourceYear})` : ""}</a>` : ""}`;

export async function attempt(view, id) {
  let data = await api(`/attempts/${id}`);
  let index = 0, wrongOnly = false, saving = Promise.resolve(), timer;
  const deadline = data.remainingSeconds == null ? null : Date.now() + data.remainingSeconds * 1000;

  const options = (q, disabled) => q.options.map(o => `<label class="option ${o.correct ? "right" : "correct" in o && q.selected.includes(o.id) ? "wrong" : ""}">
    <input type="${q.kind === "MULTI" ? "checkbox" : "radio"}" name="q${q.id}" value="${o.id}" ${q.selected.includes(o.id) ? "checked" : ""} ${disabled ? "disabled" : ""}>
    <span>${esc(o.body)}</span></label>`).join("");

  function results() {
    progress.saveAttempt(data);
    const shown = data.questions.filter(q => !wrongOnly || !q.correct);
    view.innerHTML = `<h1>${esc(data.title)}: ${data.percent}%</h1>
      <p>${data.passed ? "Passed." : `Not passed. You need ${data.passPercent}%.`} Score ${data.score} of ${data.maxScore}.</p>
      <h2>By topic</h2>${data.topics.map(t => `<label>${esc(t.topic)} ${t.correct}/${t.total}<progress max="${t.total}" value="${t.correct}"></progress></label>`).join("")}
      <div class="actions"><a class="button" href="#/test/${data.assessmentId}">Retry</a>
        <button class="ghost" id="filter">${wrongOnly ? "Show all" : "Revise incorrect only"}</button><a class="button ghost" href="#/account">Save to account</a></div>
      <h2>Solutions</h2>${shown.map(q => `<article class="card"><p>${tag(q.topic)} ${source(q)} <strong>${q.correct ? "✓ Correct" : "✗ Not correct"}</strong></p>
        <p class="pre">${esc(q.prompt)}</p>${options(q, true)}<p>${esc(q.explanation)}</p></article>`).join("") || "<p>Nothing to revise.</p>"}`;
    view.querySelector("#filter").onclick = () => { wrongOnly = !wrongOnly; results(); };
  }

  async function submit() {
    clearInterval(timer);
    await saving.catch(() => {});
    data = await api(`/attempts/${id}/submit`, { method: "POST" });
    results();
  }

  function save(q) {
    saving = saving.catch(() => {}).then(() => api(`/attempts/${id}/answers/${q.id}`, { method: "PUT", body: { selected: q.selected, marked: q.marked } }));
    saving.then(() => view.querySelector("#saved") && (view.querySelector("#saved").textContent = "Saved"),
      e => view.querySelector("#message") && (view.querySelector("#message").textContent = `Not saved: ${e.message}`));
  }

  function question() {
    const q = data.questions[index];
    view.innerHTML = `<div class="actions"><h1>${esc(data.title)}</h1><strong id="clock" role="timer"></strong></div>${message}
      <nav class="palette" aria-label="Questions">${data.questions.map((x, i) => `<button data-i="${i}" class="${x.selected.length ? "answered" : ""} ${x.marked ? "marked" : ""}" ${i === index ? 'aria-current="true"' : ""} aria-label="Question ${i + 1}${x.marked ? ", marked for review" : ""}">${i + 1}</button>`).join("")}</nav>
      <article class="panel"><small>${esc(q.sectionTitle)} · Question ${index + 1} of ${data.questions.length} · ${q.kind === "MULTI" ? "choose all that apply" : "choose one"}${data.negativeMarks > 0 ? ` · −${data.negativeMarks} if wrong` : ""}</small>
        <p class="pre">${esc(q.prompt)}</p><fieldset>${options(q, q.locked)}</fieldset>
        ${q.locked ? `<p role="status"><strong>${q.correct ? "✓ Correct." : "✗ Not correct."}</strong> ${esc(q.explanation)}</p>` : ""}<small id="saved"></small></article>
      <div class="actions"><button class="ghost" id="prev" ${index ? "" : "disabled"}>Previous</button>
        <button class="ghost" id="next" ${index < data.questions.length - 1 ? "" : "disabled"}>Next</button>
        ${q.locked ? "" : `<button class="ghost" id="mark">${q.marked ? "Unmark" : "Mark for review"}</button>`}
        ${data.kind === "QUIZ" && !q.locked ? `<button id="check">Check answer</button>` : ""}<button id="submit">Submit test</button></div>`;

    view.querySelector("fieldset").onchange = () => {
      q.selected = [...view.querySelectorAll("fieldset input:checked")].map(i => +i.value);
      view.querySelector(`[data-i="${index}"]`).classList.toggle("answered", q.selected.length > 0);
      save(q);
    };
    view.querySelectorAll("[data-i]").forEach(b => b.onclick = () => { index = +b.dataset.i; question(); });
    view.querySelector("#prev").onclick = () => { index--; question(); };
    view.querySelector("#next").onclick = () => { index++; question(); };
    const mark = view.querySelector("#mark");
    if (mark) mark.onclick = () => { q.marked = !q.marked; save(q); question(); };
    const check = view.querySelector("#check");
    if (check) action(view, check, "onclick", async () => {
      if (!q.selected.length) throw new Error("Choose an answer first");
      await saving.catch(() => {});
      data = await api(`/attempts/${id}/answers/${q.id}/check`, { method: "POST", body: { selected: q.selected, marked: false } });
      question();
    });
    action(view, view.querySelector("#submit"), "onclick", async () => {
      const open = data.questions.filter(x => !x.selected.length).length;
      if (!open || confirm(`${open} questions are unanswered. Submit anyway?`)) await submit();
    });
    tick();
  }

  function tick() {
    const clock = view.querySelector("#clock");
    if (!deadline || !clock) return;
    const left = Math.max(0, Math.round((deadline - Date.now()) / 1000));
    clock.textContent = `${Math.floor(left / 60)}:${String(left % 60).padStart(2, "0")} left`;
    if (!left) submit().catch(e => view.querySelector("#message").textContent = e.message);
  }

  if (data.submitted) return results();
  question();
  if (deadline) timer = setInterval(() => view.isConnected ? tick() : clearInterval(timer), 1000);
}
