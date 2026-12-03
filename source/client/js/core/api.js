/** Same-origin REST client. CSRF protection is enabled for all mutations. */
let csrfToken = null;
export function setCsrfToken(value) { csrfToken = value || null; }
export async function api(path, { method='GET', body, token, signal } = {}) {
  const headers = {Accept:'application/json'};
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (token) headers['X-Player-Token'] = token;
  if (!['GET','HEAD','OPTIONS'].includes(method.toUpperCase()) && csrfToken) headers['X-CSRF-TOKEN'] = csrfToken;
  let response;
  try {
    response = await fetch(`/api${path}`, {
      method, headers, body: body === undefined ? undefined : JSON.stringify(body),
      credentials:'same-origin', signal, cache:'no-store',
    });
  } catch {
    throw new Error('Không thể kết nối đến máy chủ. Kiểm tra kết nối mạng hoặc Docker.');
  }
  if (response.status === 204) return null;
  let data;
  try { data = await response.json(); } catch { data = {}; }
  if (!response.ok) {
    const error = new Error(data.message || `Máy chủ trả về HTTP ${response.status}`);
    error.code = data.code || String(response.status);
    throw error;
  }
  return data;
}
