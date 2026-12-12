import { api } from './api.js';
import { isLoggedIn } from './auth-state.js';
import { escapeHtml, formatVnd, showToast } from './ui.js';

/**
 * Open Checkout Drawer for purchasing an Online Course (creates order + initiates payment).
 */
export function openCheckoutDrawer(course, opts = {}) {
  if (!isLoggedIn()) {
    showToast('Vui lòng đăng nhập tài khoản học viên để đặt mua khóa học', 'warning');
    const next = encodeURIComponent(`courses.html?buy=${course.id}`);
    setTimeout(() => { window.location.href = `auth.html?next=${next}`; }, 600);
    return;
  }

  document.getElementById('checkout-drawer')?.remove();
  let appliedPromo = null;
  const basePrice = Number(course.effectivePrice || course.price || 0);

  const backdrop = document.createElement('div');
  backdrop.id = 'checkout-drawer';
  backdrop.className = 'drawer-backdrop';

  backdrop.innerHTML = `
    <div class="drawer-panel">
      <div class="modal-header">
        <div>
          <span class="section-eyebrow" style="margin-bottom:2px;">Đặt mua gói / khóa học</span>
          <h3 class="mb-0">Thanh toán đơn hàng</h3>
        </div>
        <button type="button" class="modal-close" id="close-checkout">×</button>
      </div>

      <div id="checkout-step-1">
        <div class="card mb-md" style="padding:14px;background:var(--color-primary-tint);">
          <div class="text-xs text-muted">KHÓA HỌC ONLINE • ${escapeHtml(course.accessDisplay || 'Học mãi mãi')}</div>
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

        ${renderMethodRadios('payMethod')}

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

      <div id="checkout-step-2" class="hidden"></div>
    </div>
  `;

  backdrop.addEventListener('click', (e) => { if (e.target === backdrop) backdrop.remove(); });
  backdrop.querySelector('#close-checkout').addEventListener('click', () => backdrop.remove());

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
      const currentOrder = orderRes.data;

      const payRes = await api.post(`/api/payments/orders/${encodeURIComponent(currentOrder.orderCode)}/pay`, {
        method
      }, { auth: true });

      renderCheckoutStep2(backdrop, currentOrder, payRes.data, method, opts.onSuccess);
    } catch (err) {
      errBox.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
      btn.disabled = false;
      btn.textContent = 'Xác nhận tạo đơn & Thanh toán';
    }
  });

  document.body.appendChild(backdrop);
}

/**
 * Open Payment Drawer directly for an existing PENDING / FAILED order inside Student Portal.
 */
export function openOrderPaymentDrawer(order, opts = {}) {
  document.getElementById('checkout-drawer')?.remove();
  const backdrop = document.createElement('div');
  backdrop.id = 'checkout-drawer';
  backdrop.className = 'drawer-backdrop';

  backdrop.innerHTML = `
    <div class="drawer-panel">
      <div class="modal-header">
        <div>
          <span class="section-eyebrow" style="margin-bottom:2px;">Tiếp tục thanh toán đơn hàng</span>
          <h3 class="mb-0">Đơn ${escapeHtml(order.orderCode)}</h3>
        </div>
        <button type="button" class="modal-close" id="close-checkout">×</button>
      </div>

      <div id="checkout-step-1">
        <div class="card mb-md" style="padding:14px;background:var(--color-primary-tint);">
          <div class="text-xs text-muted">GÓI / KHÓA HỌC</div>
          <h4 class="mb-sm" style="margin-top:4px;">${escapeHtml(order.courseTitle)}</h4>
          <div class="flex-between">
            <span class="text-sm text-muted">Số tiền cần thanh toán</span>
            <strong style="color:var(--color-primary-dark);">${formatVnd(order.finalAmount)}</strong>
          </div>
        </div>

        ${renderMethodRadios('orderPayMethod')}

        <div id="checkout-error"></div>
        <button type="button" class="btn btn-primary btn-block btn-lg" id="pay-existing-order-btn">
          Tiếp tục thanh toán ngay
        </button>
      </div>

      <div id="checkout-step-2" class="hidden"></div>
    </div>
  `;

  backdrop.addEventListener('click', (e) => { if (e.target === backdrop) backdrop.remove(); });
  backdrop.querySelector('#close-checkout').addEventListener('click', () => backdrop.remove());

  backdrop.querySelector('#pay-existing-order-btn').addEventListener('click', async () => {
    const errBox = backdrop.querySelector('#checkout-error');
    errBox.innerHTML = '';
    const btn = backdrop.querySelector('#pay-existing-order-btn');
    const method = backdrop.querySelector('input[name="orderPayMethod"]:checked')?.value || 'ONLINE_GATEWAY';
    btn.disabled = true;
    btn.textContent = 'Đang khởi tạo thanh toán...';

    try {
      const payRes = await api.post(`/api/payments/orders/${encodeURIComponent(order.orderCode)}/pay`, {
        method
      }, { auth: true });
      renderCheckoutStep2(backdrop, order, payRes.data, method, opts.onSuccess);
    } catch (err) {
      errBox.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
      btn.disabled = false;
      btn.textContent = 'Tiếp tục thanh toán ngay';
    }
  });

  document.body.appendChild(backdrop);
}

function renderMethodRadios(name) {
  return `
    <div class="form-group">
      <label class="form-label">Chọn phương thức thanh toán</label>
      <label class="radio-card">
        <input type="radio" name="${name}" value="ONLINE_GATEWAY" checked>
        <div>
          <strong>Cổng thanh toán trực tuyến (HMAC Gateway)</strong>
          <div class="text-xs text-muted">Xác nhận tự động & mở khóa bài học ngay lập tức</div>
        </div>
      </label>
      <label class="radio-card">
        <input type="radio" name="${name}" value="BANK_TRANSFER">
        <div>
          <strong>Chuyển khoản ngân hàng (Có đối soát)</strong>
          <div class="text-xs text-muted">Nhận thông tin chuyển khoản, nộp chứng từ để Kế toán duyệt</div>
        </div>
      </label>
      <label class="radio-card">
        <input type="radio" name="${name}" value="CASH">
        <div>
          <strong>Thanh toán tiền mặt tại quầy</strong>
          <div class="text-xs text-muted">Ghi nhận đơn chờ Kế toán xác nhận khi đóng trực tiếp</div>
        </div>
      </label>
    </div>
  `;
}

function renderCheckoutStep2(backdrop, order, payData, method, onSuccess) {
  backdrop.querySelector('#checkout-step-1').classList.add('hidden');
  const step2 = backdrop.querySelector('#checkout-step-2');
  step2.classList.remove('hidden');

  const payment = payData.payment;

  if (method === 'ONLINE_GATEWAY') {
    const cb = payData.callbackSamplePayload;
    step2.innerHTML = `
      <div class="alert alert-success">
        Đơn <strong>${escapeHtml(order.orderCode)}</strong> (${formatVnd(order.finalAmount)}) đã sẵn sàng thanh toán.
      </div>
      <div class="panel-card mb-md">
        <h4>Cổng thanh toán trực tuyến (HMAC)</h4>
        <p class="text-sm text-muted">Mã giao dịch: <code>${escapeHtml(payment.transactionRef)}</code></p>
        <p class="text-sm">Nhấn nút bên dưới để hoàn tất thanh toán có chữ ký HMAC và <strong>mở khóa gói học ngay lập tức</strong>.</p>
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
            🎉 ${escapeHtml(res.message || 'Thanh toán thành công! Khóa học đã được mở khóa.')}
            <div class="mt-sm flex gap-sm">
              <a href="course-learn.html?courseId=${order.courseId}" class="btn btn-primary btn-sm">▶ Vào học ngay</a>
              <a href="student.html" class="btn btn-outline btn-sm">Khóa học của tôi</a>
            </div>
          </div>
        `;
        showToast('Thanh toán thành công! Gói học đã được mở khóa.', 'success');
        if (typeof onSuccess === 'function') onSuccess();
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
        if (typeof onSuccess === 'function') onSuccess();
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
    if (typeof onSuccess === 'function') onSuccess();
  }
}

/**
 * Online Payment & Registration Drawer for Direct Yoga Class Packages (classes.html & student.html).
 */
export function openClassCheckoutDrawer(yogaClass, schedule, existingReg = null, opts = {}) {
  if (!isLoggedIn()) {
    showToast('Vui lòng đăng nhập để đăng ký và thanh toán gói lớp Yoga', 'warning');
    const next = encodeURIComponent(window.location.pathname + window.location.search);
    setTimeout(() => { window.location.href = `auth.html?next=${next}`; }, 600);
    return;
  }

  document.getElementById('checkout-drawer')?.remove();
  let appliedPromo = existingReg?.promotionCode || null;
  let currentReg = existingReg;
  const basePrice = Number(existingReg?.amount ?? yogaClass?.fee ?? 0);
  const initialFinal = Number(existingReg?.finalAmount ?? basePrice);
  const initialDiscount = Number(existingReg?.discountAmount ?? 0);
  const classTitle = existingReg?.className || yogaClass?.name || 'Lớp Yoga trực tiếp';
  const schedId = existingReg?.id || schedule?.id;
  const schedDate = existingReg?.scheduleDate || schedule?.scheduleDate || '';
  const schedTime = (existingReg?.startTime || schedule?.startTime || '').slice(0, 5)
    + ' – ' + (existingReg?.endTime || schedule?.endTime || '').slice(0, 5);
  const schedLoc = existingReg?.location || schedule?.location || '';

  const backdrop = document.createElement('div');
  backdrop.id = 'checkout-drawer';
  backdrop.className = 'drawer-backdrop';

  backdrop.innerHTML = `
    <div class="drawer-panel">
      <div class="modal-header">
        <div>
          <span class="section-eyebrow" style="margin-bottom:2px;">Thanh toán Online Gói Lớp Yoga</span>
          <h3 class="mb-0">${existingReg ? 'Thanh toán gói đã đăng ký' : 'Đăng ký & Thanh toán Online'}</h3>
        </div>
        <button type="button" class="modal-close" id="close-checkout">×</button>
      </div>

      <div id="cls-checkout-step-1">
        <div class="card mb-md" style="padding:14px;background:var(--color-primary-tint);">
          <div class="text-xs text-muted">LỚP TRỰC TIẾP • ${escapeHtml(schedDate)} (${escapeHtml(schedTime)})</div>
          <h4 class="mb-sm" style="margin-top:4px;">${escapeHtml(classTitle)}</h4>
          <div class="text-xs text-muted mb-sm">📍 ${escapeHtml(schedLoc)}</div>
          <div class="flex-between">
            <span class="text-sm text-muted">Học phí gói lớp</span>
            <strong style="color:var(--color-primary-dark);">${formatVnd(basePrice)}</strong>
          </div>
        </div>

        ${!existingReg ? `
          <div class="form-group">
            <label class="form-label">Mã khuyến mãi (nếu có)</label>
            <div class="flex gap-sm">
              <input class="form-control" id="cls-promo-input" placeholder="VD: YOGA20">
              <button type="button" class="btn btn-outline btn-sm" id="cls-apply-promo">Áp dụng</button>
            </div>
            <div id="cls-promo-fb" class="text-xs mt-sm"></div>
          </div>
        ` : ''}

        ${renderMethodRadios('clsPayMethod')}

        <div id="cls-bank-proof-wrap" class="form-group hidden">
          <label class="form-label">Ghi chú / Mã giao dịch chuyển khoản</label>
          <input class="form-control" id="cls-proof-note" placeholder="VD: Đã CK Vietcombank mã FT26...">
        </div>

        <div style="border-top:1px solid var(--color-border);padding-top:14px;margin-top:14px;">
          <div class="flex-between text-sm mb-sm">
            <span class="text-muted">Học phí gốc:</span>
            <span>${formatVnd(basePrice)}</span>
          </div>
          <div class="flex-between text-sm mb-sm">
            <span class="text-muted">Giảm giá ưu đãi:</span>
            <span id="cls-discount">-${formatVnd(initialDiscount)}</span>
          </div>
          <div class="flex-between mb-md" style="font-size:1.1rem;font-weight:700;">
            <span>Tổng thanh toán:</span>
            <span id="cls-total" style="color:var(--color-primary-dark);">${formatVnd(initialFinal)}</span>
          </div>
        </div>

        <div id="cls-checkout-error"></div>
        <button type="button" class="btn btn-primary btn-block btn-lg" id="cls-confirm-pay-btn">
          Xác nhận & Thanh toán Online ngay
        </button>
      </div>

      <div id="cls-checkout-step-2" class="hidden"></div>
    </div>
  `;

  backdrop.addEventListener('click', (e) => { if (e.target === backdrop) backdrop.remove(); });
  backdrop.querySelector('#close-checkout').addEventListener('click', () => backdrop.remove());

  backdrop.querySelectorAll('input[name="clsPayMethod"]').forEach((r) => {
    r.addEventListener('change', () => {
      const m = backdrop.querySelector('input[name="clsPayMethod"]:checked')?.value;
      backdrop.querySelector('#cls-bank-proof-wrap').classList.toggle('hidden', m !== 'BANK_TRANSFER');
      const btn = backdrop.querySelector('#cls-confirm-pay-btn');
      btn.textContent = m === 'ONLINE_GATEWAY'
        ? 'Xác nhận & Thanh toán Online ngay'
        : (m === 'BANK_TRANSFER' ? 'Ghi nhận giữ chỗ & Gửi chuyển khoản' : 'Giữ chỗ & Thanh toán tại quầy');
    });
  });

  backdrop.querySelector('#cls-apply-promo')?.addEventListener('click', async () => {
    const code = backdrop.querySelector('#cls-promo-input').value.trim();
    const fb = backdrop.querySelector('#cls-promo-fb');
    if (!code) {
      appliedPromo = null;
      fb.innerHTML = '';
      backdrop.querySelector('#cls-discount').textContent = '-0đ';
      backdrop.querySelector('#cls-total').textContent = formatVnd(basePrice);
      return;
    }
    try {
      const res = await api.get(`/api/promotions/preview?code=${encodeURIComponent(code)}&amount=${basePrice}`, { noAuth: true });
      const d = res?.data;
      appliedPromo = code;
      const disc = Number(d?.discountAmount || 0);
      backdrop.querySelector('#cls-discount').textContent = `-${formatVnd(disc)}`;
      backdrop.querySelector('#cls-total').textContent = formatVnd(Math.max(0, basePrice - disc));
      fb.innerHTML = `<span style="color:var(--color-success);">✓ Đã áp dụng mã <strong>${escapeHtml(code)}</strong> (-${formatVnd(disc)})</span>`;
    } catch (err) {
      appliedPromo = null;
      backdrop.querySelector('#cls-discount').textContent = '-0đ';
      backdrop.querySelector('#cls-total').textContent = formatVnd(basePrice);
      fb.innerHTML = `<span style="color:var(--color-danger);">${escapeHtml(err.message)}</span>`;
    }
  });

  backdrop.querySelector('#cls-confirm-pay-btn').addEventListener('click', async () => {
    const errBox = backdrop.querySelector('#cls-checkout-error');
    errBox.innerHTML = '';
    const btn = backdrop.querySelector('#cls-confirm-pay-btn');
    const method = backdrop.querySelector('input[name="clsPayMethod"]:checked')?.value || 'ONLINE_GATEWAY';
    const proofNote = backdrop.querySelector('#cls-proof-note')?.value?.trim() || null;
    btn.disabled = true;
    btn.textContent = 'Đang xử lý thanh toán...';

    try {
      if (!currentReg) {
        const regRes = await api.post(`/api/schedules/${schedId}/register`, {
          promotionCode: appliedPromo,
          paymentMethod: method
        }, { auth: true });
        currentReg = regRes.data;
      }

      const payRes = await api.post(`/api/schedules/${schedId}/pay`, {
        paymentMethod: method,
        proofNote
      }, { auth: true });
      const paidReg = payRes.data;

      backdrop.querySelector('#cls-checkout-step-1').classList.add('hidden');
      const step2 = backdrop.querySelector('#cls-checkout-step-2');
      step2.classList.remove('hidden');

      const isPaid = paidReg.paymentStatus === 'PAID';
      step2.innerHTML = `
        <div class="alert ${isPaid ? 'alert-success' : 'alert-info'}">
          <h4 class="mb-sm">${isPaid ? '🎉 Thanh toán Online thành công!' : '✅ Đã đăng ký giữ chỗ thành công!'}</h4>
          <p class="text-sm mb-sm">Mã đăng ký: <code>${escapeHtml(paidReg.orderCode)}</code></p>
          <p class="text-sm mb-sm">Mã giao dịch: <code>${escapeHtml(paidReg.transactionRef)}</code></p>
          <p class="text-sm mb-0">Số tiền: <strong>${formatVnd(paidReg.finalAmount)}</strong> • Trạng thái: <strong>${isPaid ? 'Đã thanh toán' : 'Chờ xác nhận'}</strong></p>
        </div>
        ${method === 'BANK_TRANSFER' ? `
          <div class="panel-card mb-md" style="background:var(--color-primary-tint);">
            <h4 class="mb-sm">Thông tin chuyển khoản</h4>
            <p class="text-sm mb-sm">Ngân hàng: <strong>Vietcombank</strong> • STK: <code>1029384756</code></p>
            <p class="text-sm mb-0">Nội dung CK: <code>${escapeHtml(paidReg.orderCode)}</code></p>
          </div>
        ` : ''}
        <a href="student.html" class="btn btn-primary btn-block">Xem trong Không gian Học viên</a>
      `;
      showToast(isPaid ? 'Thanh toán Online gói lớp thành công!' : 'Đã đăng ký và ghi nhận phương thức thanh toán!', 'success');
      if (typeof opts.onSuccess === 'function') opts.onSuccess();
    } catch (err) {
      errBox.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
      btn.disabled = false;
      btn.textContent = 'Xác nhận & Thanh toán Online ngay';
    }
  });

  document.body.appendChild(backdrop);
}
