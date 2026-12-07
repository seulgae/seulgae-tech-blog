/**
 * 블로그 API 호출. 같은 주소(/api)로 세션 쿠키를 보내고,
 * 쓰기 요청에는 XSRF-TOKEN 쿠키 값을 X-XSRF-TOKEN 헤더로 싣습니다.
 */
export class ApiError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

function readCookie(name) {
  const found = document.cookie.split("; ").find((part) => part.startsWith(`${name}=`));
  return found ? decodeURIComponent(found.slice(name.length + 1)) : null;
}

async function ensureCsrfCookie() {
  if (!readCookie("XSRF-TOKEN")) {
    await fetch("/api/auth/csrf", { credentials: "same-origin" });
  }
}

async function request(method, path, body) {
  const write = method !== "GET";
  if (write) await ensureCsrfCookie();
  const headers = {};
  if (body !== undefined) headers["Content-Type"] = "application/json";
  if (write) headers["X-XSRF-TOKEN"] = readCookie("XSRF-TOKEN") ?? "";

  const response = await fetch(path, {
    method,
    headers,
    credentials: "same-origin",
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });
  if (response.status === 204) return null;
  const data = await response.json().catch(() => null);
  if (!response.ok) {
    throw new ApiError(response.status, data?.message ?? `요청에 실패했습니다. (${response.status})`);
  }
  return data;
}

export const api = {
  get: (path) => request("GET", path),
  post: (path, body) => request("POST", path, body),
  put: (path, body) => request("PUT", path, body),
  delete: (path) => request("DELETE", path),
};

/** 목록 조회 주소를 만듭니다. 빈 값은 뺍니다. */
export function postsPath({ category, tag, q, page = 0, size = 20 } = {}) {
  const params = new URLSearchParams();
  if (category) params.set("category", category);
  if (tag) params.set("tag", tag);
  if (q) params.set("q", q);
  params.set("page", String(page));
  params.set("size", String(size));
  return `/api/posts?${params}`;
}

const enc = encodeURIComponent;

/** 쿼리 문자열. 비어 있는 값은 뺍니다. */
function qs(params) {
  const p = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== "") p.set(k, String(v));
  });
  const s = p.toString();
  return s ? `?${s}` : "";
}

/** 엔드포인트별 호출 함수 모음. */
export const authApi = {
  me: () => api.get("/api/auth/me"),
  login: (username, password) => api.post("/api/auth/login", { username, password }),
  logout: () => api.post("/api/auth/logout"),
  signup: (body) => api.post("/api/auth/signup", body),
};

export const postApi = {
  list: (opts) => api.get(postsPath(opts)),
  get: (slug) => api.get(`/api/posts/${enc(slug)}`),
  create: (body) => api.post("/api/posts", body),
  update: (slug, body) => api.put(`/api/posts/${enc(slug)}`, body),
  remove: (slug) => api.delete(`/api/posts/${enc(slug)}`),
  categories: () => api.get("/api/categories"),
};

export const commentApi = {
  list: (slug) => api.get(`/api/posts/${enc(slug)}/comments`),
  create: (slug, { body, parentId }) => api.post(`/api/posts/${enc(slug)}/comments`, { body, parentId }),
  update: (slug, id, { body, parentId }) => api.put(`/api/posts/${enc(slug)}/comments/${id}`, { body, parentId }),
  remove: (slug, id) => api.delete(`/api/posts/${enc(slug)}/comments/${id}`),
};

export const adminApi = {
  dashboard: () => api.get("/api/admin/dashboard"),
  members: (status) => api.get(`/api/admin/members${qs({ status })}`),
  setMemberStatus: (id, status) => api.put(`/api/admin/members/${id}/status`, { status }),
  setMemberGrade: (id, grade) => api.put(`/api/admin/members/${id}/grade`, { grade }),
  posts: ({ includeDeleted, page = 0, size = 20 } = {}) =>
    api.get(`/api/admin/posts${qs({ includeDeleted, page, size })}`),
  restorePost: (slug) => api.post(`/api/admin/posts/${enc(slug)}/restore`),
  removePost: (slug) => api.delete(`/api/admin/posts/${enc(slug)}`),
  comments: ({ page = 0, size = 20 } = {}) => api.get(`/api/admin/comments${qs({ page, size })}`),
  removeComment: (id) => api.delete(`/api/admin/comments/${id}`),
};
