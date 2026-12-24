export const esc = s => String(s ?? "").replace(/[&<>"']/g,
  c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));

/** Small Markdown subset (headings, lists, bold, code). Input is escaped first. */
export function markdown(source) {
  const inline = t => t.replace(/`([^`]+)`/g, "<code>$1</code>").replace(/\*\*([^*]+)\*\*/g, "<strong>$1</strong>");
  return esc(source).split(/\n{2,}/).map(block => {
    const lines = block.split("\n");
    let html = "", list = [];
    const flush = () => { if (list.length) html += `<ul>${list.join("")}</ul>`; list = []; };
    for (const line of lines) {
      if (line.startsWith("- ")) { list.push(`<li>${inline(line.slice(2))}</li>`); continue; }
      flush();
      const h = line.match(/^(#{2,4}) (.*)/);
      if (h) html += `<h${h[1].length}>${inline(h[2])}</h${h[1].length}>`;
      else if (line.trim()) html += `<p>${inline(line)}</p>`;
    }
    flush();
    return html;
  }).join("");
}

// Guest progress lives in this browser until the visitor signs in.
export const store = {
  read(key, fallback = []) { try { return JSON.parse(localStorage.getItem(key)) ?? fallback; } catch { return fallback; } },
  write(key, value) { try { localStorage.setItem(key, JSON.stringify(value)); } catch { /* storage blocked */ } }
};
export const progress = {
  done: () => store.read("ga.done"),
  toggle(id) {
    const done = store.read("ga.done");
    store.write("ga.done", done.includes(id) ? done.filter(x => x !== id) : [...done, id]);
  },
  recent: () => store.read("ga.recent"),
  visit(lesson) {
    const entry = { id: lesson.id, title: lesson.title, courseTitle: lesson.courseTitle };
    store.write("ga.recent", [entry, ...store.read("ga.recent").filter(x => x.id !== lesson.id)].slice(0, 3));
  },
  attempts: () => store.read("ga.attempts"),
  saveAttempt(a) {
    store.write("ga.attempts", [{ id: a.id, assessmentId: a.assessmentId, title: a.title, percent: a.percent },
      ...store.read("ga.attempts").filter(x => x.id !== a.id)].slice(0, 50));
  }
};

/** Runs an action with the control disabled and shows any error in the view's #message. */
export function action(view, element, event, fn) {
  element[event] = async e => {
    e.preventDefault();
    const button = e.submitter || element;
    const out = view.querySelector("#message");
    button.disabled = true;
    out.textContent = "";
    try { await fn(e); }
    catch (err) {
      out.textContent = err.message;
      out.scrollIntoView({ block: "nearest" });
    }
    finally { button.disabled = false; }
  };
}
export const message = `<p id="message" class="error" role="alert"></p>`;
export const tag = text => `<span class="tag">${esc(String(text).replaceAll("_", " ").toLowerCase())}</span>`;

export const card = (href, title, meta, body = "") =>
  `<a class="card" href="${esc(href)}"><small>${esc(meta)}</small><h3>${esc(title)}</h3>${body ? `<p>${esc(body)}</p>` : ""}</a>`;

export const lessonCard = l => card(`#/lesson/${l.id}`, l.title,
  `${l.courseTitle} · Lesson ${l.lessonNumber} · ${l.durationMinutes} min`);
