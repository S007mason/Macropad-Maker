let token = localStorage.getItem('mm_token') || null;
export const getToken = () => token;
export function setToken(t) {
  token = t;
  t ? localStorage.setItem('mm_token', t) : localStorage.removeItem('mm_token');
}

async function request(path, { method = 'GET', body, raw = false } = {}) {
  const headers = {};
  if (body) headers['Content-Type'] = 'application/json';
  if (token) headers.Authorization = `Bearer ${token}`;
  const res = await fetch(`/api${path}`, { method, headers, body: body ? JSON.stringify(body) : undefined });
  if (!res.ok) {
    let msg = `Error ${res.status}`;
    try { msg = (await res.json()).error || msg; } catch { /* sin cuerpo */ }
    const err = new Error(msg);
    err.status = res.status;
    throw err;
  }
  if (res.status === 204) return null;
  return raw ? res.arrayBuffer() : res.json();
}

export const api = {
  register: (b) => request('/auth/register', { method: 'POST', body: b }),
  login: (b) => request('/auth/login', { method: 'POST', body: b }),
  logout: () => request('/auth/logout', { method: 'POST' }),
  catalog: () => request('/catalog'),
  listProjects: () => request('/projects'),
  getProject: (id) => request(`/projects/${id}`),
  createProject: (b) => request('/projects', { method: 'POST', body: b }),
  updateProject: (id, b) => request(`/projects/${id}`, { method: 'PUT', body: b }),
  deleteProject: (id) => request(`/projects/${id}`, { method: 'DELETE' }),
  generate: (b) => request('/generate', { method: 'POST', body: b }),
  file: (url) => request(url.replace(/^\/api/, ''), { raw: true }),
};

export async function downloadBlob(buffer, name, type) {
  const url = URL.createObjectURL(new Blob([buffer], { type }));
  const a = Object.assign(document.createElement('a'), { href: url, download: name });
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 2000);
}
