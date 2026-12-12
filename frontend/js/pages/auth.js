import { api, applyFormErrors } from '../api.js';
import { BACKOFFICE_ROLES } from '../config.js';
import { saveSession, isLoggedIn, isBackofficeUser } from '../auth-state.js';
import { mountLayout, escapeHtml, showToast } from '../ui.js';

mountLayout('auth');

const qs = new URLSearchParams(window.location.search);
if (qs.get('expired') === '1') {
  document.getElementById('auth-banner').innerHTML = `
    <div class="alert alert-warning">Phiên đăng nhập của bạn đã hết hạn hoặc đã đăng xuất. Vui lòng đăng nhập lại.</div>
  `;
}

if (isLoggedIn() && qs.get('expired') !== '1') {
  window.location.href = isBackofficeUser() ? 'admin.html' : 'student.html';
}

function switchTab(tab) {
  document.querySelectorAll('[data-auth-tab]').forEach((b) => {
    b.classList.toggle('active', b.dataset.authTab === tab);
  });
  document.getElementById('login-form').classList.toggle('hidden', tab !== 'login');
  document.getElementById('register-form').classList.toggle('hidden', tab !== 'register');
  document.getElementById('forgot-section').classList.toggle('hidden', tab !== 'forgot');
}

document.querySelectorAll('[data-auth-tab]').forEach((btn) => {
  btn.addEventListener('click', () => switchTab(btn.dataset.authTab));
});

function redirectAfterAuth(user) {
  const next = qs.get('next');
  if (next && !next.includes('auth.html')) {
    window.location.href = next;
    return;
  }
  const role = (user?.role || '').toUpperCase();
  window.location.href = BACKOFFICE_ROLES.includes(role) ? 'admin.html' : 'student.html';
}

// Login (SRS 2.9)
document.getElementById('login-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const form = e.target;
  const alertBox = document.getElementById('login-alert');
  alertBox.innerHTML = '';
  const fd = new FormData(form);
  const btn = form.querySelector('button[type="submit"]');
  btn.disabled = true;

  try {
    const res = await api.post('/api/auth/login', {
      email: fd.get('email')?.trim(),
      password: fd.get('password')
    }, { noAuth: true, skipUnauthorizedRedirect: true });

    saveSession(res.data.accessToken, res.data.user);
    showToast('Đăng nhập thành công!', 'success');
    redirectAfterAuth(res.data.user);
  } catch (err) {
    applyFormErrors(form, err);
    const cls = err.status === 423 ? 'alert-warning' : 'alert-danger';
    alertBox.innerHTML = `<div class="alert ${cls}">${escapeHtml(err.message)}</div>`;
  } finally {
    btn.disabled = false;
  }
});

// Register (SRS 2.8)
document.getElementById('register-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const form = e.target;
  const alertBox = document.getElementById('register-alert');
  alertBox.innerHTML = '';
  const fd = new FormData(form);
  const btn = form.querySelector('button[type="submit"]');
  btn.disabled = true;

  try {
    const res = await api.post('/api/auth/register', {
      fullName: fd.get('fullName')?.trim(),
      email: fd.get('email')?.trim(),
      phone: fd.get('phone')?.trim() || null,
      password: fd.get('password')
    }, { noAuth: true, skipUnauthorizedRedirect: true });

    saveSession(res.data.accessToken, res.data.user);
    showToast('Đăng ký tài khoản học viên thành công!', 'success');
    redirectAfterAuth(res.data.user);
  } catch (err) {
    applyFormErrors(form, err);
    alertBox.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
  } finally {
    btn.disabled = false;
  }
});

// Forgot password (SRS 1.3.14)
document.getElementById('forgot-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const form = e.target;
  const alertBox = document.getElementById('forgot-alert');
  alertBox.innerHTML = '';
  const fd = new FormData(form);
  const btn = form.querySelector('button[type="submit"]');
  btn.disabled = true;

  try {
    const res = await api.post('/api/auth/forgot-password', {
      email: fd.get('email')?.trim()
    }, { noAuth: true });
    const resetToken = res?.data?.resetToken;
    alertBox.innerHTML = `
      <div class="alert alert-success">
        ${escapeHtml(res.message || 'Nếu email tồn tại trong hệ thống, hướng dẫn khôi phục đã được gửi.')}
        ${resetToken ? `<div class="mt-sm text-xs">Mã khôi phục (môi trường test): <code>${escapeHtml(resetToken)}</code></div>` : ''}
      </div>
    `;
  } catch (err) {
    applyFormErrors(form, err);
    alertBox.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
  } finally {
    btn.disabled = false;
  }
});

// Reset password
document.getElementById('reset-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const form = e.target;
  const alertBox = document.getElementById('reset-alert');
  alertBox.innerHTML = '';
  const fd = new FormData(form);
  const btn = form.querySelector('button[type="submit"]');
  btn.disabled = true;

  try {
    const res = await api.post('/api/auth/reset-password', {
      token: fd.get('token')?.trim(),
      newPassword: fd.get('newPassword')
    }, { noAuth: true });
    alertBox.innerHTML = `<div class="alert alert-success">${escapeHtml(res.message || 'Đặt lại mật khẩu thành công!')}</div>`;
    form.reset();
    showToast('Đặt lại mật khẩu thành công! Bạn có thể đăng nhập ngay.', 'success');
    setTimeout(() => switchTab('login'), 900);
  } catch (err) {
    applyFormErrors(form, err);
    alertBox.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
  } finally {
    btn.disabled = false;
  }
});
