import { api } from "../api.js";
import { esc, progress } from "../ui.js";
import { signedIn } from "../auth.js";

export async function course(view, slug) {
  const data = await api(`/courses/${slug}`);
  const lessons = data.modules.flatMap(m => m.lessons);
  const done = progress.done();
  const completed = lessons.filter(l => done.includes(l.id)).length;
  view.innerHTML = `
    <h1>${esc(data.course.title)}</h1>
    <p class="muted">${esc(data.course.description)}</p>
    ${signedIn() ? `<button id="enroll">Enroll</button>` : ""}
    ${lessons.length ? `<label>${completed} of ${lessons.length} lessons completed
      <progress max="${lessons.length}" value="${completed}"></progress></label>` : "<p>Lessons are coming soon.</p>"}
    ${data.modules.filter(m => m.lessons.length).map(m => `
      <h2>${esc(m.title)}</h2>
      <ul class="rows">${m.lessons.map(l => `
        <li><a href="#/lesson/${l.id}">${done.includes(l.id) ? "✓ " : ""}${l.lessonNumber}. ${esc(l.title)}</a>
          <small>${esc(l.difficulty.toLowerCase())} · ${l.durationMinutes} min</small></li>`).join("")}</ul>`).join("")}`;
  const enroll = view.querySelector("#enroll");
  if (enroll) enroll.onclick = async () => {
    await api(`/me/enrollments/${data.course.id}`, { method: "PUT" });
    enroll.textContent = "✓ Enrolled";
    enroll.disabled = true;
  };
}
