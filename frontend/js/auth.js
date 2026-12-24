import { config } from "./config.js";

const KEY = "ga.auth"; // sessionStorage: cleared when the tab closes
export const authHeader = () => sessionStorage.getItem(KEY);
export const signedIn = () => !!authHeader();
export const localSignIn = (user, password) => sessionStorage.setItem(KEY,
  "Basic " + btoa(String.fromCharCode(...new TextEncoder().encode(`${user}:${password}`))));
export const clearSession = () => sessionStorage.removeItem(KEY);

const b64url = bytes => btoa(String.fromCharCode(...bytes)).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
const redirectUri = () => location.origin + location.pathname;

export function signOut() {
  clearSession();
  if (config.authMode === "cognito") location.assign(`${config.cognitoDomain}/logout?` +
    new URLSearchParams({ client_id: config.cognitoClientId, logout_uri: redirectUri() }));
}

/** Cognito hosted pages handle registration, verification and password reset. PKCE, no client secret. */
export async function cognitoSignIn() {
  const verifier = b64url(crypto.getRandomValues(new Uint8Array(32)));
  const state = b64url(crypto.getRandomValues(new Uint8Array(16)));
  sessionStorage.setItem("ga.pkce", JSON.stringify({ verifier, state }));
  const challenge = b64url(new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(verifier))));
  location.assign(`${config.cognitoDomain}/oauth2/authorize?` + new URLSearchParams({
    response_type: "code", client_id: config.cognitoClientId, redirect_uri: redirectUri(),
    scope: "openid email", state, code_challenge: challenge, code_challenge_method: "S256"
  }));
}

export async function completeCognitoSignIn() {
  const params = new URLSearchParams(location.search);
  if (config.authMode !== "cognito" || !params.has("code")) return;
  const saved = JSON.parse(sessionStorage.getItem("ga.pkce") || "{}");
  sessionStorage.removeItem("ga.pkce");
  if (saved.state && saved.state === params.get("state")) {
    const res = await fetch(`${config.cognitoDomain}/oauth2/token`, {
      method: "POST",
      body: new URLSearchParams({ grant_type: "authorization_code", client_id: config.cognitoClientId,
        code: params.get("code"), redirect_uri: redirectUri(), code_verifier: saved.verifier })
    });
    if (res.ok) sessionStorage.setItem(KEY, "Bearer " + (await res.json()).access_token);
  }
  history.replaceState(null, "", redirectUri() + "#/account");
}
