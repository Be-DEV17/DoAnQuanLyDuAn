import { BACKOFFICE_ROLES } from './config.js';
import { api } from './api.js';

const TOKEN_KEY = 'zenflow_jwt_token';
const USER_KEY = 'zenflow_user_profile';

export function getToken() {
  return localStorage.getItem(TOKEN_KEY) || '';
}

export function getUser() {
  try {
    const raw = localStorage.getItem(USER_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function saveSession(token, user) {
  if (token) localStorage.setItem(TOKEN_KEY, token);
  if (user) localStorage.setItem(USER_KEY, JSON.stringify(user));
}

export function clearSession() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
  localStorage.removeItem('zenflow_chat_session_customer');
  localStorage.removeItem('zenflow_chat_session_admin');
}

export function isLoggedIn() {
  return Boolean(getToken() && getUser());
}

export function hasRole(...roles) {
  const user = getUser();
  if (!user?.role) return false;
  return roles.map((r) => r.toUpperCase()).includes(user.role.toUpperCase());
}

export function isBackofficeUser() {
  const user = getUser();
  return Boolean(user?.role && BACKOFFICE_ROLES.includes(user.role.toUpperCase()));
}

export async function refreshProfile() {
  if (!getToken()) return null;
  try {
    const res = await api.get('/api/auth/me', { auth: true });
    if (res?.data) {
      saveSession(getToken(), res.data);
      return res.data;
    }
  } catch {
    return null;
  }
  return null;
}

export async function performLogout() {
  try {
    if (getToken()) {
      await api.post('/api/auth/logout', null, { auth: true, skipUnauthorizedRedirect: true });
    }
  } catch {
    // Ignore errors during logout and always clear client session
  } finally {
    clearSession();
  }
}

export function requireAuth(allowedRoles = null) {
  if (!isLoggedIn()) {
    const next = encodeURIComponent(window.location.pathname + window.location.search);
    window.location.href = `auth.html?next=${next}`;
    return false;
  }
  if (allowedRoles && !hasRole(...allowedRoles)) {
    window.location.href = 'student.html?forbidden=1';
    return false;
  }
  return true;
}
