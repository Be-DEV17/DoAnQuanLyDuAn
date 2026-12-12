import { api } from '../api.js';
import { FALLBACK_IMAGES } from '../config.js';
import { isLoggedIn } from '../auth-state.js';
import { isFavorite, toggleFavorite } from '../favorites.js';
import {
  mountLayout,
  escapeHtml,
  formatVnd,
  formatDuration,
  formatLabel,
  safeImageUrl,
  getHeartSvg,
  openConsultationModal,
  showToast
} from '../ui.js';

mountLayout('courses');

let coursesList = [];

function renderCourses(list) {
  const grid = document.getElementById('courses-grid');
  if (!list.length) {
    grid.innerHTML = `<div class="empty-state" style="grid-column:1/-1;">Không tìm thấy khóa học Online nào phù hợp.</div>`;
    return;
  }

  grid.innerHTML = list.map((c, idx) => {
    const img = safeImageUrl(c.thumbnailUrl, 'course', c.id || idx);
    const fav = isFavorite('COURSE', c.id);
    const hasSale = c.salePrice && c.price && Number(c.salePrice) < Number(c.price);
    return `
      <article class="card card-hover">
        <div class="card-media">
          <img src="${escapeHtml(img)}" alt="${escapeHtml(c.title)}">
          <div class="card-badges-top">
            <span class="badge badge-light">${escapeHtml(formatLabel(c.category))}</span>
            <span class="badge badge-dark">${escapeHtml(c.accessDisplay)}</span>
          </div>
          <button type="button" class="fav-heart-btn ${fav ? 'active' : ''}" data-fav-id="${c.id}" title="Lưu khóa học yêu thích">
            ${getHeartSvg(fav)}
          </button>
        </div>
        <div class="card-body">
          <div class="card-meta-row">
            <span>🎓 ${escapeHtml(c.instructorName || 'HLV ZenflowYOGA')}</span>
            <span class="text-xs">Mã: ${escapeHtml(c.code)}</span>
          </div>
          <h3 class="card-title">${escapeHtml(c.title)}</h3>
          <p class="card-desc">${escapeHtml(c.summary || '')}</p>
          <div class="price-block">
            <span class="price-current">${c.contactForPrice ? 'Liên hệ' : formatVnd(c.effectivePrice)}</span>
            ${hasSale ? `<span class="price-original">${formatVnd(c.price)}</span>` : ''}
          </div>
          <div class="card-footer-actions">
            <button type="button" class="btn btn-outline btn-sm" data-detail-id="${c.id}">Xem chi tiết</button>
            ${c.purchasable
              ? `<button type="button" class="btn btn-primary btn-sm" data-buy-id="${c.id}">Đặt mua ngay</button>`
              : `<button type="button" class="btn btn-primary btn-sm" data-consult-title="${escapeHtml(c.title)}">Liên hệ tư vấn</button>`}
          </div>
        </div>
      </article>
    `;
  }).join('');

  grid.querySelectorAll('[data-detail-id]').forEach((btn) => {
    btn.addEventListener('click', () => openCourseDetailModal(btn.dataset.detailId));
  });

  grid.querySelectorAll('[data-buy-id]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const course = coursesList.find((x) => String(x.id) === btn.dataset.buyId);
      if (course) openCheckoutDrawer(course);
    });
  });

  grid.querySelectorAll('[data-consult-title]').forEach((btn) => {
    btn.addEventListener('click', () => openConsultationModal(`Khóa Online: ${btn.dataset.consultTitle}`));
  });

  grid.querySelectorAll('[data-fav-id]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const course = coursesList.find((x) => String(x.id) === btn.dataset.favId);
      if (!course) return;
      const { added } = toggleFavorite({
        type: 'COURSE',
        id: course.id,
        title: course.title,
        subtitle: course.accessDisplay,
        priceDisplay: course.contactForPrice ? 'Liên hệ' : formatVnd(course.effectivePrice),
        image: safeImageUrl(course.thumbnailUrl, 'course', course.id),
        href: `courses.html?id=${course.id}`
      });
      btn.classList.toggle('active', added);
      btn.innerHTML = getHeartSvg(added);
      showToast(added ? 'Đã lưu khóa học yêu thích' : 'Đã bỏ lưu khóa học');
    });
  });
}

async function openCourseDetailModal(idOrSlug) {
  document.getElementById('course-detail-modal')?.remove();
  try {
    const res = await api.get(`/api/courses/${encodeURIComponent(idOrSlug)}`, { noAuth: true });
    const detail = res?.data;
    if (!detail?.course) return;
    const c = detail.course;
    const outline = detail.outline || [];
    const totalLessons = outline.reduce((sum, m) => sum + (m.lessons?.length || 0), 0);

    const backdrop = document.createElement('div');
    backdrop.id = 'course-detail-modal';
    backdrop.className = 'modal-backdrop';
    backdrop.innerHTML = `
      <div class="modal-box modal-lg">
        <div class="modal-header">
          <div>
            <div class="flex gap-sm mb-sm">
              <span class="badge badge-primary">${escapeHtml(formatLabel(c.category))}</span>
              <span class="badge badge-neutral">${escapeHtml(c.accessDisplay)}</span>
              <span class="badge badge-info">${outline.length} chương • ${totalLessons} bài học</span>
            </div>
            <h2 class="mb-0">${escapeHtml(c.title)}</h2>
          </div>
          <button type="button" class="modal-close" id="close-course-detail">×</button>
        </div>

        <img src="${escapeHtml(safeImageUrl(c.thumbnailUrl, 'course', c.id))}" alt="${escapeHtml(c.title)}"
             style="width:100%;height:230px;object-fit:cover;border-radius:14px;margin-bottom:18px;">

        <div class="flex-between flex-wrap gap-md mb-md" style="background:var(--color-primary-tint);padding:16px 20px;border-radius:14px;">
          <div>
            <div class="text-xs text-muted">Học phí trọn khóa</div>
            <div class="price-block" style="margin:2px 0 0;">
              <span class="price-current">${c.contactForPrice ? 'Liên hệ' : formatVnd(c.effectivePrice)}</span>
              ${c.salePrice && c.price && Number(c.salePrice) < Number(c.price) ? `<span class="price-original">${formatVnd(c.price)}</span>` : ''}
            </div>
          </div>
          ${c.purchasable
            ? `<button type="button" class="btn btn-primary" id="detail-buy-btn">Đặt mua & Thanh toán</button>`
            : `<button type="button" class="btn btn-primary" id="detail-consult-btn">Đăng ký tư vấn</button>`}
        </div>

        <p style="white-space:pre-line;">${escapeHtml(detail.description || c.summary || '')}</p>

        ${c.introVideoUrl ? `
          <div class="alert alert-info">
            🎬 <strong>Video giới thiệu khóa học:</strong>
            <a href="${escapeHtml(c.introVideoUrl)}" target="_blank" rel="noopener" style="text-decoration:underline;margin-left:6px;">Mở video giới thiệu ↗</a>
          </div>
        ` : ''}

        <h3 class="mt-md mb-sm">Mục lục chương trình học</h3>
        <div class="curriculum-box">
          ${outline.length ? outline.map((m, idx) => `
            <div class="module-header">Chương ${idx + 1}: ${escapeHtml(m.title)}</div>
            ${(m.lessons || []).map((ls) => `
              <div class="lesson-item" style="cursor:default;">
                <span>${ls.previewFree ? '🔓' : '🔒'} ${escapeHtml(ls.title)}</span>
                <span class="text-xs text-muted">${formatDuration(ls.durationSeconds)} ${ls.previewFree ? '• Học thử' : ''}</span>
              </div>
            `).join('')}
          `).join('') : '<div class="empty-state">Mục lục bài học đang được cập nhật.</div>'}
        </div>
      </div>
    `;

    backdrop.addEventListener('click', (e) => { if (e.target === backdrop) backdrop.remove(); });
    backdrop.querySelector('#close-course-detail').addEventListener('click', () => backdrop.remove());
    backdrop.querySelector('#detail-buy-btn')?.addEventListener('click', () => {
      backdrop.remove();
      openCheckoutDrawer(c);
    });
    backdrop.querySelector('#detail-consult-btn')?.addEventListener('click', () => {
      backdrop.remove();
      openConsultationModal(`Khóa Online: ${c.title}`);
    });
    document.body.appendChild(backdrop);
  } catch (err) {
    showToast(err.message, 'error');
  }
}

/**
 * Order & Payment Checkout Drawer (SRS 2.11 & 2.12)
 */
function openCheckoutDrawer(course) {
  if (!isLoggedIn()) {
    showToast('Vui lòng đăng nhập tài khoản học viên để đặt mua khóa học', 'warning');
    const next = encodeURIComponent(`courses.html?buy=${course.id}`);
    setTimeout(() => { window.location.href = `auth.html?next=${next}`; }, 700);
    return;
  }

  document.getElementById('checkout-drawer')?.remove();
  let appliedPromo = null;
  let currentOrder = null;
  let currentPaymentData = null;

  const basePrice = Number(course.effectivePrice || course.price || 0);
  const backdrop = document.createElement('div');
  backdrop.id = 'checkout-drawer';
  backdrop.className = 'drawer-backdrop';

  backdrop.innerHTML = `
    <div class="drawer-panel">
      <div class="modal-header">
        <div>
          <span class="section-eyebrow" style="margin-bottom:2px;">Đặt mua khóa học Online</span>
          <h3 class="mb-0">Thanh toán đơn hàng</h3>
        </div>
        <button type="button" class="modal-close" id="close-checkout">×</button>
      </div>

      <!-- Step 1: Review + Promo + Payment Method -->
      <div id="checkout-step-1">
        <div class="card mb-md" style="padding:14px;background:var(--color-primary-tint);">
          <div class="text-xs text-muted">KHÓA HỌC ONLINE • ${escapeHtml(course.accessDisplay)}</div>
          <h4 class="mb-sm" style="margin-top:4px;">${escapeHtml(course.title)}</h4>
          <div class="flex-between">
            <span class="text-sm text-muted">Học phí áp dụng</span>
            <strong style="color:var(--color-primary-dark);">${formatVnd(basePrice)}</strong>
          </div>
        </div>

        <div class="form-group">
          <label class="form-label">Mã khuyến mãi (nếu có)</label>
          <div class="flex gap-sm">
            <input class="form-control" id="promo-code-input" placeholder="Nhập mã giảm giá...">
            <button type="button" class="btn btn-outline btn-sm" id="apply-promo-btn">Áp dụng</button>
          </div>
          <div id="promo-feedback" class="text-xs mt-sm"></div>
        </div>

        <div class="form-group">
          <label class="form-label">Chọn phương thức thanh toán (SRS 2.12)</label>
          <label class="radio-card">
            <input type="radio" name="payMethod" value="ONLINE_GATEWAY" checked>
            <div>
              <strong>Cổng thanh toán trực tuyến (HMAC Gateway)</strong>
              <div class="text-xs text-muted">Xác nhận tự động & cấp quyền học ngay sau giao dịch</div>
            </div>
          </label>
          <label class="radio-card">
            <input type="radio" name="payMethod" value="BANK_TRANSFER">
            <div>
              <strong>Chuyển khoản ngân hàng (Có đối soát)</strong>
              <div class="text-xs text-muted">Nhận thông tin chuyển khoản, nộp chứng từ để Kế toán duyệt</div>
            </div>
          </label>
          <label class="radio-card">
            <input type="radio" name="payMethod" value="CASH">
            <div>
              <strong>Thanh toán tiền mặt tại quầy</strong>
              <div class="text-xs text-muted">Tạo đơn chờ Kế toán xác nhận khi bạn đóng trực tiếp</div>
            </div>
          </label>
        </div>

        <div style="border-top:1px solid var(--color-border);padding-top:14px;margin-top:14px;">
          <div class="flex-between text-sm mb-sm">
            <span class="text-muted">Tạm tính:</span>
            <span>${formatVnd(basePrice)}</span>
          </div>
          <div class="flex-between text-sm mb-sm">
            <span class="text-muted">Giảm giá:</span>
            <span id="checkout-discount">-0đ</span>
          </div>
          <div class="flex-between mb-md" style="font-size:1.1rem;font-weight:700;">
            <span>Tổng thanh toán:</span>
            <span id="checkout-total" style="color:var(--color-primary-dark);">${formatVnd(basePrice)}</span>
          </div>
        </div>

        <div id="checkout-error"></div>
        <button type="button" class="btn btn-primary btn-block btn-lg" id="confirm-order-btn">
          Xác nhận tạo đơn & Thanh toán
        </button>
      </div>

      <!-- Step 2: Payment Instructions / Gateway / Proof Submission -->
      <div id="checkout-step-2" class="hidden"></div>
    </div>
  `;

  backdrop.addEventListener('click', (e) => { if (e.target === backdrop) backdrop.remove(); });
  backdrop.querySelector('#close-checkout').addEventListener('click', () => backdrop.remove());

  // Preview promo code
  backdrop.querySelector('#apply-promo-btn').addEventListener('click', async () => {
    const code = backdrop.querySelector('#promo-code-input').value.trim();
    const fb = backdrop.querySelector('#promo-feedback');
    if (!code) {
      appliedPromo = null;
      fb.innerHTML = '';
      backdrop.querySelector('#checkout-discount').textContent = '-0đ';
      backdrop.querySelector('#checkout-total').textContent = formatVnd(basePrice);
      return;
    }
    try {
      const res = await api.get(
        `/api/promotions/preview?code=${encodeURIComponent(code)}&amount=${basePrice}&courseId=${course.id}`,
        { noAuth: true }
      );
      const d = res?.data;
      appliedPromo = code;
      const discount = Number(d?.discountAmount || 0);
      const finalAmt = Math.max(0, basePrice - discount);
      backdrop.querySelector('#checkout-discount').textContent = `-${formatVnd(discount)}`;
      backdrop.querySelector('#checkout-total').textContent = formatVnd(finalAmt);
      fb.innerHTML = `<span style="color:var(--color-success);">✓ Đã áp dụng mã <strong>${escapeHtml(code)}</strong> (-${formatVnd(discount)})</span>`;
    } catch (err) {
      appliedPromo = null;
      backdrop.querySelector('#checkout-discount').textContent = '-0đ';
      backdrop.querySelector('#checkout-total').textContent = formatVnd(basePrice);
      fb.innerHTML = `<span style="color:var(--color-danger);">${escapeHtml(err.message)}</span>`;
    }
  });

  // Create order & initiate payment
  backdrop.querySelector('#confirm-order-btn').addEventListener('click', async () => {
    const errBox = backdrop.querySelector('#checkout-error');
    errBox.innerHTML = '';
    const btn = backdrop.querySelector('#confirm-order-btn');
    const method = backdrop.querySelector('input[name="payMethod"]:checked')?.value || 'ONLINE_GATEWAY';
    btn.disabled = true;
    btn.textContent = 'Đang xử lý đơn hàng...';

    try {
      const orderRes = await api.post('/api/orders', {
        courseId: course.id,
        promotionCode: appliedPromo,
        expectedPrice: basePrice,
        createNewIfPendingExists: false
      }, { auth: true });
      currentOrder = orderRes.data;

      const payRes = await api.post(`/api/payments/orders/${encodeURIComponent(currentOrder.orderCode)}/pay`, {
        method
      }, { auth: true });
      currentPaymentData = payRes.data;

      renderCheckoutStep2(backdrop, currentOrder, currentPaymentData, method);
    } catch (err) {
      errBox.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
      btn.disabled = false;
      btn.textContent = 'Xác nhận tạo đơn & Thanh toán';
    }
  });

  document.body.appendChild(backdrop);
}

function renderCheckoutStep2(backdrop, order, payData, method) {
  backdrop.querySelector('#checkout-step-1').classList.add('hidden');
  const step2 = backdrop.querySelector('#checkout-step-2');
  step2.classList.remove('hidden');

  const payment = payData.payment;

  if (method === 'ONLINE_GATEWAY') {
    const cb = payData.callbackSamplePayload;
    step2.innerHTML = `
      <div class="alert alert-success">
        Đã tạo đơn <strong>${escapeHtml(order.orderCode)}</strong> (${formatVnd(order.finalAmount)}).
      </div>
      <div class="panel-card mb-md">
        <h4>Cổng thanh toán trực tuyến (HMAC)</h4>
        <p class="text-sm text-muted">Mã giao dịch: <code>${escapeHtml(payment.transactionRef)}</code></p>
        <p class="text-sm">Nhấn nút bên dưới để hoàn tất xác thực thanh toán có chữ ký HMAC và mở quyền học ngay lập tức.</p>
        <button type="button" class="btn btn-primary btn-block" id="complete-gateway-btn">
          Xác nhận thanh toán thành công ngay
        </button>
      </div>
      <div id="gateway-result-box"></div>
      <a href="student.html#orders" class="btn btn-outline btn-block mt-sm">Xem trong Đơn hàng của tôi</a>
    `;

    step2.querySelector('#complete-gateway-btn').addEventListener('click', async () => {
      const btn = step2.querySelector('#complete-gateway-btn');
      btn.disabled = true;
      try {
        const res = await api.post('/api/payments/gateway/callback', cb, { noAuth: true });
        step2.querySelector('#gateway-result-box').innerHTML = `
          <div class="alert alert-success">
            🎉 ${escapeHtml(res.message || 'Thanh toán thành công! Quyền học đã được kích hoạt.')}
            <div class="mt-sm"><a href="student.html" class="btn btn-primary btn-sm">Vào học ngay →</a></div>
          </div>
        `;
        showToast('Thanh toán thành công! Khóa học đã mở trong Không gian Học viên.', 'success');
      } catch (err) {
        step2.querySelector('#gateway-result-box').innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
        btn.disabled = false;
      }
    });
  } else if (method === 'BANK_TRANSFER') {
    const info = payData.transferInstructions || {};
    step2.innerHTML = `
      <div class="alert alert-warning">
        Đơn <strong>${escapeHtml(order.orderCode)}</strong> đang chờ chuyển khoản & Kế toán đối soát.
      </div>
      <div class="panel-card mb-md" style="background:var(--color-primary-tint);">
        <h4>Thông tin chuyển khoản</h4>
        <p class="text-sm mb-sm">Ngân hàng: <strong>${escapeHtml(info.bankName || 'Vietcombank')}</strong></p>
        <p class="text-sm mb-sm">Số tài khoản: <code>${escapeHtml(info.accountNumber || '—')}</code></p>
        <p class="text-sm mb-sm">Chủ tài khoản: <strong>${escapeHtml(info.accountHolder || 'ZENFLOW YOGA')}</strong></p>
        <p class="text-sm mb-sm">Số tiền: <strong style="color:var(--color-primary-dark);">${formatVnd(info.amount || order.finalAmount)}</strong></p>
        <p class="text-sm mb-0">Nội dung CK: <code>${escapeHtml(info.transferContent || order.orderCode)}</code></p>
      </div>

      <form id="submit-proof-form">
        <div class="form-group">
          <label class="form-label">Ghi chú / Mã giao dịch ngân hàng *</label>
          <input class="form-control" name="proofNote" required placeholder="VD: Đã CK Vietcombank lúc 09:30, mã FT26...">
        </div>
        <div class="form-group">
          <label class="form-label">Link ảnh biên lai (tùy chọn)</label>
          <input class="form-control" name="proofUrl" placeholder="https://...">
        </div>
        <div id="proof-result-box"></div>
        <button type="submit" class="btn btn-primary btn-block">Gửi chứng từ chờ Kế toán duyệt</button>
      </form>
    `;

    step2.querySelector('#submit-proof-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const btn = e.target.querySelector('button[type="submit"]');
      btn.disabled = true;
      try {
        const res = await api.post(`/api/payments/${payment.id}/submit-proof`, {
          proofNote: fd.get('proofNote')?.trim(),
          proofUrl: fd.get('proofUrl')?.trim() || null
        }, { auth: true });
        step2.querySelector('#proof-result-box').innerHTML = `
          <div class="alert alert-success">${escapeHtml(res.message || 'Đã gửi chứng từ chuyển khoản!')}</div>
        `;
        showToast('Đã nộp chứng từ chuyển khoản cho Kế toán đối soát', 'success');
      } catch (err) {
        step2.querySelector('#proof-result-box').innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
        btn.disabled = false;
      }
    });
  } else {
    step2.innerHTML = `
      <div class="alert alert-info">
        <h4>Đã ghi nhận thanh toán tiền mặt</h4>
        <p class="mb-0">${escapeHtml(payData.cashInstructions || `Vui lòng cung cấp mã đơn ${order.orderCode} tại quầy lễ tân.`)}</p>
      </div>
      <a href="student.html#orders" class="btn btn-primary btn-block">Theo dõi trong Đơn hàng của tôi</a>
    `;
  }
}

async function loadCourses() {
  const kw = document.getElementById('course-search').value.trim();
  const cat = document.getElementById('course-category').value;
  const params = new URLSearchParams();
  if (cat) params.set('category', cat);
  if (kw) params.set('keyword', kw);
  const qs = params.toString() ? `?${params.toString()}` : '';

  try {
    const res = await api.get(`/api/courses${qs}`, { noAuth: true });
    const list = res?.data || [];
    if (!cat && !kw) {
      coursesList = list;
      const cats = [...new Set(list.map((c) => c.category).filter(Boolean))];
      const sel = document.getElementById('course-category');
      sel.innerHTML = `<option value="">Tất cả danh mục</option>` + cats.map((x) => `<option value="${escapeHtml(x)}">${escapeHtml(formatLabel(x))}</option>`).join('');
    }
    renderCourses(list);
  } catch (err) {
    document.getElementById('courses-grid').innerHTML = `<div class="alert alert-danger" style="grid-column:1/-1;">${escapeHtml(err.message)}</div>`;
  }
}

async function init() {
  await loadCourses();
  try {
    const promoRes = await api.get('/api/promotions/active', { noAuth: true });
    const promos = promoRes?.data || [];
    if (promos.length) {
      document.getElementById('courses-promo-strip').innerHTML = `
        <div class="alert alert-success">
          🏷️ <strong>Mã khuyến mãi đang hiệu lực:</strong>
          ${promos.map((p) => `<span class="badge badge-light" style="margin-left:6px;"><strong>${escapeHtml(p.code)}</strong> – ${escapeHtml(p.title)}</span>`).join('')}
        </div>
      `;
    }
  } catch { /* ignore */ }

  const qs = new URLSearchParams(window.location.search);
  if (qs.get('id')) openCourseDetailModal(qs.get('id'));
  if (qs.get('buy')) {
    const target = coursesList.find((c) => String(c.id) === qs.get('buy'));
    if (target) openCheckoutDrawer(target);
  }
}

document.getElementById('course-search-btn').addEventListener('click', loadCourses);
document.getElementById('course-category').addEventListener('change', loadCourses);
document.getElementById('course-search').addEventListener('keydown', (e) => {
  if (e.key === 'Enter') loadCourses();
});

init();
