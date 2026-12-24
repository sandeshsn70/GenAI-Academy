import { api } from "../api.js";
import { signedIn } from "../auth.js";
import { action, card, esc, markdown, message, progress, tag } from "../ui.js";

async function state() {
  const levels = await api("/levels");
  const mine = signedIn() ? Object.fromEntries((await api("/me/levels")).map(r => [r.levelId, r.stars])) : null;
  const attempts = progress.attempts();
  let unlocked = true;
  return levels.map(l => {
    let stars = mine?.[l.id] ?? 0;
    if (!mine) {
      // Guests unlock levels with the quiz alone; running code needs an account.
      const best = Math.max(-1, ...attempts.filter(a => a.assessmentId === l.assessmentId).map(a => a.percent));
      if (best >= l.passPercent) stars = best >= 95 ? 3 : best >= 80 ? 2 : 1;
    }
    const item = { ...l, stars, unlocked: unlocked || stars > 0 };
    unlocked = stars > 0;
    return item;
  });
}
const rating = n => `<span aria-label="${n} of 3 stars">${"★".repeat(n)}${"☆".repeat(3 - n)}</span>`;

export async function map(view) {
  const levels = await state();
  view.innerHTML = `<h1>Level map</h1><p class="muted">Pass each level to unlock the next one.</p>
    <ol class="path">${levels.map(l => `<li class="${l.unlocked ? "" : "locked"}">
      ${l.unlocked ? `<a class="card" href="#/level/${l.id}">` : `<div class="card" aria-disabled="true">`}
      <small>Level ${l.number} · ${l.xpReward} XP ${l.unlocked ? "" : "· 🔒 locked"}</small><h3>${esc(l.title)}</h3>${rating(l.stars)}
      ${l.unlocked ? "</a>" : "</div>"}</li>`).join("")}</ol>`;
}

export async function level(view, id) {
  const [l, all] = await Promise.all([api(`/levels/${id}`), state()]);
  const here = all.findIndex(x => x.id === +id);
  if (here >= 0 && !all[here].unlocked) {
    view.innerHTML = `<h1>🔒 Level ${l.number} is locked</h1><p><a href="#/levels">Finish the level before it first.</a></p>`;
    return;
  }
  const next = all[here + 1];
  view.innerHTML = `<p><a href="#/levels">Level map</a></p><h1>Level ${l.number}: ${esc(l.title)}</h1>
    <p>${tag(all[here]?.stars ? "completed" : "not completed")} ${rating(all[here]?.stars ?? 0)} · ${l.xpReward} XP</p>${message}
    <article class="theory">${markdown(l.theory)}</article>
    <div class="grid">${l.lessonId ? card(`#/lesson/${l.lessonId}`, "Video and visualizer", "Lesson") : ""}
      ${l.assessmentId ? card(`#/test/${l.assessmentId}`, "Practice and quiz", `Pass with ${l.passPercent}%`) : ""}
      ${l.challenges.map(c => card(`#/challenge/${c.id}`, c.title, "Coding challenge")).join("")}</div>
    <div class="actions">${!l.assessmentId && !l.challenges.length && signedIn() ? `<button id="complete">Mark level complete</button>` : ""}
      ${next?.unlocked ? `<a class="button" href="#/level/${next.id}">Next level</a>` : ""}</div>`;
  const complete = view.querySelector("#complete");
  if (complete) action(view, complete, "onclick", async () => {
    await api(`/me/levels/${id}/complete`, { method: "POST" });
    location.hash = "#/levels";
  });
}
