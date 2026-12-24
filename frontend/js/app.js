import { completeCognitoSignIn } from "./auth.js";
import { esc } from "./ui.js";

// Views are loaded only when first visited.
const view = name => () => import(`./views/${name}.js`);
const routes = [
  [/^#?\/?$/, view("home"), "home"],
  [/^#\/courses(?:\?q=(.*))?$/, view("home"), "catalog"],
  [/^#\/course\/([a-z0-9-]+)$/, view("course"), "course"],
  [/^#\/lesson\/(\d+)$/, view("lesson"), "lesson"],
  [/^#\/preview\/(\d+)$/, view("lesson"), "preview"],
  [/^#\/tests$/, view("tests"), "tests"],
  [/^#\/capgemini$/, view("tests"), "capgemini"],
  [/^#\/test\/(\d+)$/, view("tests"), "intro"],
  [/^#\/attempt\/([0-9a-f-]{36})$/, view("attempt"), "attempt"],
  [/^#\/practice$/, view("practice"), "practice"],
  [/^#\/flashcards$/, view("flashcards"), "decks"],
  [/^#\/deck\/(\d+)$/, view("flashcards"), "study"],
  [/^#\/levels$/, view("levels"), "map"],
  [/^#\/level\/(\d+)$/, view("levels"), "level"],
  [/^#\/challenges$/, view("challenges"), "list"],
  [/^#\/challenge\/(\d+)$/, view("challenges"), "challenge"],
  [/^#\/account$/, view("account"), "account"],
  [/^#\/admin$/, view("admin"), "admin"],
  [/^#\/admin\/course\/(\d+)$/, view("admin"), "adminCourse"],
  [/^#\/admin\/lesson\/(new-)?(\d+)$/, view("admin"), "adminLesson"],
  [/^#\/admin\/(questions|assessments|decks|levels|challenges)(?:\/(new|\d+))?$/, view("manage"), "manage"],
  [/^#\/admin\/(students|analytics)$/, view("manage"), "report"]
];

const main = document.getElementById("main");
let navigation = 0;

export async function render() {
  const current = ++navigation;
  const route = routes.find(([pattern]) => pattern.test(location.hash));
  // Each navigation draws into its own element, so a slow, stale view cannot overwrite a newer one.
  const view = document.createElement("div");
  view.innerHTML = `<p class="muted" role="status">Loading...</p>`;
  main.replaceChildren(view);
  try {
    if (!route) { view.innerHTML = "<h1>Page not found</h1>"; return; }
    const module = await route[1]();
    if (current !== navigation) return;
    await module[route[2]](view, ...location.hash.match(route[0]).slice(1));
  } catch (e) {
    if (e.status === 401) return render(); // the saved sign-in was rejected: show the form
    view.innerHTML = `<p class="error" role="alert">${esc(e.message)}</p>`;
  }
}

const sidebar = document.getElementById("sidebar");
const menu = document.getElementById("menu");
const setMenu = open => {
  sidebar.classList.toggle("closed", !open);
  menu.setAttribute("aria-expanded", open);
};
setMenu(innerWidth > 800);
menu.onclick = () => setMenu(sidebar.classList.contains("closed"));
sidebar.onclick = () => { if (innerWidth <= 800) setMenu(false); };

document.getElementById("search").onsubmit = e => {
  e.preventDefault();
  location.hash = "#/courses?q=" + encodeURIComponent(new FormData(e.target).get("q").trim());
};

document.querySelector(".skip").onclick = e => { e.preventDefault(); main.focus(); };

addEventListener("hashchange", render);
completeCognitoSignIn().finally(render);
