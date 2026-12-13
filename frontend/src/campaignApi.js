import { loginFor } from './adminRoutes.js';
import { requestWithCsrf } from './session.js';

export async function campaignRequest(path, { method = 'GET', body, signal } = {}) {
  const response = method === 'GET'
    ? await fetch(path, { credentials: 'same-origin', cache: 'no-store', signal })
    : await requestWithCsrf(path, {
      method,
      headers: body === undefined ? undefined : { 'Content-Type': 'application/json' },
      body: body === undefined ? undefined : JSON.stringify(body),
    });

  if (response.ok) return response.json();
  if (response.status === 401) {
    window.location.replace(loginFor(window.location.pathname.replace(/\/$/, '')));
  }
  if (response.status === 403) {
    throw new Error(method === 'GET' ? 'Tài khoản này không có quyền truy cập trang.' : 'Yêu cầu bị từ chối. Vui lòng thử lại.');
  }
  const problem = await response.json().catch(() => null);
  throw new Error(problem?.message || problem?.detail || `Không thực hiện được yêu cầu (mã ${response.status}).`);
}
