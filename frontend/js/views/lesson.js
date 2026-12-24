import { api } from "../api.js";
import { card, esc, markdown, progress } from "../ui.js";
import { signedIn } from "../auth.js";

export const lesson = (view, id) => show(view, id, false);
export const preview = (view, id) => show(view, id, true);

async function show(view, id, isPreview) {
  const l = await api(isPreview ? `/admin/lessons/${id}` : `/lessons/${id}`);
  if (!isPreview) progress.visit(l);
  const base = isPreview ? "#/preview/" : "#/lesson/";
  const links = l.refLinks.split("\n").map(s => s.trim()).filter(s => /^https?:\/\//i.test(s));
  view.innerHTML = `
    ${isPreview ? `<p class="banner">Preview (${esc(l.status.toLowerCase())}). <a href="#/admin/lesson/${l.id}">Back to editor</a></p>` : ""}
    <p class="muted"><a href="#/course/${esc(l.courseSlug)}">${esc(l.courseTitle)}</a></p>
    <h1>${esc(l.title)}</h1>
    <p class="muted">Lesson ${l.lessonNumber} · ${esc(l.difficulty.toLowerCase())} · ${l.durationMinutes} min</p>
    <p>${esc(l.description)}</p>
    ${l.youtubeId ? `<div class="video"><button id="play" aria-label="Play video">
        <img src="https://i.ytimg.com/vi/${esc(l.youtubeId)}/hqdefault.jpg" alt="" loading="lazy"><span>&#9654;</span></button></div>` : ""}
    ${l.visualizerUrl ? `<section class="visualizer" aria-label="Interactive visualizer">
        <div class="toolbar"><strong>Visualizer</strong>
          <button class="ghost" id="reload">Reload</button><button class="ghost" id="full">Full screen</button></div>
        <div class="frame"><p class="muted loading" role="status">Loading visualizer...</p>
          <iframe title="Interactive visualizer for ${esc(l.title)}" sandbox="allow-scripts" allow="fullscreen"
            allowfullscreen referrerpolicy="no-referrer" loading="lazy"></iframe></div></section>` : ""}
    <article class="theory">${markdown(l.theory)}</article>
    ${l.codeExamples ? `<h2>Code examples</h2><pre><code>${esc(l.codeExamples)}</code></pre>` : ""}
    ${links.length ? `<h2>References</h2><ul>${links.map(u =>
      `<li><a href="${esc(u)}" target="_blank" rel="noopener noreferrer">${esc(u)}</a></li>`).join("")}</ul>` : ""}
    <div id="resources"></div>
    <div class="actions">
      <button id="present" class="ghost">Presentation mode</button>
      ${signedIn() && !isPreview ? `<button id="bookmark" class="ghost"></button>` : ""}
      ${l.previousId ? `<a class="button ghost" href="${base}${l.previousId}">Previous lesson</a>` : ""}
      ${isPreview ? "" : `<button id="done" class="ghost"></button>`}
      ${l.nextId ? `<a class="button" href="${base}${l.nextId}">Next lesson</a>` : ""}
    </div>`;

  const play = view.querySelector("#play");
  if (play) play.onclick = () => {
    play.parentElement.innerHTML = `<iframe title="${esc(l.title)}" allow="autoplay; encrypted-media; picture-in-picture; fullscreen"
      allowfullscreen referrerpolicy="strict-origin-when-cross-origin"
      src="https://www.youtube-nocookie.com/embed/${esc(l.youtubeId)}?autoplay=1"></iframe>`;
  };

  const frame = view.querySelector(".frame iframe");
  if (frame) {
    const loading = view.querySelector(".loading");
    frame.onload = () => loading.hidden = true;
    frame.src = l.visualizerUrl;
    view.querySelector("#reload").onclick = () => { loading.hidden = false; frame.src = l.visualizerUrl; };
    view.querySelector("#full").onclick = () => view.querySelector(".frame").requestFullscreen();
  }

  view.querySelector("#present").onclick = () => document.fullscreenElement
    ? document.exitFullscreen() : document.getElementById("main").requestFullscreen();

  const res = await api(`/lessons/${l.id}/resources`);
  view.querySelector("#resources").innerHTML = res.assessments.length + res.decks.length ? `<h2>Quiz and flashcards</h2>
    <div class="grid">${res.assessments.map(a => card(`#/test/${a.id}`, a.title, "Quiz")).join("")}
    ${res.decks.map(d => card(`#/deck/${d.id}`, d.title, "Flashcards")).join("")}</div>` : "";

  const done = view.querySelector("#done");
  if (!done) return;
  const account = signedIn() ? await api(`/me/lessons/${l.id}`).catch(() => null) : null;
  const isDone = () => account ? account.completed : progress.done().includes(l.id);
  const label = () => done.textContent = isDone() ? "✓ Completed" : "Mark as completed";
  done.onclick = async () => {
    if (account) {
      await api(`/me/lessons/${l.id}/complete`, { method: account.completed ? "DELETE" : "PUT" });
      account.completed = !account.completed;
    } else progress.toggle(l.id);
    label();
  };
  label();

  const mark = view.querySelector("#bookmark");
  if (mark && account) {
    const text = () => mark.textContent = account.bookmarked ? "★ Bookmarked" : "☆ Bookmark";
    mark.onclick = async () => {
      await api(`/me/bookmarks/${l.id}`, { method: account.bookmarked ? "DELETE" : "PUT" });
      account.bookmarked = !account.bookmarked;
      text();
    };
    text();
  } else if (mark) mark.remove();
}
