import { api } from "../api.js";
import { signedIn } from "../auth.js";
import { card, esc, message, store } from "../ui.js";

// Same schedule as domain/Leitner.java.
const DAYS = [0, 1, 3, 7, 16, 35];
const day = offset => new Date(Date.now() + offset * 86400000).toLocaleDateString("en-CA");

export async function decks(view) {
  const list = await api("/decks");
  view.innerHTML = `<h1>Flashcards</h1><div class="grid">${list.map(d => card(`#/deck/${d.id}`, d.title, `${d.topic} · ${d.cards} cards`)).join("") || "<p class='muted'>No decks yet.</p>"}</div>`;
}

export async function study(view, id) {
  const deck = await api(`/decks/${id}`);
  const account = signedIn();
  const reviews = account
    ? Object.fromEntries((await api(`/me/reviews?deckId=${id}`)).map(r => [r.cardId, { box: r.box, due: r.dueDate }]))
    : store.read("ga.cards", {});
  const unique = key => [...new Set(deck.cards.map(c => c[key]))];
  const filter = (name, key) => `<label>${name}<select id="${key}"><option value="">All</option>${unique(key).map(v => `<option>${esc(v)}</option>`).join("")}</select></label>`;
  view.innerHTML = `<h1>${esc(deck.title)}</h1>${message}<div class="row">${filter("Topic", "topic")}${filter("Difficulty", "difficulty")}</div>
    <label><span id="status"></span><progress id="bar"></progress></label><div id="stage"></div>`;
  let queue = [], total = 0;

  function start(all) {
    const topic = view.querySelector("#topic").value, level = view.querySelector("#difficulty").value;
    queue = deck.cards.filter(c => (!topic || c.topic === topic) && (!level || c.difficulty === level)
      && (all || !reviews[c.id] || reviews[c.id].due <= day(0)));
    total = queue.length;
    next();
  }

  function next() {
    const stage = view.querySelector("#stage"), bar = view.querySelector("#bar");
    bar.max = total || 1;
    bar.value = total - queue.length;
    view.querySelector("#status").textContent = `${queue.length} cards left in this session`;
    if (!queue.length) {
      stage.innerHTML = `<p>Nothing due right now.</p><button id="all">Study all cards anyway</button>`;
      stage.querySelector("#all").onclick = () => start(true);
      return;
    }
    const c = queue[0];
    stage.innerHTML = `<button class="flip" aria-label="Flip card"><span class="face"><small>Question</small>${esc(c.front)}</span><span class="face back"><small>Answer</small>${esc(c.back)}</span></button>
      <div class="actions"><button class="ghost" data-known="false">Review again</button><button data-known="true">Know it</button></div>`;
    const flip = stage.querySelector(".flip");
    flip.onclick = () => flip.classList.toggle("turned");
    stage.querySelectorAll("[data-known]").forEach(b => b.onclick = async () => {
      const known = b.dataset.known === "true";
      const box = known ? Math.min((reviews[c.id]?.box || 0) + 1, 5) : 1;
      try {
        if (account) await api("/me/reviews", { method: "POST", body: { cardId: c.id, known } });
      } catch (e) { view.querySelector("#message").textContent = e.message; return; }
      reviews[c.id] = { box, due: day(known ? DAYS[box] : 0) };
      if (!account) store.write("ga.cards", reviews);
      queue.shift();
      if (!known) queue.push(c);
      next();
    });
  }
  view.querySelectorAll("select").forEach(s => s.onchange = () => start(false));
  start(false);
}
