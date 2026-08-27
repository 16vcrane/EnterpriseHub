const API_BASE = import.meta.env.VITE_API_BASE || "/api/v1";
const TOKEN_KEY = "enterprisehub.access-token";

export function savedToken() {
  return localStorage.getItem(TOKEN_KEY);
}

export function clearToken() {
  localStorage.removeItem(TOKEN_KEY);
}

export function saveToken(token) {
  localStorage.setItem(TOKEN_KEY, token);
}

export async function request(path, options = {}) {
  const headers = new Headers(options.headers || {});
  const token = savedToken();
  if (token) {
    headers.set("Authorization", `Bearer ${token}`);
  }
  if (options.body && !headers.has("Content-Type")) {
    headers.set("Content-Type", "application/json");
  }
  const response = await fetch(`${API_BASE}${path}`, { ...options, headers });
  const result = await response.json().catch(() => null);
  if (!response.ok || result?.code !== "0") {
    const error = new Error(result?.message || `Request failed (${response.status})`);
    error.status = response.status;
    throw error;
  }
  return result.data;
}

export async function login(username, password) {
  const result = await request("/auth/login", {
    method: "POST",
    body: JSON.stringify({ username, password, deviceInfo: "EnterpriseHub Admin" })
  });
  saveToken(result.accessToken);
  return result;
}
