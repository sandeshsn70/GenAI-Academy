import { api } from "../api.js";
import { card, esc, lessonCard, progress, tag } from "../ui.js";
import { signedIn } from "../auth.js";

const courseCard = c => card(`#/course/${c.slug}`, c.title, "Course", c.description);

export async function home(view) {
  const [latest, courses] = await Promise.all([api("/lessons/latest?limit=6"), api("/courses?size=6")]);
  const recent = progress.recent();
  const [quizzes, challenges, daily, me] = await Promise.all([api("/assessments?kind=QUIZ"), api("/challenges"),
    api("/challenges/daily"), signedIn() ? api("/me/dashboard").catch(() => null) : null]);
  view.innerHTML = `
    <section class="hero">
      <h1>Learn AI and programming, one lesson at a time</h1>
      <p>Read the theory, watch the video, then try it in an interactive visualizer. No account needed.</p>
      <a class="button" href="#/courses">Browse courses</a>
      <a class="button ghost" href="#/levels">Start at Level 0</a>
    </section>
    <h2>Your dashboard</h2>
    ${me ? `<div class="grid">
        ${card("#/account", `${me.streak} day streak`, "Learning streak")}
        ${card("#/account", `${me.xp} XP`, me.displayName)}</div>`
      : `<p class="muted">You are browsing as a guest. <a href="#/account">Sign in</a> to keep XP and streaks.</p>`}
    <div class="grid">
      ${daily.id ? card(`#/challenge/${daily.id}`, daily.title, "Daily challenge", daily.topic) : ""}
      ${card("#/capgemini", "Placement preparation", "Capgemini AI literacy", "Original practice questions and timed mocks.")}
    </div>
    ${recent.length ? `<h2>Continue learning</h2><div class="grid">${recent.map(r =>
      card(`#/lesson/${r.id}`, r.title, r.courseTitle)).join("")}</div>` : ""}
    <h2>Latest lessons</h2>
    <div class="grid">${latest.map(lessonCard).join("") || "<p class='muted'>No lessons published yet.</p>"}</div>
    <h2>Featured courses</h2>
    <div class="grid">${courses.items.map(courseCard).join("")}</div>
    <h2>Popular quizzes</h2>
    <div class="grid">${quizzes.slice(0, 3).map(q => card(`#/test/${q.id}`, q.title, `${q.questionCount} questions`)).join("")}</div>
    <h2>Coding challenges</h2>
    <div class="grid">${challenges.slice(0, 3).map(c => `<a class="card" href="#/challenge/${c.id}">${tag(c.difficulty)}<h3>${esc(c.title)}</h3></a>`).join("")}</div>`;
}

export async function catalog(view, encoded = "") {
  const q = decodeURIComponent(encoded);
  view.innerHTML = `<h1>${q ? `Courses matching "${esc(q)}"` : "All courses"}</h1>
    <div class="grid"></div><button class="ghost" id="more" hidden>Load more</button>`;
  const grid = view.querySelector(".grid"), more = view.querySelector("#more");
  let page = 0;
  const load = async () => {
    const data = await api(`/courses?q=${encodeURIComponent(q)}&page=${page}&size=12`);
    grid.insertAdjacentHTML("beforeend", data.items.map(courseCard).join(""));
    if (!data.total) grid.innerHTML = "<p class='muted'>No courses found. Try a shorter word.</p>";
    more.hidden = ++page >= data.totalPages;
  };
  more.onclick = load;
  await load();
}
