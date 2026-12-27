import { api, applyFormErrors } from '../api.js';
import { ROLE_LABELS } from '../config.js';
import { requireAuth, getUser, refreshProfile, performLogout, saveSession, getToken } from '../auth-state.js';
import { openOrderPaymentDrawer, openClassCheckoutDrawer } from '../checkout-drawer.js';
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

let enrollmentsCache = [];
let ordersCache = [];
let paymentsCache = [];
let cancellationsCache = [];

function getHiddenEnrStorageKey() {
  const uid = getUser()?.id || 'guest';
  return `zenflow_hidden_cancelled_enr_${uid}`;
}

function loadHiddenEnrPref() {
  try {
    const raw = localStorage.getItem(getHiddenEnrStorageKey());
    if (!raw) return { hideAll: false, hiddenIds: [] };
    const parsed = JSON.parse(raw);
    return {
      hideAll: Boolean(parsed?.hideAll),
      hiddenIds: Array.isArray(parsed?.hiddenIds) ? parsed.hiddenIds.map(String) : []
    };
  } catch {
    return { hideAll: false, hiddenIds: [] };
  }
}

function saveHiddenEnrPref(pref) {
  try {
    localStorage.setItem(getHiddenEnrStorageKey(), JSON.stringify(pref));
  } catch {
    // ignore storage quota errors
  }
}

function getHiddenOrderStorageKey() {
  const uid = getUser()?.id || 'guest';
  return `zenflow_hide_cancelled_orders_${uid}`;
}

function loadHideCancelledOrdersPref() {
  try {
    return localStorage.getItem(getHiddenOrderStorageKey()) === '1';
  } catch {
    return false;
  }
}

function saveHideCancelledOrdersPref(hide) {
  try {
    localStorage.setItem(getHiddenOrderStorageKey(), hide ? '1' : '0');
  } catch {
    // ignore storage quota errors
  }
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

function renderEnrollments() {
  const grid = document.getElementById('my-enrollments-grid');
  const toggleBtn = document.getElementById('toggle-cancelled-enrollments-btn');
  const list = enrollmentsCache || [];
  const pref = loadHiddenEnrPref();

  const isActive = (e) => (e.status || '').toUpperCase() === 'ACTIVE';
  const cancelledList = list.filter((e) => !isActive(e));
  const isHiddenCancelled = (e) => !isActive(e) && (pref.hideAll || pref.hiddenIds.includes(String(e.id)));
  const hiddenCancelledCount = cancelledList.filter((e) => isHiddenCancelled(e)).length;
  const visibleCancelledCount = cancelledList.length - hiddenCancelledCount;
  const visibleList = list.filter((e) => !isHiddenCancelled(e));

  document.getElementById('cnt-enrollments').textContent = String(visibleList.length);

  if (toggleBtn) {
    if (!cancelledList.length) {
      toggleBtn.classList.add('hidden');
    } else {
      toggleBtn.classList.remove('hidden');
      toggleBtn.textContent = visibleCancelledCount > 0
        ? `Ẩn gói đã hủy (${visibleCancelledCount})`
        : `Hiện gói đã hủy (${cancelledList.length})`;
    }
  }

  if (!list.length) {
    grid.innerHTML = `
      <div class="empty-state" style="grid-column:1/-1;">
        <p class="mb-sm">Bạn chưa có gói / khóa học Online nào được kích hoạt.</p>
        <a href="courses.html" class="btn btn-primary btn-sm">Khám phá Khóa học Online</a>
      </div>
    `;
    return;
  }

  if (!visibleList.length) {
    grid.innerHTML = `
      <div class="empty-state" style="grid-column:1/-1;">
        <p class="mb-sm">Bạn chưa có gói / khóa học Online nào đang hoạt động.</p>
        <p class="text-xs text-muted mb-md">Đang ẩn ${hiddenCancelledCount} gói đã hủy khỏi danh sách.</p>
        <div class="flex gap-sm flex-wrap" style="justify-content:center;">
          <a href="courses.html" class="btn btn-primary btn-sm">Khám phá Khóa học Online</a>
          <button type="button" class="btn btn-outline btn-sm" id="empty-show-cancelled-enr-btn">Hiện gói đã hủy (${hiddenCancelledCount})</button>
        </div>
      </div>
    `;
    document.getElementById('empty-show-cancelled-enr-btn')?.addEventListener('click', () => {
      saveHiddenEnrPref({ hideAll: false, hiddenIds: [] });
      renderEnrollments();
      showToast('Đã hiển thị lại các gói đã hủy', 'info');
    });
    return;
  }

  grid.innerHTML = visibleList.map((e) => {
    const pct = e.progressPercent || 0;
    const active = isActive(e);
    return `
      <article class="card card-hover">
        <div class="card-media">
          <img src="${escapeHtml(safeImageUrl(e.thumbnailUrl, 'course', e.courseId))}" alt="${escapeHtml(e.courseTitle)}">
          <div class="card-badges-top">
            ${statusBadge(e.status)}
            ${e.pendingCancellation ? `<span class="badge badge-warning">⏳ Chờ duyệt hủy</span>` : `<span class="badge badge-dark">${escapeHtml(formatLabel(e.grantSource, 'Mua khóa học'))}</span>`}
          </div>
        </div>
        <div class="card-body">
          <h3 class="card-title">${escapeHtml(e.courseTitle)}</h3>
          <p class="text-xs text-muted mb-sm">
            Cấp quyền: ${formatDate(e.grantedAt)} • Hạn dùng: ${e.expiresAt ? formatDate(e.expiresAt) : 'Trọn đời'}
            ${e.totalSessions != null ? ` • Còn lại: <strong>${e.remainingSessions ?? 0}/${e.totalSessions} buổi</strong>` : ''}
          </p>
          ${e.revokedReason ? `<div class="alert alert-danger text-xs">${escapeHtml(e.revokedReason)}</div>` : ''}
          <div class="progress-wrap">
            <div class="progress-label">
              <span>Tiến độ hoàn thành</span>
              <strong>${pct}%</strong>
            </div>
            <div class="progress-track">
              <div class="progress-fill ${pct >= 100 ? 'success' : ''}" style="width:${pct}%;"></div>
            </div>
          </div>
          <div class="card-footer-single flex" style="flex-direction:column;gap:8px;">
            ${active
              ? `<a href="course-learn.html?courseId=${e.courseId}" class="btn btn-primary btn-sm btn-block">▶ Vào phòng học Video</a>
                 <div class="flex gap-sm">
                   <a href="courses.html?id=${e.courseId}" class="btn btn-outline btn-sm" style="flex:1;">★ Đánh giá</a>
                   ${e.pendingCancellation
                     ? `<button type="button" class="btn btn-outline btn-sm" style="flex:1;" disabled>Đang chờ duyệt hủy</button>`
                     : `<button type="button" class="btn btn-outline btn-sm" style="flex:1;color:var(--color-danger);border-color:#e8b4ae;" data-cancel-enr="${e.id}">Yêu cầu hủy gói</button>`}
                 </div>`
              : `<div class="flex gap-sm">
                   <button type="button" class="btn btn-outline btn-sm" style="flex:1.35;" disabled>Gói đã hủy • Ngừng sử dụng</button>
                   <button type="button" class="btn btn-outline btn-sm" style="flex:1;" data-hide-enr="${e.id}">Ẩn gói đã hủy</button>
                 </div>`}
          </div>
        </div>
      </article>
    `;
  }).join('');

  grid.querySelectorAll('[data-cancel-enr]').forEach((btn) => {
    btn.addEventListener('click', () => openCancelRequestModal(btn.dataset.cancelEnr));
  });

  grid.querySelectorAll('[data-hide-enr]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const cur = loadHiddenEnrPref();
      const idStr = String(btn.dataset.hideEnr);
      if (!cur.hiddenIds.includes(idStr)) {
        cur.hiddenIds.push(idStr);
      }
      saveHiddenEnrPref(cur);
      renderEnrollments();
      showToast('Đã ẩn gói đã hủy khỏi danh sách', 'info');
    });
  });
}

document.getElementById('toggle-cancelled-enrollments-btn')?.addEventListener('click', () => {
  const pref = loadHiddenEnrPref();
  const isActive = (e) => (e.status || '').toUpperCase() === 'ACTIVE';
  const cancelledList = (enrollmentsCache || []).filter((e) => !isActive(e));
  const hiddenCount = cancelledList.filter((e) => pref.hideAll || pref.hiddenIds.includes(String(e.id))).length;
  const visibleCancelledCount = cancelledList.length - hiddenCount;

  if (visibleCancelledCount > 0) {
    saveHiddenEnrPref({ hideAll: true, hiddenIds: pref.hiddenIds });
    renderEnrollments();
    showToast('Đã ẩn các gói đã hủy', 'info');
  } else {
    saveHiddenEnrPref({ hideAll: false, hiddenIds: [] });
    renderEnrollments();
    showToast('Đã hiển thị lại các gói đã hủy', 'info');
  }
});

async function loadEnrollments() {
  const grid = document.getElementById('my-enrollments-grid');
  try {
    const res = await api.get('/api/enrollments/my', { auth: true });
    enrollmentsCache = res?.data || [];
    renderEnrollments();
  } catch (err) {
    grid.innerHTML = `<div class="alert alert-danger" style="grid-column:1/-1;">${escapeHtml(err.message)}</div>`;
  }
}

async function openCancelRequestModal(enrollmentId) {
  document.getElementById('cancel-req-modal')?.remove();
  try {
    const res = await api.get(`/api/enrollments/${enrollmentId}/cancel-preview`, { auth: true });
    const c = res.data;

    const backdrop = document.createElement('div');
    backdrop.id = 'cancel-req-modal';
    backdrop.className = 'modal-backdrop';
    backdrop.innerHTML = `
      <div class="modal-box">
        <div class="modal-header">
          <div>
            <span class="section-eyebrow" style="margin-bottom:4px;">Yêu cầu hủy gói tập / khóa học</span>
            <h3 class="mb-0">${escapeHtml(c.courseTitle)}</h3>
          </div>
          <button type="button" class="modal-close" id="close-cancel-req">×</button>
        </div>

        <div class="panel-card mb-md" style="background:var(--color-primary-tint);">
          <div class="flex-between text-sm mb-sm">
            <span class="text-muted">Số buổi / bài đã sử dụng:</span>
            <strong>${c.usedSessions} / ${c.totalSessions} buổi</strong>
          </div>
          <div class="flex-between text-sm mb-sm">
            <span class="text-muted">Số tiền thực tế đã thanh toán:</span>
            <strong>${formatVnd(c.paidAmount)}</strong>
          </div>
          <div class="flex-between text-sm mb-sm">
            <span class="text-muted">Đơn giá trung bình / buổi:</span>
            <span>${formatVnd(c.unitPrice)}</span>
          </div>
          <div class="flex-between text-sm mb-sm">
            <span class="text-muted">Chi phí đã khấu trừ:</span>
            <span style="color:var(--color-danger);font-weight:600;">-${formatVnd(c.deductedAmount)}</span>
          </div>
          <div class="flex-between" style="border-top:1px solid var(--color-border);padding-top:10px;margin-top:8px;font-size:1.05rem;">
            <strong>Số tiền hoàn dự kiến:</strong>
            <strong style="color:var(--color-success);">${formatVnd(c.refundAmount)}</strong>
          </div>
          <p class="text-xs text-muted mt-sm mb-0">${escapeHtml(c.policyExplanation)}</p>
        </div>

        <div class="alert alert-warning text-xs">
          ⚠️ <strong>Lưu ý:</strong> Gói sẽ <strong>không bị hủy tự động</strong> ngay khi gửi yêu cầu. Gói chỉ chuyển sang trạng thái <em>Đã hủy</em> sau khi nhân viên có thẩm quyền phê duyệt.
        </div>

        <form id="submit-cancel-req-form">
          <div class="form-group">
            <label class="form-label">Lý do yêu cầu hủy gói *</label>
            <textarea class="form-textarea" name="reason" required placeholder="Nhập lý do bạn muốn hủy gói..."></textarea>
          </div>
          <div id="cancel-req-alert"></div>
          <div class="flex gap-sm">
            <button type="button" class="btn btn-outline" id="cancel-req-dismiss" style="flex:1;">Đóng</button>
            <button type="submit" class="btn btn-danger" style="flex:1.4;">Gửi yêu cầu hủy gói</button>
          </div>
        </form>
      </div>
    `;

    backdrop.addEventListener('click', (e) => { if (e.target === backdrop) backdrop.remove(); });
    backdrop.querySelector('#close-cancel-req').addEventListener('click', () => backdrop.remove());
    backdrop.querySelector('#cancel-req-dismiss').addEventListener('click', () => backdrop.remove());

    backdrop.querySelector('#submit-cancel-req-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      const reason = new FormData(e.target).get('reason')?.trim();
      const btn = e.target.querySelector('button[type="submit"]');
      btn.disabled = true;
      try {
        const submitRes = await api.post(`/api/enrollments/${enrollmentId}/cancel-request`, { reason }, { auth: true });
        showToast(submitRes.message || 'Đã gửi yêu cầu hủy gói chờ phê duyệt!', 'success');
        backdrop.remove();
        await Promise.all([loadEnrollments(), loadOrdersAndPayments()]);
      } catch (err) {
        backdrop.querySelector('#cancel-req-alert').innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
        btn.disabled = false;
      }
    });

    document.body.appendChild(backdrop);
  } catch (err) {
    showToast(err.message, 'error');
  }
}

function renderOrdersAndPayments() {
  const ordersBody = document.getElementById('my-orders-tbody');
  const paymentsBody = document.getElementById('my-payments-tbody');
  const cancelsBody = document.getElementById('my-cancellations-tbody');
  const toggleOrdersBtn = document.getElementById('toggle-cancelled-orders-btn');

  const hideCancelledOrders = loadHideCancelledOrdersPref();
  const cancelledOrdersCount = ordersCache.filter((o) => (o.status || '').toUpperCase() === 'CANCELLED').length;

  if (toggleOrdersBtn) {
    if (!cancelledOrdersCount) {
      toggleOrdersBtn.classList.add('hidden');
    } else {
      toggleOrdersBtn.classList.remove('hidden');
      toggleOrdersBtn.textContent = hideCancelledOrders
        ? `Hiện đơn đã hủy (${cancelledOrdersCount})`
        : `Ẩn đơn đã hủy (${cancelledOrdersCount})`;
    }
  }

  const orders = hideCancelledOrders
    ? ordersCache.filter((o) => (o.status || '').toUpperCase() !== 'CANCELLED')
    : ordersCache;
  const payments = hideCancelledOrders
    ? paymentsCache.filter((p) => (p.status || '').toUpperCase() !== 'CANCELLED')
    : paymentsCache;
  const cancellations = cancellationsCache;

  document.getElementById('cnt-orders').textContent = String(orders.length);

  // Sync header pending bag badge live
  const pendingCnt = ordersCache.filter((o) =>
    ['PENDING', 'PENDING_PAYMENT', 'AWAITING_VERIFICATION'].includes((o.status || '').toUpperCase())
  ).length;
  const hdrBadge = document.getElementById('header-pending-orders');
  if (hdrBadge) {
    hdrBadge.textContent = String(pendingCnt);
    hdrBadge.classList.toggle('hidden', pendingCnt === 0);
  }

  ordersBody.innerHTML = orders.length
    ? orders.map((o) => {
        const st = (o.status || '').toUpperCase();
        const canPay = ['PENDING', 'PENDING_PAYMENT', 'FAILED'].includes(st);
        const canCancel = ['PENDING', 'PENDING_PAYMENT', 'FAILED', 'AWAITING_VERIFICATION'].includes(st);
        return `
          <tr>
            <td><code>${escapeHtml(o.orderCode)}</code><br><span class="text-xs text-muted">${formatDateTime(o.createdAt)}</span></td>
            <td><strong>${escapeHtml(o.courseTitle)}</strong>${o.promotionCode ? `<br><span class="badge badge-primary">Mã ${escapeHtml(o.promotionCode)}</span>` : ''}</td>
            <td><strong>${formatVnd(o.finalAmount)}</strong></td>
            <td>${escapeHtml(formatLabel(o.paymentMethod, 'Chưa chọn'))}</td>
            <td>${statusBadge(o.status)}</td>
            <td>
              <div class="flex gap-sm flex-wrap">
                ${canPay ? `<button type="button" class="btn btn-primary btn-sm" data-pay-order="${escapeHtml(o.orderCode)}">Thanh toán ngay</button>` : ''}
                ${canCancel ? `<button type="button" class="btn btn-outline btn-sm" data-cancel-order="${escapeHtml(o.orderCode)}">Hủy đơn</button>` : ''}
                ${!canPay && !canCancel ? '—' : ''}
              </div>
            </td>
          </tr>
        `;
      }).join('')
    : `<tr><td colspan="6" class="text-center text-muted" style="padding:28px;">${
        hideCancelledOrders && cancelledOrdersCount > 0
          ? `Không có đơn hàng đang hoạt động (đang ẩn ${cancelledOrdersCount} đơn đã hủy).`
          : 'Bạn chưa có đơn hàng nào.'
      }</td></tr>`;

  ordersBody.querySelectorAll('[data-pay-order]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const order = ordersCache.find((x) => x.orderCode === btn.dataset.payOrder);
      if (order) {
        openOrderPaymentDrawer(order, {
          onSuccess: async () => {
            await Promise.all([loadEnrollments(), loadOrdersAndPayments()]);
          }
        });
      }
    });
  });

  ordersBody.querySelectorAll('[data-cancel-order]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      if (!confirm(`Xác nhận hủy đơn hàng ${btn.dataset.cancelOrder}? Các giao dịch đang chờ thanh toán của đơn này cũng sẽ chuyển sang Đã hủy.`)) return;
      try {
        await api.patch(`/api/orders/${encodeURIComponent(btn.dataset.cancelOrder)}/cancel`, null, { auth: true });
        showToast('Đã hủy đơn hàng và đồng bộ lịch sử giao dịch!', 'success');
        await loadOrdersAndPayments();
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

  if (cancelsBody) {
    cancelsBody.innerHTML = cancellations.length
      ? cancellations.map((cr) => `
          <tr>
            <td><strong>${escapeHtml(cr.courseTitle)}</strong><br><span class="text-xs text-muted">${formatDateTime(cr.createdAt)}</span></td>
            <td>${cr.usedSessions}/${cr.totalSessions} buổi</td>
            <td>${formatVnd(cr.paidAmount)}</td>
            <td style="color:var(--color-danger);">-${formatVnd(cr.deductedAmount)}</td>
            <td><strong style="color:var(--color-success);">${formatVnd(cr.refundAmount)}</strong></td>
            <td>
              <div class="flex gap-sm flex-wrap">
                ${statusBadge(cr.requestStatus)}
                ${statusBadge(cr.refundStatus)}
              </div>
              ${cr.reviewNote ? `<div class="text-xs text-muted mt-sm">${escapeHtml(cr.reviewNote)}</div>` : ''}
            </td>
          </tr>
        `).join('')
      : `<tr><td colspan="6" class="text-center text-muted" style="padding:24px;">Chưa có yêu cầu hủy gói nào.</td></tr>`;
  }
}

document.getElementById('toggle-cancelled-orders-btn')?.addEventListener('click', () => {
  const next = !loadHideCancelledOrdersPref();
  saveHideCancelledOrdersPref(next);
  renderOrdersAndPayments();
  showToast(next ? 'Đã ẩn các đơn hàng đã hủy' : 'Đã hiển thị lại các đơn hàng đã hủy', 'info');
});

async function loadOrdersAndPayments() {
  const ordersBody = document.getElementById('my-orders-tbody');

  try {
    const [ordRes, payRes, cancelRes] = await Promise.all([
      api.get('/api/orders/my', { auth: true }),
      api.get('/api/payments/my', { auth: true }),
      api.get('/api/cancellation-requests/my', { auth: true }).catch(() => ({ data: [] }))
    ]);
    ordersCache = ordRes?.data || [];
    paymentsCache = payRes?.data || [];
    cancellationsCache = cancelRes?.data || [];
    renderOrdersAndPayments();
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

async function loadMyRegisteredSchedules() {
  const tbody = document.getElementById('my-schedules-tbody');
  if (!tbody) return;
  try {
    const res = await api.get('/api/schedules/my', { auth: true });
    const list = res?.data || [];
    tbody.innerHTML = list.length
      ? list.map((s) => {
          const needPay = Number(s.finalAmount || 0) > 0 && s.paymentStatus !== 'PAID';
          return `
            <tr>
              <td><strong>${formatDate(s.scheduleDate)}</strong><br><span class="text-xs text-muted">${s.startTime?.slice(0, 5)} – ${s.endTime?.slice(0, 5)}</span></td>
              <td>
                <strong>${escapeHtml(s.className)}</strong><br>
                <span class="text-xs text-muted">${escapeHtml(formatLabel(s.category))} • ${escapeHtml(formatLabel(s.level))}</span>
                ${s.orderCode ? `<br><code class="text-xs">${escapeHtml(s.orderCode)}</code>` : ''}
              </td>
              <td>
                <strong>${Number(s.finalAmount || 0) > 0 ? formatVnd(s.finalAmount) : 'Liên hệ'}</strong><br>
                ${statusBadge(s.paymentStatus || 'UNPAID')}
              </td>
              <td><strong>${s.enrolledCount}/${s.capacity}</strong> học viên</td>
              <td>
                <div class="flex gap-sm flex-wrap">
                  ${needPay ? `<button type="button" class="btn btn-primary btn-sm" data-pay-my-sched="${s.id}">Thanh toán Online</button>` : ''}
                  <button type="button" class="btn btn-outline btn-sm" style="color:var(--color-danger);" data-cancel-sched="${s.id}">Hủy tham gia</button>
                </div>
              </td>
            </tr>
          `;
        }).join('')
      : `<tr><td colspan="5" class="text-center text-muted" style="padding:24px;">Bạn chưa đăng ký lịch lớp trực tiếp nào.</td></tr>`;

    tbody.querySelectorAll('[data-pay-my-sched]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const reg = list.find((x) => String(x.id) === btn.dataset.payMySched);
        if (reg) {
          openClassCheckoutDrawer(null, null, reg, {
            onSuccess: () => loadMyRegisteredSchedules()
          });
        }
      });
    });

    tbody.querySelectorAll('[data-cancel-sched]').forEach((btn) => {
      btn.addEventListener('click', async () => {
        if (!confirm('Xác nhận hủy tham gia buổi tập này?')) return;
        try {
          await api.delete(`/api/schedules/${btn.dataset.cancelSched}/register`, { auth: true });
          showToast('Đã hủy tham gia lớp và hoàn lại chỗ trống', 'info');
          loadMyRegisteredSchedules();
        } catch (err) { showToast(err.message, 'error'); }
      });
    });
  } catch (err) {
    tbody.innerHTML = `<tr><td colspan="5"><div class="alert alert-danger">${escapeHtml(err.message)}</div></td></tr>`;
  }
}

async function init() {
  const hash = window.location.hash.replace('#', '');
  if (['courses', 'activate', 'orders', 'notifications', 'profile'].includes(hash)) {
    switchTab(hash);
  }
  renderProfileHeader(getUser());
  const freshUser = await refreshProfile();
  if (freshUser) renderProfileHeader(freshUser);

  await Promise.all([loadEnrollments(), loadMyRegisteredSchedules(), loadOrdersAndPayments(), loadNotifications()]);
}

init();
