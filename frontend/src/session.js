export async function requestWithCsrf(path, options) {
  const tokenResponse = await fetch('/api/auth/csrf', {
    credentials: 'same-origin',
    cache: 'no-store',
  });
  if (!tokenResponse.ok) throw new Error('Không lấy được mã xác thực yêu cầu.');

  const { headerName, token } = await tokenResponse.json();
  const headers = new Headers(options.headers);
  headers.set(headerName, token);
  return fetch(path, { ...options, headers, credentials: 'same-origin' });
}

export async function logout() {
  const response = await requestWithCsrf('/api/auth/logout', { method: 'POST' });
  if (!response.ok) throw new Error('Không thể đăng xuất. Vui lòng thử lại.');
}
