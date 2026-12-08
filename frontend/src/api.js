const API_BASE = import.meta.env.VITE_API_BASE || "";

async function request(path, options = {}) {
  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers: {
      ...(options.body ? { "Content-Type": "application/json" } : {}),
      ...options.headers
    }
  });
  if (!response.ok) {
    const body = await response.json().catch(() => ({}));
    throw new Error(body.error || body.message || `Request failed (${response.status})`);
  }
  return response.json();
}

export const api = {
  health: () => request("/api/health"),
  modules: () => request("/api/v1/modules"),
  createWebsiteJob: (payload) => request("/api/v1/jobs/website", {
    method: "POST",
    body: JSON.stringify(payload)
  }),
  getJob: (id) => request(`/api/v1/jobs/${id}`),
  getResults: (id) => request(`/api/v1/jobs/${id}/results`)
};
