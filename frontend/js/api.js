import { config } from "./config.js";
import { authHeader, clearSession } from "./auth.js";

export async function api(path, { method = "GET", body } = {}) {
  const headers = {};
  if (authHeader()) headers.Authorization = authHeader();
  if (body && !(body instanceof FormData)) {
    headers["Content-Type"] = "application/json";
    body = JSON.stringify(body);
  }
  let res;
  try {
    res = await fetch(`${config.apiBase}/api/v1${path}`, { method, headers, body });
  } catch {
    throw new Error("Cannot reach the server. Check your connection, then try again.");
  }
  if (res.status === 401) clearSession();
  if (!res.ok) {
    const problem = await res.json().catch(() => ({}));
    const error = new Error(problem.detail || (res.status === 429 ? "Too many requests. Wait a minute." : `Request failed (${res.status})`));
    error.status = res.status;
    throw error;
  }
  const text = await res.text();
  return text ? JSON.parse(text) : null;
}
