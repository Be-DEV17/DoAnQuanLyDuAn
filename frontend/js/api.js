import { API_BASE_URL } from './config.js';
import { getToken, clearSession } from './auth-state.js';

export class ApiError extends Error {
  constructor(message, status, fieldErrors = null, raw = null) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.fieldErrors = fieldErrors;
    this.raw = raw;
  }
}

/**
 * Core HTTP client for ZenflowYOGA Spring Boot Backend (SRS v1.1).
 * Automatically attaches JWT Bearer token and normalizes ApiResponse<T>.
 */
export async function apiRequest(path, options = {}) {
  const {
    method = 'GET',
    body = null,
    auth = false,
    headers = {},
    skipUnauthorizedRedirect = false
  } = options;

  const finalHeaders = {
    Accept: 'application/json',
    ...headers
  };

  if (body !== null && !(body instanceof FormData)) {
    finalHeaders['Content-Type'] = 'application/json';
  }

  const token = getToken();
  if (token && (auth || !options.noAuth)) {
    finalHeaders.Authorization = `Bearer ${token}`;
  }

  let response;
  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      method,
      headers: finalHeaders,
      body: body !== null ? (body instanceof FormData ? body : JSON.stringify(body)) : undefined
    });
  } catch (networkErr) {
    throw new ApiError(
      'Không thể kết nối tới máy chủ Backend (' + API_BASE_URL + '). Vui lòng kiểm tra server đã chạy chưa.',
      0
    );
  }

  let payload = null;
  const contentType = response.headers.get('content-type') || '';
  if (contentType.includes('application/json')) {
    try {
      payload = await response.json();
    } catch {
      payload = null;
    }
  }

  if (!response.ok) {
    const status = response.status;
    let msg = payload?.message || `Yêu cầu thất bại (HTTP ${status})`;
    let fieldErrors = null;

    if ((status === 400 || status === 422) && payload?.data && typeof payload.data === 'object' && !Array.isArray(payload.data)) {
      fieldErrors = payload.data;
    }

    if (status === 401 && !skipUnauthorizedRedirect && token) {
      clearSession();
      const onAuthPage = window.location.pathname.endsWith('auth.html');
      if (!onAuthPage) {
        const next = encodeURIComponent(window.location.pathname + window.location.search);
        window.location.href = `auth.html?expired=1&next=${next}`;
      }
    }

    if (status === 423 && !payload?.message) {
      msg = 'Tài khoản tạm thời bị khóa do nhập sai mật khẩu quá nhiều lần. Vui lòng thử lại sau.';
    } else if (status === 429 && !payload?.message) {
      msg = 'Bạn gửi yêu cầu quá nhanh. Vui lòng đợi một lát rồi thử lại.';
    } else if (status === 403 && !payload?.message) {
      msg = 'Bạn không có quyền thực hiện thao tác này.';
    }

    throw new ApiError(msg, status, fieldErrors, payload);
  }

  return payload;
}

export const api = {
  get: (path, opts = {}) => apiRequest(path, { ...opts, method: 'GET' }),
  post: (path, body, opts = {}) => apiRequest(path, { ...opts, method: 'POST', body }),
  put: (path, body, opts = {}) => apiRequest(path, { ...opts, method: 'PUT', body }),
  patch: (path, body = null, opts = {}) => apiRequest(path, { ...opts, method: 'PATCH', body }),
  delete: (path, opts = {}) => apiRequest(path, { ...opts, method: 'DELETE' })
};

/**
 * Helper to bind backend validation fieldErrors directly to form inputs.
 */
export function applyFormErrors(formEl, err) {
  if (!formEl) return;
  formEl.querySelectorAll('.field-error').forEach((el) => el.remove());
  formEl.querySelectorAll('.is-invalid').forEach((el) => el.classList.remove('is-invalid'));

  if (err?.fieldErrors) {
    Object.entries(err.fieldErrors).forEach(([field, msg]) => {
      const input = formEl.querySelector(`[name="${field}"]`);
      if (input) {
        input.classList.add('is-invalid');
        const span = document.createElement('span');
        span.className = 'field-error';
        span.textContent = msg;
        input.insertAdjacentElement('afterend', span);
      }
    });
  }
}
