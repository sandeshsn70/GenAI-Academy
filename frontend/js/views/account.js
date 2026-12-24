import { api } from "../api.js";
import { clearSession, cognitoSignIn, localSignIn, signedIn, signOut } from "../auth.js";
import { config } from "../config.js";
import { render } from "../app.js";
import { action, card, esc, message, progress, store } from "../ui.js";

export function signInForm(view, title = "Sign in") {
  view.innerHTML = `<h1>${esc(title)}</h1>${message}
    ${config.authMode === "cognito" ? `<p>Register, verify your email or reset your password on the next screen.</p>
      <button id="sso">Sign in or create account</button>` : `
    <form class="panel"><label>Username<input name="user" required autocomplete="username"></label>
      <label>Password<input name="password" type="password" required autocomplete="current-password"></label>
      <button>Sign in</button></form>`}`;
  if (config.authMode === "cognito") view.querySelector("#sso").onclick = cognitoSignIn;
  else action(view, view.querySelector("form"), "onsubmit", async e => {
    const data = new FormData(e.target);
    localSignIn(data.get("user"), data.get("password"));
    try { await api("/me"); }
    catch (err) {
      clearSession();
      throw err.status === 401 ? new Error("Wrong username or password") : err;
    }
    render();
  });
}

/** Moves guest progress into the account once. */
async function mergeGuest() {
  const lessonIds = progress.done().slice(0, 500);
  const attemptIds = progress.attempts().map(a => a.id);
  if (!lessonIds.length && !attemptIds.length) return;
  await api("/me/guest-progress", { method: "POST", body: { lessonIds, attemptIds } });
  store.write("ga.done", []);
  store.write("ga.attempts", []);
}

export async function account(view) {
  if (!signedIn()) return signInForm(view);
  await mergeGuest();
  const [me, mistakes] = await Promise.all([api("/me/dashboard"), api("/me/mistakes")]);
  view.innerHTML = `<div class="actions"><h1>${esc(me.displayName)}</h1><button class="ghost" id="out">Sign out</button></div>
    ${message}
    <div class="grid">
      <div class="card"><small>XP</small><h3>${me.xp}</h3></div>
      <div class="card"><small>Streak</small><h3>${me.streak} days</h3></div>
      <div class="card"><small>Flashcards</small><h3>${me.flashcards.due} due</h3><p>${me.flashcards.reviewed} studied, ${me.flashcards.reviews} reviews</p></div>
    </div>
    <h2>Achievements</h2><p>${me.achievements.map(a => `<span class="tag">${esc(a.title)}</span>`).join(" ") || "None yet. Finish a lesson to earn the first."}</p>
    <h2>My courses</h2>${me.courses.map(c => `<label><a href="#/course/${esc(c.slug)}">${esc(c.title)}</a>
      <progress max="${c.total || 1}" value="${c.done}"></progress></label>`).join("") || "<p class='muted'>Open a course and choose Enroll.</p>"}
    <h2>Bookmarks</h2><div class="grid">${me.bookmarks.map(b => card(`#/lesson/${b.id}`, b.title, "Lesson")).join("") || "<p class='muted'>No bookmarks.</p>"}</div>
    <h2>Test history</h2><ul class="rows">${me.attempts.map(a => `<li><a href="#/attempt/${a.id}">${esc(a.title)}</a>
      <small>${a.percent}% · ${a.passed ? "passed" : "not passed"}</small></li>`).join("") || "<li>No attempts yet.</li>"}</ul>
    <h2>Topics to revise</h2><ul class="rows">${me.weakTopics.map(t => `<li>${esc(t.topic)}<small>${t.correct}/${t.total} correct</small></li>`).join("") || "<li>Take a quiz to see this.</li>"}</ul>
    ${mistakes.length ? `<details><summary>Revise ${mistakes.length} missed questions</summary>${mistakes.map(m =>
      `<article class="card"><small>${esc(m.topic)}</small><p class="pre">${esc(m.prompt)}</p><p><strong>${esc(m.answer)}</strong></p><p>${esc(m.explanation)}</p></article>`).join("")}</details>` : ""}
    <h2>Profile</h2><form class="panel"><label>Display name<input name="displayName" required maxlength="60" value="${esc(me.displayName)}"></label><button>Save name</button></form>`;
  view.querySelector("#out").onclick = () => { signOut(); render(); };
  action(view, view.querySelector("form"), "onsubmit", async e => {
    await api("/me/profile", { method: "PUT", body: Object.fromEntries(new FormData(e.target)) });
    render();
  });
}
