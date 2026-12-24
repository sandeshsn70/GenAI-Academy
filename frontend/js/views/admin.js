import { api } from "../api.js";
import { signedIn, signOut } from "../auth.js";
import { signInForm } from "./account.js";
import { render } from "../app.js";
import { action, esc } from "../ui.js";

const call = (path, options = {}) => api("/admin" + path, options);
const form = f => Object.fromEntries(new FormData(f));
const statusSelect = value => `<select name="status">${["DRAFT", "PUBLISHED"].map(s =>
  `<option ${s === value ? "selected" : ""}>${s}</option>`).join("")}</select>`;

export const adminNav = `<nav class="actions" aria-label="Admin">${[["", "Courses"], ["/questions", "Questions"],
  ["/assessments", "Quizzes and mocks"], ["/decks", "Flashcards"], ["/levels", "Levels"], ["/challenges", "Challenges"],
  ["/students", "Students"], ["/analytics", "Analytics"]].map(([p, t]) => `<a class="button ghost" href="#/admin${p}">${t}</a>`).join("")}</nav>`;

export async function admin(view) {
  if (!signedIn()) return signInForm(view, "Admin sign in");
  const data = await call("/courses");
  view.innerHTML = `${adminNav}<div class="actions"><h1>Courses</h1><button class="ghost" id="out">Sign out</button></div>
    <p id="message" class="error" role="alert"></p>
    <ul class="rows">${data.items.map(c => `<li><a href="#/admin/course/${c.id}">${esc(c.title)}</a>
      <small>${c.status.toLowerCase()}</small></li>`).join("")}</ul>
    <h2>New course</h2>
    <form class="panel"><label>Title<input name="title" required maxlength="160"></label>
      <label>URL name<input name="slug" required pattern="[a-z0-9]+(-[a-z0-9]+)*" placeholder="prompt-engineering"></label>
      <label>Description<textarea name="description" maxlength="2000"></textarea></label>
      <label>Status${statusSelect("DRAFT")}</label><button>Create course</button></form>`;
  view.querySelector("#out").onclick = () => { signOut(); render(); };
  action(view, view.querySelector("form"), "onsubmit", async e => {
    const c = await call("/courses", { method: "POST", body: { ...form(e.target), position: data.total + 1 } });
    location.hash = `#/admin/course/${c.id}`;
  });
}

export async function adminCourse(view, id) {
  if (!signedIn()) return signInForm(view, "Admin sign in");
  const { course, modules } = await call(`/courses/${id}`);
  view.innerHTML = `<p><a href="#/admin">Courses</a></p><h1>${esc(course.title)}</h1>
    <p id="message" class="error" role="alert"></p>
    <details><summary>Edit course</summary><form class="panel" id="edit">
      <label>Title<input name="title" required value="${esc(course.title)}"></label>
      <label>URL name<input name="slug" required value="${esc(course.slug)}"></label>
      <label>Description<textarea name="description">${esc(course.description)}</textarea></label>
      <label>Order<input name="position" type="number" min="0" value="${course.position}"></label>
      <label>Status${statusSelect(course.status)}</label>
      <div class="actions"><button>Save course</button><button type="button" class="danger" id="delete">Delete course</button></div>
    </form></details>
    ${modules.map(m => `<section data-module="${m.id}"><div class="actions"><h2>${esc(m.title)}</h2>
        <a class="button" href="#/admin/lesson/new-${m.id}">Add lesson</a>
        <button class="ghost rename">Rename</button><button class="danger remove">Delete module</button></div>
      <ul class="rows">${m.lessons.map(l => `<li><a href="#/admin/lesson/${l.id}">${l.lessonNumber}. ${esc(l.title)}</a>
        <small>${l.status.toLowerCase()}</small></li>`).join("")}</ul></section>`).join("")}
    <h2>New module</h2><form class="panel" id="module"><label>Title<input name="title" required></label><button>Add module</button></form>`;

  action(view, view.querySelector("#edit"), "onsubmit", async e => {
    await call(`/courses/${id}`, { method: "PUT", body: form(e.target) });
    render();
  });
  action(view, view.querySelector("#delete"), "onclick", async () => {
    if (!confirm(`Delete "${course.title}" and all its lessons?`)) return;
    await call(`/courses/${id}`, { method: "DELETE" });
    location.hash = "#/admin";
  });
  action(view, view.querySelector("#module"), "onsubmit", async e => {
    await call(`/courses/${id}/modules`, { method: "POST", body: { ...form(e.target), position: modules.length + 1 } });
    render();
  });
  for (const section of view.querySelectorAll("[data-module]")) {
    const m = modules.find(x => x.id === +section.dataset.module);
    action(view, section.querySelector(".rename"), "onclick", async () => {
      const title = prompt("Module title", m.title)?.trim();
      if (!title) return;
      await call(`/modules/${m.id}`, { method: "PUT", body: { title, position: m.position } });
      render();
    });
    action(view, section.querySelector(".remove"), "onclick", async () => {
      if (!confirm(`Delete "${m.title}" and its lessons?`)) return;
      await call(`/modules/${m.id}`, { method: "DELETE" });
      render();
    });
  }
}

export async function adminLesson(view, isNew, id) {
  if (!signedIn()) return signInForm(view, "Admin sign in");
  const l = isNew
    ? { title: "", description: "", lessonNumber: 1, difficulty: "BEGINNER", durationMinutes: 15, youtubeId: null,
        theory: "", codeExamples: "", refLinks: "", publishDate: null, status: "DRAFT" }
    : await call(`/lessons/${id}`);
  const area = (name, label, hint = "") => `<label>${label}<textarea name="${name}" rows="6" placeholder="${hint}">${esc(l[name])}</textarea></label>`;
  view.innerHTML = `<p><a href="${l.courseId ? `#/admin/course/${l.courseId}` : "#/admin"}">Back</a></p>
    <h1>${isNew ? "New lesson" : "Edit lesson"}</h1>
    <p class="muted">Status: ${l.status.toLowerCase()}</p>
    <p id="message" class="error" role="alert"></p>
    <form class="panel">
      <label>Title<input name="title" required maxlength="160" value="${esc(l.title)}"></label>
      <label>YouTube URL<input name="youtubeUrl" type="url" value="${l.youtubeId ? "https://youtu.be/" + esc(l.youtubeId) : ""}"></label>
      <label>HTML visualizer ${l.visualizerName ? `(current: ${esc(l.visualizerName)})` : ""}<input name="file" type="file" accept=".html,.htm"></label>
      ${area("description", "Description")}
      <div class="row">
        <label>Lesson number<input name="lessonNumber" type="number" min="0" required value="${l.lessonNumber}"></label>
        <label>Minutes<input name="durationMinutes" type="number" min="1" max="1000" required value="${l.durationMinutes}"></label>
        <label>Difficulty<select name="difficulty">${["BEGINNER", "EASY", "MEDIUM", "HARD", "ADVANCED"].map(d =>
          `<option ${d === l.difficulty ? "selected" : ""}>${d}</option>`).join("")}</select></label>
        <label>Publish date<input name="publishDate" type="date" value="${l.publishDate ?? ""}"></label>
      </div>
      ${area("theory", "Theory", "## Heading, - list item, **bold**, `code`")}
      ${area("codeExamples", "Code examples")}
      ${area("refLinks", "References", "One https:// link per line")}
      <div class="actions">
        <button name="then" value="save">Save</button>
        <button name="then" value="preview" class="ghost">Save and preview</button>
        <button name="then" value="publish">Publish</button>
        ${l.status === "PUBLISHED" ? `<button name="then" value="unpublish" class="ghost">Unpublish</button>` : ""}
        ${isNew ? "" : `<button type="button" class="danger" id="delete">Delete</button>`}
      </div>
    </form>
    ${isNew ? "<p class='muted'>Save the lesson first to add quiz questions and flashcards.</p>" : `
    <h2>Quiz questions and flashcards</h2>
    <form class="panel" id="extras">
      <label>Quiz questions (CSV)<textarea name="quiz" rows="5" placeholder="prompt,option1,option2,option3,option4,correct,explanation&#10;What is a token?,A unit of text,A password,A file,A GPU,1,Text is split into tokens"></textarea></label>
      <label>Flashcards (CSV)<textarea name="cards" rows="4" placeholder="front,back&#10;Token,A unit of text"></textarea></label>
      <p class="muted">These appear with the lesson as soon as it is published.</p><button>Add to this lesson</button>
    </form>`}`;

  const extras = view.querySelector("#extras");
  if (extras) action(view, extras, "onsubmit", async () => {
    const { quiz, cards } = form(extras);
    const added = [];
    for (const [text, path, name] of [[quiz, "quiz", "quiz"], [cards, "flashcards", "cards"]]) {
      if (!text.trim()) continue;
      const out = await call(`/lessons/${id}/${path}`, { method: "POST", body: { format: "csv", content: text } });
      added.push(`${out.imported} ${path === "quiz" ? "questions" : "flashcards"}`);
      extras.elements[name].value = ""; // so a retry does not import the same rows twice
    }
    view.querySelector("#message").textContent = added.length ? `Added ${added.join(" and ")}.` : "Paste some CSV first.";
  });

  let lessonId = isNew ? null : +id;
  action(view, view.querySelector("form.panel"), "onsubmit", async e => {
    const { file, then: _, ...body } = form(e.target);
    body.publishDate ||= null;
    if (lessonId) await call(`/lessons/${lessonId}`, { method: "PUT", body });
    else lessonId = (await call(`/modules/${id}/lessons`, { method: "POST", body })).id; // kept, so a retry updates
    if (file.size) {
      const data = new FormData();
      data.append("file", file);
      await call(`/lessons/${lessonId}/visualizer`, { method: "POST", body: data });
    }
    const then = e.submitter?.value;
    if (then === "publish" || then === "unpublish") await call(`/lessons/${lessonId}/${then}`, { method: "POST" });
    const next = then === "preview" ? `#/preview/${lessonId}` : `#/admin/lesson/${lessonId}`;
    if (location.hash === next) render(); else location.hash = next;
  });
  const del = view.querySelector("#delete");
  if (del) action(view, del, "onclick", async () => {
    if (!confirm(`Delete "${l.title}"?`)) return;
    await call(`/lessons/${id}`, { method: "DELETE" });
    location.hash = `#/admin/course/${l.courseId}`;
  });
}
