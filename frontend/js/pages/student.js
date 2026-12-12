import { api, applyFormErrors } from '../api.js';
import { FALLBACK_IMAGES, ROLE_LABELS } from '../config.js';
import { requireAuth, getUser, refreshProfile, performLogout, saveSession, getToken } from '../auth-state.js';
import {
  mountLayout,
  escapeHtml,
  formatVnd,
  formatDate,
  formatDateTime,
  formatLabel,
  safeImageUrl,
  statusBadge,
  showToast
} from '../ui.js';

if (!requireAuth()) {
  throw new Error('Redirecting to login');
}

mountLayout('student');

if (new URLSearchParams(window.location.search).get('forbidden') === '1') {
  document.getElementById('student-global-alert').innerHTML = `
    <div class="alert alert-warning">Tài khoản của bạn không có quyền truy cập trang Quản trị nội bộ.</div>
  `;
}

function switchTab(tab) {
  document.querySelectorAll('[data-stab]').forEach((b) => b.classList.toggle('active', b.dataset.stab === tab));
  ['courses', 'activate', 'orders', 'notifications', 'profile'].forEach((t) => {
    document.getElementById(`stab-${t}`).classList.toggle('hidden', t !== tab);
  });
}

document.querySelectorAll('[data-stab]').forEach((btn) => {
  btn.addEventListener('click', () => switchTab(btn.dataset.stab));
});

document.getElementById('sidebar-logout-btn').addEventListener('click', async () => {
  await performLogout();
  showToast('Đã đăng xuất thành công', 'success');
  setTimeout(() => { window.location.href = 'index.html'; }, 350);
});

function renderProfileHeader(u) {
  if (!u) return;
  const initials = (u.fullName || 'HV').trim().split(/\s+/).slice(-2).map((w) => w[0]).join('').toUpperCase();
  document.getElementById('student-avatar').textContent = initials;
  document.getElementById('student-name').textContent = u.fullName || 'Học viên';
  document.getElementById('student-role-badge').textContent = ROLE_LABELS[u.role] || u.role;
  document.getElementById('prof-email').value = u.email || '';
  document.getElementById('prof-name').value = u.fullName || '';
  document.getElementById('prof-phone').value = u.phone || '';
  document.getElementById('prof-avatar').value = u.avatarUrl || '';
}

async function loadEnrollments() {
  const grid = document.getElementById('my-enrollments-grid');
  try {
    const res = await api.get('/api/enrollments/my', { auth: true });
    const list = res?.data || [];
    document.getElementById('cnt-enrollments').textContent = String(list.length);
    if (!list.length) {
      grid.innerHTML = `
        <div class="empty-state" style="grid-column:1/-1;">
          <p class="mb-sm">Bạn chưa có khóa học Online nào được kích hoạt.</p>
          <a href="courses.html" class="btn btn-primary btn-sm">Khám phá Khóa học Online</a>
        </div>
      `;
      return;
    }

    grid.innerHTML = list.map((e) => {
      const pct = e.progressPercent || 0;
      const active = (e.status || '').toUpperCase() === 'ACTIVE';
      return `
        <article class="card card-hover">
          <div class="card-media">
            <img src="${escapeHtml(safeImageUrl(e.thumbnailUrl, 'course', e.courseId))}" alt="${escapeHtml(e.courseTitle)}">
            <div class="card-badges-top">
              ${statusBadge(e.status)}
              <span class="badge badge-dark">${escapeHtml(formatLabel(e.grantSource, 'Mua khóa học'))}</span>
            </div>
          </div>
          <div class="card-body">
            <h3 class="card-title">${escapeHtml(e.courseTitle)}</h3>
            <p class="text-xs text-muted mb-sm">
              Cấp quyền: ${formatDate(e.grantedAt)} • Hạn học: ${e.expiresAt ? formatDate(e.expiresAt) : 'Học mãi mãi'}
            </p>
            ${e.revokedReason ? `<div class="alert alert-danger text-xs">Lý do thu hồi: ${escapeHtml(e.revokedReason)}</div>` : ''}
            <div class="progress-wrap">
              <div class="progress-label">
                <span>Tiến độ hoàn thành</span>
                <strong>${pct}%</strong>
              </div>
              <div class="progress-track">
                <div class="progress-fill ${pct >= 100 ? 'success' : ''}" style="width:${pct}%;"></div>
              </div>
            </div>
            <div class="card-footer-single">
              ${active
                ? `<a href="course-learn.html?courseId=${e.courseId}" class="btn btn-primary btn-sm btn-block">▶ Vào phòng học Video</a>`
                : `<button type="button" class="btn btn-outline btn-sm btn-block" disabled>Quyền học đã tạm ngưng</button>`}
            </div>
          </div>
        </article>
      `;
    }).join('');
  } catch (err) {
    grid.innerHTML = `<div class="alert alert-danger" style="grid-column:1/-1;">${escapeHtml(err.message)}</div>`;
  }
}

async function loadOrdersAndPayments() {
  const ordersBody = document.getElementById('my-orders-tbody');
  const paymentsBody = document.getElementById('my-payments-tbody');

  try {
    const [ordRes, payRes] = await Promise.all([
      api.get('/api/orders/my', { auth: true }),
      api.get('/api/payments/my', { auth: true })
    ]);
    const orders = ordRes?.data || [];
    const payments = payRes?.data || [];
    document.getElementById('cnt-orders').textContent = String(orders.length);

    ordersBody.innerHTML = orders.length
      ? orders.map((o) => {
          const st = (o.status || '').toUpperCase();
          const canCancel = ['PENDING', 'PENDING_PAYMENT', 'AWAITING_VERIFICATION'].includes(st);
          return `
            <tr>
              <td><code>${escapeHtml(o.orderCode)}</code><br><span class="text-xs text-muted">${formatDateTime(o.createdAt)}</span></td>
              <td><strong>${escapeHtml(o.courseTitle)}</strong>${o.promotionCode ? `<br><span class="badge badge-primary">Mã ${escapeHtml(o.promotionCode)}</span>` : ''}</td>
              <td><strong>${formatVnd(o.finalAmount)}</strong></td>
              <td>${escapeHtml(formatLabel(o.paymentMethod, 'Chưa chọn'))}</td>
              <td>${statusBadge(o.status)}</td>
              <td>
                ${canCancel ? `<button type="button" class="btn btn-outline btn-sm" data-cancel-order="${escapeHtml(o.orderCode)}">Hủy đơn</button>` : '—'}
              </td>
            </tr>
          `;
        }).join('')
      : `<tr><td colspan="6" class="text-center text-muted" style="padding:28px;">Bạn chưa có đơn hàng nào.</td></tr>`;

    ordersBody.querySelectorAll('[data-cancel-order]').forEach((btn) => {
      btn.addEventListener('click', async () => {
        if (!confirm(`Xác nhận hủy đơn hàng ${btn.dataset.cancelOrder}?`)) return;
        try {
          await api.patch(`/api/orders/${encodeURIComponent(btn.dataset.cancelOrder)}/cancel`, null, { auth: true });
          showToast('Đã hủy đơn hàng', 'success');
          loadOrdersAndPayments();
        } catch (err) {
          showToast(err.message, 'error');
        }
      });
    });

    paymentsBody.innerHTML = payments.length
      ? payments.map((p) => {
          const canProof = ['PENDING_VERIFICATION', 'NEED_MORE_INFO'].includes((p.status || '').toUpperCase())
            && p.method === 'BANK_TRANSFER';
          return `
            <tr>
              <td><code>${escapeHtml(p.transactionRef)}</code></td>
              <td><code>${escapeHtml(p.orderCode)}</code></td>
              <td><strong>${formatVnd(p.amount)}</strong></td>
              <td>${escapeHtml(formatLabel(p.method))}</td>
              <td>${statusBadge(p.status)}</td>
              <td>
                <div class="text-xs">${escapeHtml(p.proofNote || p.verificationNote || '—')}</div>
                ${canProof ? `<button type="button" class="btn btn-ghost btn-sm mt-sm" data-proof-pid="${p.id}">Gửi / Bổ sung chứng từ</button>` : ''}
              </td>
            </tr>
          `;
        }).join('')
      : `<tr><td colspan="6" class="text-center text-muted" style="padding:28px;">Chưa có giao dịch thanh toán nào.</td></tr>`;

    paymentsBody.querySelectorAll('[data-proof-pid]').forEach((btn) => {
      btn.addEventListener('click', () => openProofModal(btn.dataset.proofPid));
    });
  } catch (err) {
    ordersBody.innerHTML = `<tr><td colspan="6"><div class="alert alert-danger">${escapeHtml(err.message)}</div></td></tr>`;
  }
}

function openProofModal(paymentId) {
  document.getElementById('proof-modal')?.remove();
  const backdrop = document.createElement('div');
  backdrop.id = 'proof-modal';
  backdrop.className = 'modal-backdrop';
  backdrop.innerHTML = `
    <div class="modal-box">
      <div class="modal-header">
        <h3 class="mb-0">Gửi chứng từ chuyển khoản</h3>
        <button type="button" class="modal-close" id="close-proof-modal">×</button>
      </div>
      <form id="modal-proof-form">
        <div class="form-group">
          <label class="form-label">Nội dung / Mã giao dịch ngân hàng *</label>
          <input class="form-control" name="proofNote" required placeholder="VD: Đã chuyển khoản VCB mã FT26...">
        </div>
        <div class="form-group">
          <label class="form-label">Link ảnh chứng từ (tùy chọn)</label>
          <input class="form-control" name="proofUrl" placeholder="https://...">
        </div>
        <button type="submit" class="btn btn-primary btn-block">Gửi cho Kế toán đối soát</button>
      </form>
    </div>
  `;
  backdrop.addEventListener('click', (e) => { if (e.target === backdrop) backdrop.remove(); });
  backdrop.querySelector('#close-proof-modal').addEventListener('click', () => backdrop.remove());
  backdrop.querySelector('#modal-proof-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    try {
      const res = await api.post(`/api/payments/${paymentId}/submit-proof`, {
        proofNote: fd.get('proofNote')?.trim(),
        proofUrl: fd.get('proofUrl')?.trim() || null
      }, { auth: true });
      showToast(res.message || 'Đã gửi chứng từ!', 'success');
      backdrop.remove();
      loadOrdersAndPayments();
    } catch (err) {
      showToast(err.message, 'error');
    }
  });
  document.body.appendChild(backdrop);
}

async function loadNotifications() {
  const host = document.getElementById('notifications-list');
  const badge = document.getElementById('cnt-unread');
  try {
    const res = await api.get('/api/notifications/my', { auth: true });
    const items = res?.data?.items || [];
    const unread = res?.data?.unreadCount || 0;
    badge.textContent = String(unread);
    badge.classList.toggle('hidden', unread === 0);

    host.innerHTML = items.length
      ? items.map((n) => `
          <div class="panel-card flex-between gap-md" style="${n.read ? 'opacity:0.75;' : 'border-left:4px solid var(--color-primary);'}">
            <div>
              <div style="font-weight:600;">${escapeHtml(n.title)}</div>
              <p class="text-sm mb-sm">${escapeHtml(n.body)}</p>
              <span class="text-xs text-muted">${formatDateTime(n.createdAt)}</span>
            </div>
            ${n.read ? '<span class="badge badge-neutral">Đã đọc</span>' : `<button type="button" class="btn btn-outline btn-sm" data-read-id="${n.id}">Đánh dấu đã đọc</button>`}
          </div>
        `).join('')
      : `<div class="empty-state">Chưa có thông báo nào.</div>`;

    host.querySelectorAll('[data-read-id]').forEach((btn) => {
      btn.addEventListener('click', async () => {
        await api.patch(`/api/notifications/${btn.dataset.readId}/read`, null, { auth: true });
        loadNotifications();
      });
    });
  } catch (err) {
    host.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
  }
}

// Activate Code (SRS 2.14)
document.getElementById('activate-code-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const form = e.target;
  const alertBox = document.getElementById('activate-alert');
  alertBox.innerHTML = '';
  const code = new FormData(form).get('code')?.trim();
  const btn = form.querySelector('button[type="submit"]');
  btn.disabled = true;
  try {
    const res = await api.post('/api/enrollments/activate-code', { code }, { auth: true });
    alertBox.innerHTML = `<div class="alert alert-success">🎉 ${escapeHtml(res.message || 'Kích hoạt khóa học thành công!')}</div>`;
    form.reset();
    showToast('Kích hoạt khóa học thành công!', 'success');
    await loadEnrollments();
    switchTab('courses');
  } catch (err) {
    applyFormErrors(form, err);
    alertBox.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
  } finally {
    btn.disabled = false;
  }
});

// Update Profile
document.getElementById('profile-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const form = e.target;
  const alertBox = document.getElementById('profile-alert');
  alertBox.innerHTML = '';
  const fd = new FormData(form);
  try {
    const res = await api.put('/api/auth/me', {
      fullName: fd.get('fullName')?.trim(),
      phone: fd.get('phone')?.trim() || null,
      avatarUrl: fd.get('avatarUrl')?.trim() || null
    }, { auth: true });
    saveSession(getToken(), res.data);
    renderProfileHeader(res.data);
    alertBox.innerHTML = `<div class="alert alert-success">Cập nhật hồ sơ thành công!</div>`;
    showToast('Đã lưu thông tin hồ sơ', 'success');
  } catch (err) {
    applyFormErrors(form, err);
    alertBox.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
  }
});

// Change Password
document.getElementById('password-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const form = e.target;
  const alertBox = document.getElementById('password-alert');
  alertBox.innerHTML = '';
  const fd = new FormData(form);
  try {
    await api.post('/api/auth/change-password', {
      currentPassword: fd.get('currentPassword'),
      newPassword: fd.get('newPassword')
    }, { auth: true });
    form.reset();
    alertBox.innerHTML = `<div class="alert alert-success">Đổi mật khẩu thành công!</div>`;
    showToast('Đã đổi mật khẩu thành công', 'success');
  } catch (err) {
    applyFormErrors(form, err);
    alertBox.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
  }
});

document.getElementById('mark-all-read-btn').addEventListener('click', async () => {
  await api.patch('/api/notifications/read-all', null, { auth: true });
  showToast('Đã đọc tất cả thông báo', 'success');
  loadNotifications();
});

async function init() {
  const hash = window.location.hash.replace('#', '');
  if (['courses', 'activate', 'orders', 'notifications', 'profile'].includes(hash)) {
    switchTab(hash);
  }
  renderProfileHeader(getUser());
  const freshUser = await refreshProfile();
  if (freshUser) renderProfileHeader(freshUser);

  await Promise.all([loadEnrollments(), loadOrdersAndPayments(), loadNotifications()]);
}

init();
