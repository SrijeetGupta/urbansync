const TOKEN_KEY = 'urbansync_jwt_token';

const rawBase = (import.meta.env.VITE_API_BASE_URL || '/api').replace(/\/+$/, '');
export const API_BASE = rawBase;
export const API_ORIGIN = rawBase.endsWith('/api') ? rawBase.slice(0, -4) : rawBase;

export function getToken() {
  return localStorage.getItem(TOKEN_KEY) || '';
}

export function setToken(token) {
  if (token) {
    localStorage.setItem(TOKEN_KEY, token);
  }
}

export function clearToken() {
  localStorage.removeItem(TOKEN_KEY);
}

export function resolveImageUrl(pathOrUrl) {
  if (!pathOrUrl) return '';
  if (
    pathOrUrl.startsWith('http://') ||
    pathOrUrl.startsWith('https://') ||
    pathOrUrl.startsWith('blob:') ||
    pathOrUrl.startsWith('data:')
  ) {
    return pathOrUrl;
  }
  if (pathOrUrl.startsWith('/')) {
    return `${API_ORIGIN}${pathOrUrl}`;
  }
  return `${API_ORIGIN}/${pathOrUrl}`;
}

export async function apiRequest(path, options = {}) {
  const { method = 'GET', body, headers = {}, auth = true } = options;
  const finalHeaders = { ...headers };

  if (auth) {
    const token = getToken();
    if (token) {
      finalHeaders.Authorization = `Bearer ${token}`;
    }
  }

  let finalBody = body;
  if (body && !(body instanceof FormData) && typeof body !== 'string') {
    finalHeaders['Content-Type'] = 'application/json';
    finalBody = JSON.stringify(body);
  }

  const response = await fetch(`${API_BASE}${path}`, {
    method,
    headers: {
      'Cache-Control': 'no-cache',
      Pragma: 'no-cache',
      ...finalHeaders,
    },
    cache: 'no-store',
    body: finalBody,
  });

  const text = await response.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = { message: text };
    }
  }

  if (!response.ok) {
    const err = new Error(
      (data && (data.message || data.error)) || `Request failed (${response.status})`
    );
    err.status = response.status;
    err.data = data;
    throw err;
  }

  return data;
}

export const authApi = {
  login: (email, password) =>
    apiRequest('/auth/login', {
      method: 'POST',
      body: { email, password },
      auth: false,
    }),
  register: (payload) =>
    apiRequest('/auth/register', {
      method: 'POST',
      body: payload,
      auth: false,
    }),
  me: () => apiRequest('/auth/me'),
};

export const userApi = {
  getProfile: () => apiRequest('/users/me'),
  updateProfile: (payload) =>
    apiRequest('/users/me', {
      method: 'PUT',
      body: payload,
    }),
};

export const departmentApi = {
  list: () => apiRequest('/departments', { auth: false }),
  create: (payload) =>
    apiRequest('/departments', {
      method: 'POST',
      body: payload,
    }),
  remove: (id) =>
    apiRequest(`/departments/${encodeURIComponent(id)}`, {
      method: 'DELETE',
    }),
};

export const contractorApi = {
  list: () => apiRequest('/contractors'),
  create: (payload) =>
    apiRequest('/contractors', {
      method: 'POST',
      body: payload,
    }),
};

export const grievanceApi = {
  getPublicFeed: () => apiRequest('/grievances/feed', { auth: false }),
  trackById: (id) =>
    apiRequest(`/grievances/track/${encodeURIComponent(id)}`, { auth: false }),
  getMy: () => apiRequest('/grievances/my'),
  getAll: (status) => {
    const query =
      status && status !== 'All' ? `?status=${encodeURIComponent(status)}` : '';
    return apiRequest(`/grievances${query}`);
  },
  createMultipart: (formData) =>
    apiRequest('/grievances', {
      method: 'POST',
      body: formData,
    }),
  accept: (id, payload) =>
    apiRequest(`/grievances/${encodeURIComponent(id)}/accept`, {
      method: 'POST',
      body: payload,
    }),
  reject: (id, payload) =>
    apiRequest(`/grievances/${encodeURIComponent(id)}/reject`, {
      method: 'POST',
      body: payload,
    }),
  markInProgress: (id, payload) =>
    apiRequest(`/grievances/${encodeURIComponent(id)}/in-progress`, {
      method: 'POST',
      body: payload,
    }),
  resolveMultipart: (id, formData) =>
    apiRequest(`/grievances/${encodeURIComponent(id)}/resolve`, {
      method: 'POST',
      body: formData,
    }),
};

export const publicApi = {
  getOfficers: () => apiRequest('/public/officers', { auth: false }),
  getFaqs: () => apiRequest('/public/faqs', { auth: false }),
};
