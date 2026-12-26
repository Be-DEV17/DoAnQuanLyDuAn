import { api } from '../api.js';
import { BACKOFFICE_ROLES, ROLE_LABELS } from '../config.js';
import { requireAuth, getUser, hasRole, refreshProfile } from '../auth-state.js';
import {
  mountLayout,
  escapeHtml,
  formatVnd,
  formatDate,
  formatDateTime,
  formatLabel,
  resolveMediaUrl,
  statusBadge,
  exportToCsv,
  showToast
} from '../ui.js';

if (!requireAuth(BACKOFFICE_ROLES)) {
  throw new Error('Unauthorized backoffice access');
}

mountLayout('admin');

const ALL_TABS = [
  { id: 'reports', label: '📊 Báo cáo Tổng hợp', roles: ['ADMIN', 'ACCOUNTANT', 'COURSE_MANAGER', 'CONSULTANT'] },
  { id: 'finance', label: '💳 Đối soát Kế toán & Đơn hàng', roles: ['ACCOUNTANT', 'ADMIN'] },
  { id: 'leads', label: '📞 Chăm sóc Lead & Tư vấn', roles: ['CONSULTANT', 'ADMIN'] },
  { id: 'lms', label: '🎓 Khóa Online & Mã kích hoạt', roles: ['COURSE_MANAGER', 'ADMIN', 'ACCOUNTANT'] },
  { id: 'catalog', label: '📅 Lớp trực tiếp, Lịch & Ưu đãi', roles: ['COURSE_MANAGER', 'ADMIN'] },
  { id: 'cms', label: '🎬 Blog, Video & CMS', roles: ['CONTENT_EDITOR', 'INSTRUCTOR', 'CONSULTANT', 'COURSE_MANAGER', 'ADMIN'] },
  { id: 'chatbot', label: '🤖 Chatbot AI & FAQ', roles: ['ADMIN', 'CONSULTANT', 'CONTENT_EDITOR'] },
  { id: 'system', label: '🛡️ Tài khoản, 7 Vai trò & Audit', roles: ['ADMIN'] }
];

let activeTab = null;
let lastReportData = null;

function buildTabs() {
  const allowed = ALL_TABS.filter((t) => hasRole(...t.roles));
  const tabsHost = document.getElementById('admin-tabs');
  if (!allowed.length) {
    document.getElementById('admin-workspace').innerHTML = `<div class="alert alert-warning">Tài khoản chưa được cấp quyền quản trị phân hệ nào.</div>`;
    return;
  }
  activeTab = allowed[0].id;
  tabsHost.innerHTML = allowed.map((t) => `
    <button type="button" class="tab-btn ${t.id === activeTab ? 'active' : ''}" data-atab="${t.id}">${t.label}</button>
  `).join('');

  tabsHost.querySelectorAll('[data-atab]').forEach((btn) => {
    btn.addEventListener('click', () => {
      activeTab = btn.dataset.atab;
      tabsHost.querySelectorAll('[data-atab]').forEach((b) => b.classList.toggle('active', b === btn));
      loadTab(activeTab);
    });
  });

  loadTab(activeTab);
}

async function loadTab(tabId) {
  const ws = document.getElementById('admin-workspace');
  ws.innerHTML = `<div class="empty-state">Đang tải dữ liệu...</div>`;
  try {
    if (tabId === 'reports') await renderReportsTab(ws);
    else if (tabId === 'finance') await renderFinanceTab(ws);
    else if (tabId === 'leads') await renderLeadsTab(ws);
    else if (tabId === 'lms') await renderLmsTab(ws);
    else if (tabId === 'catalog') await renderCatalogTab(ws);
    else if (tabId === 'cms') await renderCmsTab(ws);
    else if (tabId === 'chatbot') await renderChatbotTab(ws);
    else if (tabId === 'system') await renderSystemTab(ws);
  } catch (err) {
    ws.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
  }
}

/* =========================================================================
   TAB 1: REPORTS & CLIENT-SIDE CSV EXPORT (Option C + SRS 2.18)
   ========================================================================= */
async function renderReportsTab(ws, fromDate = '', toDate = '') {
  const params = new URLSearchParams();
  if (fromDate) params.set('fromDate', fromDate);
  if (toDate) params.set('toDate', toDate);
  const qs = params.toString() ? `?${params.toString()}` : '';
  const res = await api.get(`/api/admin/reports/summary${qs}`, { auth: true });
  const r = res.data;
  lastReportData = r;

  const fin = r.financialSummary || {};
  const ord = r.ordersSummary || {};
  const lrn = r.learningSummary || {};

  ws.innerHTML = `
    <div class="flex-between flex-wrap gap-md mb-md">
      <div>
        <h2 class="mb-0">Báo cáo Tổng hợp & Doanh thu Tách biệt (SRS 2.18)</h2>
        <p class="text-sm text-muted mb-0">Doanh thu đã xác nhận luôn tách riêng khỏi đơn hủy & hoàn tiền.</p>
      </div>
      <div class="flex flex-wrap gap-sm">
        <input type="date" id="rep-from" class="form-control" style="width:auto;" value="${escapeHtml(fromDate)}">
        <input type="date" id="rep-to" class="form-control" style="width:auto;" value="${escapeHtml(toDate)}">
        <button type="button" class="btn btn-outline btn-sm" id="rep-filter-btn">Lọc kỳ</button>
        <button type="button" class="btn btn-primary btn-sm" id="rep-csv-btn">⬇ Xuất báo cáo CSV</button>
      </div>
    </div>

    <div class="grid grid-4 mb-lg">
      <div class="stat-card" style="border-top:4px solid var(--color-success);">
        <div class="stat-label">Doanh thu đã xác nhận</div>
        <div class="stat-value" style="color:var(--color-success);">${formatVnd(fin.confirmedRevenue || 0)}</div>
        <div class="stat-sub">${ord.confirmedOrdersCount || 0} đơn PAID / COMPLETED</div>
      </div>
      <div class="stat-card" style="border-top:4px solid var(--color-danger);">
        <div class="stat-label">Đơn hủy / Hoàn tiền (Tách riêng)</div>
        <div class="stat-value" style="color:var(--color-danger);">${formatVnd(Number(fin.cancelledOrdersAmount || 0) + Number(fin.refundedOrdersAmount || 0))}</div>
        <div class="stat-sub">Hủy: ${ord.cancelledOrdersCount || 0} (${formatVnd(fin.cancelledOrdersAmount || 0)}) • Hoàn: ${ord.refundedOrdersCount || 0} (${formatVnd(fin.refundedOrdersAmount || 0)})</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">Học viên & Lead tiếp nhận</div>
        <div class="stat-value">${r.totalStudents || 0} HV / ${r.totalLeads || 0} Lead</div>
        <div class="stat-sub">Đơn chờ thanh toán/duyệt: ${ord.pendingOrdersCount || 0}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">Quyền học & Tiến độ TB</div>
        <div class="stat-value">${lrn.averageProgressPercent || 0}%</div>
        <div class="stat-sub">Active: ${lrn.activeEnrollments || 0} • Revoked: ${lrn.revokedEnrollments || 0}</div>
      </div>
    </div>

    <div class="grid grid-2">
      <div class="panel-card">
        <h3 class="mb-md">Top khóa học Online bán chạy</h3>
        ${(r.topSellingCourses || []).length ? `
          <div class="table-wrap">
            <table class="data-table">
              <thead><tr><th>Khóa học</th><th>Đơn xác nhận</th><th>Doanh thu</th></tr></thead>
              <tbody>
                ${r.topSellingCourses.map((c) => `
                  <tr>
                    <td><strong>${escapeHtml(c.courseTitle)}</strong></td>
                    <td>${c.confirmedOrders}</td>
                    <td><strong>${formatVnd(c.confirmedRevenue)}</strong></td>
                  </tr>
                `).join('')}
              </tbody>
            </table>
          </div>
        ` : '<p class="text-muted">Chưa có đơn hàng xác nhận trong kỳ.</p>'}
      </div>

      <div class="panel-card">
        <h3 class="mb-md">Phân bố Lead theo loại & trạng thái</h3>
        <div class="mb-md">
          <div class="text-xs text-muted mb-sm" style="font-weight:700;">THEO LOẠI LEAD</div>
          <div class="flex flex-wrap gap-sm">
            ${Object.entries(r.leadsByType || {}).map(([k, v]) => `<span class="badge badge-primary">${escapeHtml(formatLabel(k))}: ${v}</span>`).join('') || '<span class="text-muted text-sm">Chưa có dữ liệu</span>'}
          </div>
        </div>
        <div class="mb-md">
          <div class="text-xs text-muted mb-sm" style="font-weight:700;">THEO TRẠNG THÁI CHĂM SÓC</div>
          <div class="flex flex-wrap gap-sm">
            ${Object.entries(r.leadsByStatus || {}).map(([k, v]) => `<span class="badge badge-info">${escapeHtml(formatLabel(k))}: ${v}</span>`).join('') || '<span class="text-muted text-sm">Chưa có dữ liệu</span>'}
          </div>
        </div>
        <div>
          <div class="text-xs text-muted mb-sm" style="font-weight:700;">THEO NGUỒN TIẾP NHẬN</div>
          <div class="flex flex-wrap gap-sm">
            ${Object.entries(r.leadsBySource || {}).map(([k, v]) => `<span class="badge badge-neutral">${escapeHtml(formatLabel(k))}: ${v}</span>`).join('') || '<span class="text-muted text-sm">Chưa có dữ liệu</span>'}
          </div>
        </div>
      </div>
    </div>
  `;

  ws.querySelector('#rep-filter-btn').addEventListener('click', () => {
    renderReportsTab(ws, ws.querySelector('#rep-from').value, ws.querySelector('#rep-to').value);
  });

  ws.querySelector('#rep-csv-btn').addEventListener('click', () => {
    if (!lastReportData) return;
    const rows = [
      ['Tong so hoc vien', lastReportData.totalStudents || 0, ''],
      ['Tong so Lead', lastReportData.totalLeads || 0, ''],
      ['Doanh thu da xac nhan (VND)', fin.confirmedRevenue || 0, `${ord.confirmedOrdersCount || 0} don`],
      ['Gia tri don huy (VND)', fin.cancelledOrdersAmount || 0, `${ord.cancelledOrdersCount || 0} don`],
      ['Gia tri hoan tien (VND)', fin.refundedOrdersAmount || 0, `${ord.refundedOrdersCount || 0} don`],
      ['Tien do hoc trung binh (%)', lrn.averageProgressPercent || 0, `Active ${lrn.activeEnrollments || 0}`],
      ...(lastReportData.topSellingCourses || []).map((c) => [
        `Khoa hoc: ${c.courseTitle}`, c.confirmedRevenue, `${c.confirmedOrders} don xac nhan`
      ])
    ];
    exportToCsv(
      `zenflow-report-${new Date().toISOString().slice(0, 10)}.csv`,
      ['Chi so / Danh muc', 'Gia tri', 'Ghi chu'],
      rows
    );
    showToast('Đã xuất file báo cáo CSV thành công!', 'success');
  });
}

/* =========================================================================
   TAB 2: ACCOUNTANT PAYMENT VERIFICATION & ORDERS / REFUNDS (SRS 2.13, 2.18)
   ========================================================================= */
async function renderFinanceTab(ws) {
  const [pendRes, ordRes, cancelRes] = await Promise.all([
    api.get('/api/admin/payments/pending', { auth: true }),
    api.get('/api/admin/orders', { auth: true }),
    api.get('/api/admin/cancellation-requests', { auth: true }).catch(() => ({ data: [] }))
  ]);
  const pending = pendRes.data || [];
  const orders = ordRes.data || [];
  const cancelRequests = cancelRes.data || [];
  const pendingCancelCount = cancelRequests.filter((c) => c.requestStatus === 'PENDING_APPROVAL').length;

  ws.innerHTML = `
    <h2 class="mb-sm">Yêu cầu Hủy gói & Hoàn tiền (${pendingCancelCount} chờ duyệt / ${cancelRequests.length} tổng)</h2>
    <p class="text-sm text-muted mb-md">Phê duyệt yêu cầu hủy gói từ hội viên theo công thức khấu trừ đơn giá trung bình mỗi buổi đã dùng. Gói chỉ chuyển <strong>Đã hủy</strong> sau khi phê duyệt.</p>
    <div class="table-wrap mb-lg">
      <table class="data-table">
        <thead>
          <tr><th>Hội viên / Gói học</th><th>Buổi đã dùng</th><th>Đã thanh toán</th><th>Khấu trừ</th><th>Tiền hoàn</th><th>Trạng thái</th><th>Phê duyệt</th></tr>
        </thead>
        <tbody>
          ${cancelRequests.length ? cancelRequests.map((cr) => `
            <tr>
              <td>
                <strong>${escapeHtml(cr.studentName)}</strong> (${escapeHtml(cr.studentEmail)})<br>
                <span class="text-xs text-muted">${escapeHtml(cr.courseTitle)} • Lý do: ${escapeHtml(cr.reason || '—')}</span>
              </td>
              <td><strong>${cr.usedSessions}/${cr.totalSessions}</strong><br><span class="text-xs text-muted">TB ${formatVnd(cr.unitPrice)}/buổi</span></td>
              <td>${formatVnd(cr.paidAmount)}</td>
              <td style="color:var(--color-danger);">-${formatVnd(cr.deductedAmount)}</td>
              <td><strong style="color:var(--color-success);">${formatVnd(cr.refundAmount)}</strong></td>
              <td>${statusBadge(cr.requestStatus)} ${statusBadge(cr.refundStatus)}</td>
              <td>
                ${cr.requestStatus === 'PENDING_APPROVAL' ? `
                  <div class="flex gap-sm flex-wrap">
                    <button type="button" class="btn btn-primary btn-sm" data-approve-cancel="${cr.id}">✓ Duyệt hủy & Hoàn</button>
                    <button type="button" class="btn btn-danger btn-sm" data-reject-cancel="${cr.id}">Từ chối</button>
                  </div>
                ` : `<span class="text-xs text-muted">${escapeHtml(cr.reviewNote || 'Đã xử lý')}</span>`}
              </td>
            </tr>
          `).join('') : `<tr><td colspan="7" class="text-center text-muted" style="padding:24px;">Chưa có yêu cầu hủy gói nào.</td></tr>`}
        </tbody>
      </table>
    </div>

    <h2 class="mb-sm">Giao dịch chờ Kế toán đối soát (${pending.length})</h2>
    <p class="text-sm text-muted mb-md">Xác nhận thanh toán chuyển khoản/tiền mặt để cấp quyền học, hoặc từ chối / yêu cầu bổ sung chứng từ (SRS 2.13).</p>

    <div class="table-wrap mb-lg">
      <table class="data-table">
        <thead>
          <tr><th>Mã GD / Đơn</th><th>Học viên</th><th>Khóa học</th><th>Số tiền</th><th>Chứng từ / Ghi chú</th><th>Thao tác Kế toán</th></tr>
        </thead>
        <tbody>
          ${pending.length ? pending.map((p) => `
            <tr>
              <td><code>${escapeHtml(p.transactionRef)}</code><br><span class="text-xs text-muted">${escapeHtml(p.orderCode)}</span></td>
              <td><strong>${escapeHtml(p.studentName)}</strong><br><span class="text-xs text-muted">${escapeHtml(p.studentEmail)}</span></td>
              <td>${escapeHtml(p.courseTitle)}<br><span class="badge badge-neutral">${escapeHtml(formatLabel(p.method))}</span></td>
              <td><strong>${formatVnd(p.amount)}</strong></td>
              <td>
                <div class="text-xs">${escapeHtml(p.proofNote || 'Chưa nộp ghi chú')}</div>
                ${p.proofUrl ? `<a href="${escapeHtml(p.proofUrl)}" target="_blank" rel="noopener" class="text-xs" style="color:var(--color-primary);text-decoration:underline;">Xem biên lai ↗</a>` : ''}
              </td>
              <td>
                <div class="flex gap-sm flex-wrap">
                  <button type="button" class="btn btn-primary btn-sm" data-approve-pay="${p.id}">✓ Duyệt & Cấp quyền</button>
                  <button type="button" class="btn btn-outline btn-sm" data-moreinfo-pay="${p.id}">Yêu cầu bổ sung</button>
                  <button type="button" class="btn btn-danger btn-sm" data-reject-pay="${p.id}">Từ chối</button>
                </div>
              </td>
            </tr>
          `).join('') : `<tr><td colspan="6" class="text-center text-muted" style="padding:28px;">Không có giao dịch nào đang chờ đối soát.</td></tr>`}
        </tbody>
      </table>
    </div>

    <h3 class="mb-sm">Quản lý Đơn hàng & Hoàn tiền (${orders.length})</h3>
    <div class="table-wrap">
      <table class="data-table">
        <thead>
          <tr><th>Mã đơn</th><th>Học viên</th><th>Khóa học</th><th>Thanh toán</th><th>Trạng thái</th><th>Thao tác</th></tr>
        </thead>
        <tbody>
          ${orders.map((o) => `
            <tr>
              <td><code>${escapeHtml(o.orderCode)}</code><br><span class="text-xs text-muted">${formatDateTime(o.createdAt)}</span></td>
              <td>${escapeHtml(o.studentName)}<br><span class="text-xs text-muted">${escapeHtml(o.studentEmail)}</span></td>
              <td>${escapeHtml(o.courseTitle)}</td>
              <td><strong>${formatVnd(o.finalAmount)}</strong><br><span class="text-xs text-muted">${escapeHtml(formatLabel(o.paymentMethod, '—'))}</span></td>
              <td>${statusBadge(o.status)}</td>
              <td>
                ${['PAID', 'COMPLETED'].includes((o.status || '').toUpperCase())
                  ? `<button type="button" class="btn btn-danger btn-sm" data-refund-order="${o.id}">Hoàn tiền & Thu hồi</button>`
                  : '—'}
              </td>
            </tr>
          `).join('')}
        </tbody>
      </table>
    </div>
  `;

  ws.querySelectorAll('[data-approve-cancel]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      const note = prompt('Ghi chú phê duyệt hủy gói & hoàn tiền:', 'Đã phê duyệt hủy gói và xử lý hoàn tiền đúng quy định');
      if (note === null) return;
      try {
        await api.patch(`/api/admin/cancellation-requests/${btn.dataset.approveCancel}/approve`, { reviewNote: note }, { auth: true });
        showToast('Đã phê duyệt hủy gói và cập nhật trạng thái hoàn tiền!', 'success');
        renderFinanceTab(ws);
      } catch (err) { showToast(err.message, 'error'); }
    });
  });

  ws.querySelectorAll('[data-reject-cancel]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      const note = prompt('Lý do từ chối yêu cầu hủy gói:', 'Chưa đủ điều kiện hủy gói theo chính sách');
      if (!note) return;
      try {
        await api.patch(`/api/admin/cancellation-requests/${btn.dataset.rejectCancel}/reject`, { reviewNote: note }, { auth: true });
        showToast('Đã từ chối yêu cầu hủy gói (gói giữ nguyên hiệu lực)', 'warning');
        renderFinanceTab(ws);
      } catch (err) { showToast(err.message, 'error'); }
    });
  });

  ws.querySelectorAll('[data-approve-pay]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      const note = prompt('Ghi chú đối soát xác nhận:', 'Đã đối soát sao kê khớp số tiền');
      if (note === null) return;
      try {
        await api.patch(`/api/admin/payments/${btn.dataset.approvePay}/approve`, { verificationNote: note }, { auth: true });
        showToast('Đã xác nhận thanh toán & cấp quyền học!', 'success');
        renderFinanceTab(ws);
      } catch (err) { showToast(err.message, 'error'); }
    });
  });

  ws.querySelectorAll('[data-moreinfo-pay]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      const note = prompt('Nội dung yêu cầu học viên bổ sung chứng từ:', 'Vui lòng gửi ảnh chụp biên lai rõ mã giao dịch');
      if (!note) return;
      try {
        await api.patch(`/api/admin/payments/${btn.dataset.moreinfoPay}/reject`, { verificationNote: note, requestMoreInfo: true }, { auth: true });
        showToast('Đã chuyển sang trạng thái chờ bổ sung chứng từ', 'info');
        renderFinanceTab(ws);
      } catch (err) { showToast(err.message, 'error'); }
    });
  });

  ws.querySelectorAll('[data-reject-pay]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      const note = prompt('Lý do từ chối giao dịch:', 'Không nhận được tiền trên tài khoản ngân hàng');
      if (!note) return;
      try {
        await api.patch(`/api/admin/payments/${btn.dataset.rejectPay}/reject`, { verificationNote: note, requestMoreInfo: false }, { auth: true });
        showToast('Đã từ chối giao dịch', 'warning');
        renderFinanceTab(ws);
      } catch (err) { showToast(err.message, 'error'); }
    });
  });

  ws.querySelectorAll('[data-refund-order]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      const reason = prompt('Lý do hoàn tiền & thu hồi quyền học:', 'Học viên yêu cầu hoàn tiền theo chính sách');
      if (!reason) return;
      try {
        await api.patch(`/api/admin/orders/${btn.dataset.refundOrder}/refund?reason=${encodeURIComponent(reason)}`, null, { auth: true });
        showToast('Đã xử lý hoàn tiền và thu hồi quyền học!', 'success');
        renderFinanceTab(ws);
      } catch (err) { showToast(err.message, 'error'); }
    });
  });
}

/* =========================================================================
   TAB 3: CONSULTANT LEADS CARE (SRS 2.18)
   ========================================================================= */
async function renderLeadsTab(ws, leadType = '', status = '') {
  const params = new URLSearchParams();
  if (leadType) params.set('leadType', leadType);
  if (status) params.set('status', status);
  const qs = params.toString() ? `?${params.toString()}` : '';
  const res = await api.get(`/api/admin/leads${qs}`, { auth: true });
  const leads = res.data || [];

  ws.innerHTML = `
    <div class="flex-between flex-wrap gap-md mb-md">
      <div>
        <h2 class="mb-0">Chăm sóc Lead, Khóa 7 ngày & Liên hệ (${leads.length})</h2>
        <p class="text-sm text-muted mb-0">Cập nhật trạng thái chăm sóc và ghi chú tư vấn cho khách hàng tiềm năng.</p>
      </div>
      <div class="flex gap-sm flex-wrap">
        <select id="lead-type-filter" class="form-select" style="width:auto;">
          <option value="">Tất cả loại</option>
          ${['CONSULTATION', 'FREE_7_DAYS', 'CONTACT', 'RECRUITMENT'].map((t) => `<option value="${t}" ${leadType === t ? 'selected' : ''}>${t}</option>`).join('')}
        </select>
        <select id="lead-status-filter" class="form-select" style="width:auto;">
          <option value="">Tất cả trạng thái</option>
          ${['NEW', 'CONTACTED', 'QUALIFIED', 'CONVERTED', 'CLOSED'].map((s) => `<option value="${s}" ${status === s ? 'selected' : ''}>${s}</option>`).join('')}
        </select>
      </div>
    </div>

    <div class="table-wrap">
      <table class="data-table">
        <thead>
          <tr><th>Khách hàng</th><th>Loại & Nguồn</th><th>Quan tâm / Nội dung</th><th>Trạng thái</th><th>Ghi chú chăm sóc</th><th>Cập nhật</th></tr>
        </thead>
        <tbody>
          ${leads.length ? leads.map((l) => `
            <tr>
              <td><strong>${escapeHtml(l.fullName)}</strong><br><span class="text-xs text-muted">${escapeHtml(l.email || '')} ${escapeHtml(l.phone || '')}</span></td>
              <td><span class="badge badge-primary">${escapeHtml(formatLabel(l.leadType))}</span><br><span class="text-xs text-muted">${escapeHtml(formatLabel(l.source))}</span></td>
              <td><div class="text-sm">${escapeHtml(l.interest || '—')}</div><div class="text-xs text-muted">${escapeHtml(l.message || '')}</div></td>
              <td>${statusBadge(l.status)}</td>
              <td class="text-xs">${escapeHtml(l.careNotes || '—')}</td>
              <td>
                <select class="form-select" style="min-width:130px;padding:6px 10px;font-size:0.82rem;" data-lead-st="${l.id}">
                  ${['NEW', 'CONTACTED', 'QUALIFIED', 'CONVERTED', 'CLOSED'].map((s) => `<option value="${s}" ${l.status === s ? 'selected' : ''}>${s}</option>`).join('')}
                </select>
                <button type="button" class="btn btn-outline btn-sm mt-sm" data-save-lead="${l.id}">Lưu ghi chú</button>
              </td>
            </tr>
          `).join('') : `<tr><td colspan="6" class="text-center text-muted" style="padding:28px;">Chưa có Lead nào phù hợp.</td></tr>`}
        </tbody>
      </table>
    </div>
  `;

  ws.querySelector('#lead-type-filter').addEventListener('change', (e) => renderLeadsTab(ws, e.target.value, ws.querySelector('#lead-status-filter').value));
  ws.querySelector('#lead-status-filter').addEventListener('change', (e) => renderLeadsTab(ws, ws.querySelector('#lead-type-filter').value, e.target.value));

  ws.querySelectorAll('[data-save-lead]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      const id = btn.dataset.saveLead;
      const newStatus = ws.querySelector(`[data-lead-st="${id}"]`).value;
      const note = prompt('Nhập ghi chú chăm sóc khách hàng:', 'Đã gọi điện tư vấn lộ trình');
      if (note === null) return;
      try {
        await api.patch(`/api/admin/leads/${id}`, { status: newStatus, careNotes: note }, { auth: true });
        showToast('Đã cập nhật trạng thái chăm sóc Lead!', 'success');
        renderLeadsTab(ws, leadType, status);
      } catch (err) { showToast(err.message, 'error'); }
    });
  });
}

/* =========================================================================
   TAB 4: ONLINE COURSES, ACTIVATION CODES & ENROLLMENTS (COURSE_MANAGER/ADMIN)
   ========================================================================= */
async function renderLmsTab(ws) {
  const canManageCourses = hasRole('COURSE_MANAGER', 'ADMIN');
  const [coursesRes, codesRes, enrollRes] = await Promise.all([
    canManageCourses ? api.get('/api/admin/courses', { auth: true }) : Promise.resolve({ data: [] }),
    api.get('/api/admin/activation-codes', { auth: true }),
    api.get('/api/admin/enrollments', { auth: true })
  ]);

  const courses = coursesRes.data || [];
  const codes = codesRes.data || [];
  const enrollments = enrollRes.data || [];

  ws.innerHTML = `
    ${canManageCourses ? `
      <div class="grid grid-2 mb-lg" style="align-items:start;">
        <div class="panel-card">
          <h3 class="mb-md">Tạo Khóa học Online mới</h3>
          <form id="create-course-form">
            <div class="form-row">
              <div class="form-group"><label class="form-label">Mã khóa *</label><input class="form-control" name="code" required placeholder="OL-YOGA-05"></div>
              <div class="form-group"><label class="form-label">Slug *</label><input class="form-control" name="slug" required placeholder="yoga-phuc-hoi-online"></div>
            </div>
            <div class="form-group"><label class="form-label">Tên khóa học *</label><input class="form-control" name="title" required placeholder="Yoga Phục Hồi Cột Sống Tại Nhà"></div>
            <div class="form-row">
              <div class="form-group"><label class="form-label">Danh mục *</label><input class="form-control" name="category" required value="THERAPY"></div>
              <div class="form-group"><label class="form-label">Học phí (VND)</label><input class="form-control" type="number" name="price" value="890000"></div>
            </div>
            <div class="form-group"><label class="form-label">Tóm tắt</label><textarea class="form-textarea" name="summary" style="min-height:68px;"></textarea></div>
            <button type="submit" class="btn btn-primary btn-sm">+ Tạo khóa học (DRAFT)</button>
          </form>
        </div>

        <div class="panel-card">
          <h3 class="mb-md">Tạo Mã kích hoạt khóa học (SRS 2.14)</h3>
          <form id="create-code-form">
            <div class="form-group">
              <label class="form-label">Chọn khóa học *</label>
              <select class="form-select" name="courseId" required>
                ${courses.map((c) => `<option value="${c.id}">${escapeHtml(c.code)} – ${escapeHtml(c.title)}</option>`).join('')}
              </select>
            </div>
            <div class="form-row">
              <div class="form-group"><label class="form-label">Mã tùy chỉnh (để trống tự sinh)</label><input class="form-control" name="code" placeholder="ZEN-GIFT-2026"></div>
              <div class="form-group"><label class="form-label">Số lượt dùng tối đa</label><input class="form-control" type="number" name="maxUses" value="10" min="1"></div>
            </div>
            <button type="submit" class="btn btn-primary btn-sm">+ Phát hành mã kích hoạt</button>
          </form>
        </div>
      </div>

      <h3 class="mb-sm">Danh sách Khóa học Online (${courses.length})</h3>
      <div class="table-wrap mb-lg">
        <table class="data-table">
          <thead><tr><th>Mã / Tên khóa</th><th>Danh mục</th><th>Học phí</th><th>Trạng thái</th><th>Đổi trạng thái</th></tr></thead>
          <tbody>
            ${courses.map((c) => `
              <tr>
                <td><code>${escapeHtml(c.code)}</code><br><strong>${escapeHtml(c.title)}</strong></td>
                <td>${escapeHtml(formatLabel(c.category))}</td>
                <td>${c.contactForPrice ? 'Liên hệ' : formatVnd(c.effectivePrice)}</td>
                <td>${statusBadge(c.status)}</td>
                <td>
                  <div class="flex gap-sm flex-wrap">
                    <button type="button" class="btn btn-outline btn-sm" data-course-st="${c.id}" data-st="PUBLISHED">Xuất bản</button>
                    <button type="button" class="btn btn-ghost btn-sm" data-course-st="${c.id}" data-st="DRAFT">Nháp</button>
                    <button type="button" class="btn btn-ghost btn-sm" data-course-st="${c.id}" data-st="DISCONTINUED">Ngừng bán</button>
                  </div>
                </td>
              </tr>
            `).join('')}
          </tbody>
        </table>
      </div>
    ` : ''}

    <div class="grid grid-2">
      <div>
        <h3 class="mb-sm">Mã kích hoạt (${codes.length})</h3>
        <div class="table-wrap">
          <table class="data-table">
            <thead><tr><th>Mã</th><th>Khóa học</th><th>Đã dùng</th><th>Trạng thái</th></tr></thead>
            <tbody>
              ${codes.map((ac) => `
                <tr>
                  <td><code>${escapeHtml(ac.code)}</code></td>
                  <td>${escapeHtml(ac.course?.title || '—')}</td>
                  <td>${ac.usedCount}/${ac.maxUses}</td>
                  <td>${ac.active ? '<span class="badge badge-success">Hoạt động</span>' : '<span class="badge badge-neutral">Ngưng</span>'}</td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      </div>

      <div>
        <h3 class="mb-sm">Quyền học đã cấp (${enrollments.length})</h3>
        <div class="table-wrap">
          <table class="data-table">
            <thead><tr><th>Học viên</th><th>Khóa học</th><th>Tiến độ</th><th>Trạng thái</th><th>Thao tác</th></tr></thead>
            <tbody>
              ${enrollments.map((e) => `
                <tr>
                  <td>${escapeHtml(e.studentEmail)}</td>
                  <td>${escapeHtml(e.courseTitle)}</td>
                  <td>${e.progressPercent}%</td>
                  <td>${statusBadge(e.status)}</td>
                  <td>
                    ${e.status === 'ACTIVE' ? `<button type="button" class="btn btn-danger btn-sm" data-revoke-enr="${e.id}">Thu hồi</button>` : '—'}
                  </td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  `;

  ws.querySelector('#create-course-form')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    try {
      await api.post('/api/admin/courses', {
        code: fd.get('code')?.trim(),
        slug: fd.get('slug')?.trim(),
        title: fd.get('title')?.trim(),
        category: fd.get('category')?.trim(),
        price: Number(fd.get('price') || 0),
        summary: fd.get('summary')?.trim() || null,
        accessType: 'LIFETIME',
        status: 'DRAFT'
      }, { auth: true });
      showToast('Đã tạo khóa học Online mới!', 'success');
      renderLmsTab(ws);
    } catch (err) { showToast(err.message, 'error'); }
  });

  ws.querySelector('#create-code-form')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    try {
      const res = await api.post('/api/admin/activation-codes', {
        courseId: Number(fd.get('courseId')),
        code: fd.get('code')?.trim() || null,
        maxUses: Number(fd.get('maxUses') || 1)
      }, { auth: true });
      showToast(`Đã tạo mã kích hoạt: ${res.data?.code}`, 'success');
      renderLmsTab(ws);
    } catch (err) { showToast(err.message, 'error'); }
  });

  ws.querySelectorAll('[data-course-st]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      try {
        await api.patch(`/api/admin/courses/${btn.dataset.courseSt}/status?status=${btn.dataset.st}`, null, { auth: true });
        showToast('Đã cập nhật trạng thái khóa học!', 'success');
        renderLmsTab(ws);
      } catch (err) { showToast(err.message, 'error'); }
    });
  });

  ws.querySelectorAll('[data-revoke-enr]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      const reason = prompt('Lý do thu hồi quyền học:', 'Thu hồi theo yêu cầu quản trị');
      if (!reason) return;
      try {
        await api.patch(`/api/admin/enrollments/${btn.dataset.revokeEnr}/revoke?reason=${encodeURIComponent(reason)}`, null, { auth: true });
        showToast('Đã thu hồi quyền học!', 'warning');
        renderLmsTab(ws);
      } catch (err) { showToast(err.message, 'error'); }
    });
  });
}

/* =========================================================================
   TAB 5: DIRECT CLASSES, SCHEDULES & PROMOTIONS (COURSE_MANAGER/ADMIN)
   ========================================================================= */
async function renderCatalogTab(ws) {
  const [clsRes, schedRes, promoRes, insRes] = await Promise.all([
    api.get('/api/admin/classes', { auth: true }),
    api.get('/api/admin/schedules', { auth: true }),
    api.get('/api/admin/promotions', { auth: true }),
    api.get('/api/admin/instructors', { auth: true })
  ]);
  const classes = clsRes.data || [];
  const schedules = schedRes.data || [];
  const promos = promoRes.data || [];
  const instructors = insRes.data || [];

  ws.innerHTML = `
    <div class="grid grid-2 mb-lg" style="align-items:start;">
      <div class="panel-card">
        <h3 class="mb-md">Tạo Lớp trực tiếp mới</h3>
        <form id="create-class-form">
          <div class="form-row">
            <div class="form-group"><label class="form-label">Mã lớp *</label><input class="form-control" name="code" required placeholder="CLS-YIN-09"></div>
            <div class="form-group"><label class="form-label">Loại hình *</label><input class="form-control" name="category" required value="HATHA"></div>
          </div>
          <div class="form-group"><label class="form-label">Tên lớp *</label><input class="form-control" name="name" required placeholder="Hatha Yoga Buổi Sáng"></div>
          <div class="form-row">
            <div class="form-group"><label class="form-label">Trình độ *</label><select class="form-select" name="level"><option>Cơ bản</option><option>Trung cấp</option><option>Nâng cao</option></select></div>
            <div class="form-group"><label class="form-label">Huấn luyện viên</label>
              <select class="form-select" name="instructorId">
                ${instructors.map((i) => `<option value="${i.id}">${escapeHtml(i.fullName)}</option>`).join('')}
              </select>
            </div>
          </div>
          <div class="form-row">
            <div class="form-group"><label class="form-label">Học phí (VND)</label><input class="form-control" type="number" name="fee" value="1500000"></div>
            <div class="form-group"><label class="form-label">Trạng thái</label><select class="form-select" name="publishStatus"><option value="PUBLISHED">PUBLISHED</option><option value="DRAFT">DRAFT</option></select></div>
          </div>
          <button type="submit" class="btn btn-primary btn-sm">+ Thêm lớp trực tiếp</button>
        </form>
      </div>

      <div class="panel-card">
        <h3 class="mb-md">Tạo Mã khuyến mãi / Voucher mới</h3>
        <form id="create-promo-form">
          <div class="form-row">
            <div class="form-group"><label class="form-label">Mã Voucher *</label><input class="form-control" name="code" required placeholder="ZEN20"></div>
            <div class="form-group"><label class="form-label">Loại giảm</label><select class="form-select" name="discountType"><option value="PERCENT">Phần trăm (%)</option><option value="FIXED">Số tiền cố định (VND)</option></select></div>
          </div>
          <div class="form-group"><label class="form-label">Tiêu đề ưu đãi *</label><input class="form-control" name="title" required placeholder="Giảm 20% học phí khóa Online"></div>
          <div class="form-row">
            <div class="form-group"><label class="form-label">Giá trị giảm *</label><input class="form-control" type="number" name="discountValue" required value="15"></div>
            <div class="form-group"><label class="form-label">Hạn sử dụng *</label><input class="form-control" type="date" name="validUntil" required value="2027-12-31"></div>
          </div>
          <button type="submit" class="btn btn-primary btn-sm">+ Tạo mã khuyến mãi</button>
        </form>
      </div>
    </div>

    <h3 class="mb-sm">Lớp trực tiếp (${classes.length})</h3>
    <div class="table-wrap mb-lg">
      <table class="data-table">
        <thead><tr><th>Mã / Tên lớp</th><th>Loại / Trình độ</th><th>HLV</th><th>Học phí</th><th>Trạng thái</th><th>Thao tác</th></tr></thead>
        <tbody>
          ${classes.map((c) => `
            <tr>
              <td><code>${escapeHtml(c.code)}</code> <strong>${escapeHtml(c.name)}</strong></td>
              <td>${escapeHtml(formatLabel(c.category))} • ${escapeHtml(formatLabel(c.level))}</td>
              <td>${escapeHtml(c.instructorName || '—')}</td>
              <td>${c.contactForPrice ? 'Liên hệ' : formatVnd(c.fee)}</td>
              <td>${statusBadge(c.publishStatus)}</td>
              <td>${c.acceptingEnrollment ? `<button type="button" class="btn btn-outline btn-sm" data-close-cls="${c.id}">Ngừng tuyển sinh</button>` : '—'}</td>
            </tr>
          `).join('')}
        </tbody>
      </table>
    </div>

    <div class="grid grid-2">
      <div>
        <h3 class="mb-sm">Lịch khai giảng (${schedules.length})</h3>
        <div class="table-wrap">
          <table class="data-table">
            <thead><tr><th>Ngày & Giờ</th><th>Lớp</th><th>Sĩ số</th><th>Trạng thái</th></tr></thead>
            <tbody>
              ${schedules.slice(0, 12).map((s) => `
                <tr>
                  <td>${formatDate(s.scheduleDate)}<br><span class="text-xs text-muted">${s.startTime?.slice(0, 5)}–${s.endTime?.slice(0, 5)}</span></td>
                  <td>${escapeHtml(s.className)}</td>
                  <td>${s.enrolledCount}/${s.capacity}</td>
                  <td>${statusBadge(s.status)}</td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      </div>

      <div>
        <h3 class="mb-sm">Mã khuyến mãi (${promos.length})</h3>
        <div class="table-wrap">
          <table class="data-table">
            <thead><tr><th>Mã</th><th>Giá trị</th><th>Hạn</th><th>Trạng thái</th><th>Thao tác</th></tr></thead>
            <tbody>
              ${promos.map((p) => `
                <tr>
                  <td><code>${escapeHtml(p.code)}</code><br><span class="text-xs text-muted">${escapeHtml(p.title)}</span></td>
                  <td>${p.discountType === 'PERCENT' ? `${p.discountValue}%` : formatVnd(p.discountValue)}</td>
                  <td class="text-xs">${formatDate(p.validUntil)}</td>
                  <td>${p.active ? '<span class="badge badge-success">Đang chạy</span>' : '<span class="badge badge-neutral">Tạm ngưng</span>'}</td>
                  <td>${p.active ? `<button type="button" class="btn btn-outline btn-sm" data-off-promo="${p.id}">Ngưng</button>` : '—'}</td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  `;

  ws.querySelector('#create-class-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    try {
      await api.post('/api/admin/classes', {
        code: fd.get('code')?.trim(),
        name: fd.get('name')?.trim(),
        category: fd.get('category')?.trim(),
        level: fd.get('level'),
        instructorId: Number(fd.get('instructorId')) || null,
        fee: Number(fd.get('fee') || 0),
        durationMinutes: 60,
        learningFormat: 'Tại phòng tập',
        publishStatus: fd.get('publishStatus')
      }, { auth: true });
      showToast('Đã tạo lớp trực tiếp mới!', 'success');
      renderCatalogTab(ws);
    } catch (err) { showToast(err.message, 'error'); }
  });

  ws.querySelector('#create-promo-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    try {
      await api.post('/api/admin/promotions', {
        code: fd.get('code')?.trim().toUpperCase(),
        title: fd.get('title')?.trim(),
        discountType: fd.get('discountType'),
        discountValue: Number(fd.get('discountValue')),
        validFrom: new Date().toISOString().slice(0, 10),
        validUntil: fd.get('validUntil'),
        active: true
      }, { auth: true });
      showToast('Đã tạo mã khuyến mãi mới!', 'success');
      renderCatalogTab(ws);
    } catch (err) { showToast(err.message, 'error'); }
  });

  ws.querySelectorAll('[data-close-cls]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      try {
        await api.delete(`/api/admin/classes/${btn.dataset.closeCls}`, { auth: true });
        showToast('Đã chuyển lớp sang ngừng tuyển sinh', 'warning');
        renderCatalogTab(ws);
      } catch (err) { showToast(err.message, 'error'); }
    });
  });

  ws.querySelectorAll('[data-off-promo]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      try {
        await api.delete(`/api/admin/promotions/${btn.dataset.offPromo}`, { auth: true });
        showToast('Đã tạm ngưng mã khuyến mãi', 'warning');
        renderCatalogTab(ws);
      } catch (err) { showToast(err.message, 'error'); }
    });
  });
}

/* =========================================================================
   TAB 6: CONTENT EDITOR — CMS & BLOG/VIDEO (SRS 2.17)
   ========================================================================= */
async function renderCmsTab(ws) {
  const canManageSiteContents = hasRole('CONTENT_EDITOR', 'ADMIN');
  const [siteRes, postRes] = await Promise.all([
    canManageSiteContents ? api.get('/api/admin/site-contents', { auth: true }) : Promise.resolve({ data: [] }),
    api.get('/api/admin/posts', { auth: true })
  ]);
  const contents = siteRes.data || [];
  const posts = postRes.data || [];

  ws.innerHTML = `
    <div class="panel-card mb-lg">
      <h3 class="mb-sm">Đăng bài viết Blog & Tải lên Ảnh / Video (HLV, Nhân viên & Admin)</h3>
      <p class="text-sm text-muted mb-md">Hỗ trợ tải trực tiếp tệp Ảnh bìa (JPG/PNG/WebP ≤ 10MB) và tệp Video bài tập (MP4/WebM ≤ 100MB) hoặc dán liên kết YouTube.</p>
      <form id="create-post-form">
        <div class="form-row">
          <div class="form-group"><label class="form-label">Tiêu đề *</label><input class="form-control" name="title" id="post-title-input" required placeholder="5 tư thế Yoga giảm đau vai gáy"></div>
          <div class="form-group"><label class="form-label">Slug *</label><input class="form-control" name="slug" id="post-slug-input" required placeholder="5-tu-the-yoga-giam-dau-vai-gay"></div>
        </div>
        <div class="form-row">
          <div class="form-group"><label class="form-label">Chuyên mục *</label>
            <select class="form-select" name="category">
              <option value="VIDEO_PUBLIC">Video công khai (Blog & Video)</option>
              <option value="BLOG_YOGA">Blog Yoga</option>
              <option value="NGHE_THUAT_SONG">Nghệ thuật sống</option>
              <option value="SUC_KHOE_CONG_DONG">Sức khỏe cộng đồng</option>
              <option value="NEWS">Tin tức & Sự kiện</option>
            </select>
          </div>
          <div class="form-group"><label class="form-label">Trạng thái</label>
            <select class="form-select" name="status"><option value="PUBLISHED">PUBLISHED (Xuất bản ngay)</option><option value="DRAFT">DRAFT (Lưu nháp)</option></select>
          </div>
        </div>

        <div class="form-row">
          <div class="form-group">
            <label class="form-label">🖼️ Tải file Ảnh bìa (hoặc nhập URL)</label>
            <input type="file" id="upload-thumb-file" accept="image/*" class="form-control mb-sm">
            <input class="form-control" name="thumbnailUrl" id="post-thumb-url" placeholder="/uploads/images/... hoặc https://...">
            <div id="thumb-preview" class="mt-sm"></div>
          </div>
          <div class="form-group">
            <label class="form-label">🎬 Tải file Video MP4/WebM (hoặc nhập link YouTube)</label>
            <input type="file" id="upload-video-file" accept="video/mp4,video/webm,video/ogg,video/quicktime" class="form-control mb-sm">
            <input class="form-control" name="videoUrl" id="post-video-url" placeholder="/uploads/videos/... hoặc https://youtube.com/...">
            <div id="video-preview" class="mt-sm"></div>
          </div>
        </div>

        <div class="form-group"><label class="form-label">Tóm tắt ngắn</label><input class="form-control" name="summary" placeholder="Mô tả ngắn hiển thị ngoài thẻ Blog & Video"></div>
        <div class="form-group"><label class="form-label">Nội dung chi tiết *</label><textarea class="form-textarea" name="content" required placeholder="Hướng dẫn chi tiết các bước thực hiện và lưu ý hơi thở..."></textarea></div>
        <button type="submit" class="btn btn-primary btn-sm">+ Lưu & Xuất bản bài Blog / Video</button>
      </form>
    </div>

    <div class="grid ${canManageSiteContents ? 'grid-2' : ''}">
      ${canManageSiteContents ? `
      <div>
        <h3 class="mb-sm">Nội dung trang CMS (${contents.length})</h3>
        <div class="table-wrap">
          <table class="data-table">
            <thead><tr><th>Key / Tiêu đề</th><th>Loại</th><th>Trạng thái</th><th>Đổi trạng thái</th></tr></thead>
            <tbody>
              ${contents.map((c) => `
                <tr>
                  <td><code>${escapeHtml(c.pageKey)}</code><br><strong>${escapeHtml(c.title)}</strong></td>
                  <td class="text-xs">${escapeHtml(formatLabel(c.sectionType))}</td>
                  <td>${statusBadge(c.status)}</td>
                  <td>
                    <button type="button" class="btn btn-outline btn-sm" data-cms-st="${c.id}" data-st="${c.status === 'PUBLISHED' ? 'HIDDEN' : 'PUBLISHED'}">
                      ${c.status === 'PUBLISHED' ? 'Ẩn' : 'Xuất bản'}
                    </button>
                  </td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      </div>
      ` : ''}

      <div>
        <h3 class="mb-sm">Bài viết Blog & Video (${posts.length})</h3>
        <div class="table-wrap">
          <table class="data-table">
            <thead><tr><th>Tiêu đề</th><th>Chuyên mục / Media</th><th>Trạng thái</th><th>Đổi trạng thái</th></tr></thead>
            <tbody>
              ${posts.map((p) => `
                <tr>
                  <td><strong>${escapeHtml(p.title)}</strong><br><span class="text-xs text-muted">✍️ ${escapeHtml(p.authorName)} • v${p.version}</span></td>
                  <td class="text-xs">${escapeHtml(formatLabel(p.category))}${p.videoUrl ? '<br><span class="badge badge-warning">▶ Có Video</span>' : ''}</td>
                  <td>${statusBadge(p.status)}</td>
                  <td>
                    <button type="button" class="btn btn-outline btn-sm" data-post-st="${p.id}" data-st="${p.status === 'PUBLISHED' ? 'HIDDEN' : 'PUBLISHED'}">
                      ${p.status === 'PUBLISHED' ? 'Ẩn' : 'Xuất bản'}
                    </button>
                  </td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  `;

  // Auto-generate slug from Vietnamese title
  ws.querySelector('#post-title-input').addEventListener('blur', (e) => {
    const slugEl = ws.querySelector('#post-slug-input');
    if (slugEl.value.trim()) return;
    slugEl.value = e.target.value
      .normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/đ/gi, 'd')
      .toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '');
  });

  // Upload Thumbnail Image file
  ws.querySelector('#upload-thumb-file').addEventListener('change', async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const prev = ws.querySelector('#thumb-preview');
    prev.innerHTML = `<span class="text-xs text-muted">Đang tải ảnh lên máy chủ...</span>`;
    try {
      const fd = new FormData();
      fd.append('file', file);
      const res = await api.post('/api/media/upload', fd, { auth: true });
      const url = res.data.url;
      ws.querySelector('#post-thumb-url').value = url;
      prev.innerHTML = `<img src="${escapeHtml(resolveMediaUrl(url))}" style="max-height:110px;border-radius:10px;border:1px solid var(--color-border);" alt="Preview">`;
      showToast('Tải ảnh bìa thành công!', 'success');
    } catch (err) {
      prev.innerHTML = `<span class="text-xs" style="color:var(--color-danger);">${escapeHtml(err.message)}</span>`;
      showToast(err.message, 'error');
    }
  });

  // Upload Video file
  ws.querySelector('#upload-video-file').addEventListener('change', async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const prev = ws.querySelector('#video-preview');
    prev.innerHTML = `<span class="text-xs text-muted">Đang tải video (${(file.size / (1024 * 1024)).toFixed(1)} MB) lên máy chủ...</span>`;
    try {
      const fd = new FormData();
      fd.append('file', file);
      const res = await api.post('/api/media/upload', fd, { auth: true });
      const url = res.data.url;
      ws.querySelector('#post-video-url').value = url;
      prev.innerHTML = `<video controls preload="metadata" src="${escapeHtml(resolveMediaUrl(url))}" style="width:100%;max-height:160px;border-radius:10px;background:#000;"></video>`;
      showToast('Tải tệp video thành công!', 'success');
    } catch (err) {
      prev.innerHTML = `<span class="text-xs" style="color:var(--color-danger);">${escapeHtml(err.message)}</span>`;
      showToast(err.message, 'error');
    }
  });

  ws.querySelector('#create-post-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    try {
      await api.post('/api/admin/posts', {
        title: fd.get('title')?.trim(),
        slug: fd.get('slug')?.trim(),
        category: fd.get('category'),
        status: fd.get('status'),
        summary: fd.get('summary')?.trim() || null,
        thumbnailUrl: fd.get('thumbnailUrl')?.trim() || null,
        videoUrl: fd.get('videoUrl')?.trim() || null,
        content: fd.get('content')?.trim(),
        authorName: getUser()?.fullName || 'Ban Biên Tập ZenflowYOGA'
      }, { auth: true });
      showToast('Đã đăng bài viết Blog / Video thành công!', 'success');
      renderCmsTab(ws);
    } catch (err) { showToast(err.message, 'error'); }
  });

  ws.querySelectorAll('[data-cms-st]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      try {
        await api.patch(`/api/admin/site-contents/${btn.dataset.cmsSt}/status?status=${btn.dataset.st}`, null, { auth: true });
        showToast('Đã cập nhật trạng thái trang CMS', 'success');
        renderCmsTab(ws);
      } catch (err) { showToast(err.message, 'error'); }
    });
  });

  ws.querySelectorAll('[data-post-st]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      try {
        await api.patch(`/api/admin/posts/${btn.dataset.postSt}/status?status=${btn.dataset.st}`, null, { auth: true });
        showToast('Đã cập nhật trạng thái bài viết', 'success');
        renderCmsTab(ws);
      } catch (err) { showToast(err.message, 'error'); }
    });
  });
}

/* =========================================================================
   TAB 7: ADMIN — USERS, 7 SRS ROLES & AUDIT LOGS (SRS 1.3.27)
   ========================================================================= */
async function renderSystemTab(ws) {
  const [usersRes, auditRes] = await Promise.all([
    api.get('/api/admin/users', { auth: true }),
    api.get('/api/admin/audit-logs', { auth: true })
  ]);
  const users = usersRes.data || [];
  const logs = auditRes.data || [];
  const allRoles = Object.keys(ROLE_LABELS);

  ws.innerHTML = `
    <div class="panel-card mb-lg">
      <h3 class="mb-md">Tạo tài khoản mới theo 7 vai trò SRS</h3>
      <form id="create-user-form">
        <div class="form-row">
          <div class="form-group"><label class="form-label">Họ và tên *</label><input class="form-control" name="fullName" required placeholder="Trần Văn B"></div>
          <div class="form-group"><label class="form-label">Email *</label><input class="form-control" type="email" name="email" required placeholder="nhanvien@zenflow.vn"></div>
        </div>
        <div class="form-row">
          <div class="form-group"><label class="form-label">Số điện thoại</label><input class="form-control" name="phone" placeholder="0909 000 111"></div>
          <div class="form-group"><label class="form-label">Mật khẩu khởi tạo</label><input class="form-control" type="password" name="password" placeholder="Tối thiểu 6 ký tự"></div>
        </div>
        <div class="form-group">
          <label class="form-label">Vai trò SRS *</label>
          <select class="form-select" name="role">
            ${allRoles.map((r) => `<option value="${r}">${r} – ${escapeHtml(ROLE_LABELS[r])}</option>`).join('')}
          </select>
        </div>
        <button type="submit" class="btn btn-primary btn-sm">+ Tạo tài khoản</button>
      </form>
    </div>

    <h3 class="mb-sm">Quản trị Tài khoản & Phân quyền 7 Vai trò (${users.length})</h3>
    <div class="table-wrap mb-lg">
      <table class="data-table">
        <thead><tr><th>Họ tên</th><th>Email / SĐT</th><th>Vai trò (Role)</th><th>Trạng thái</th><th>Thao tác</th></tr></thead>
        <tbody>
          ${users.map((u) => `
            <tr>
              <td><strong>${escapeHtml(u.fullName)}</strong></td>
              <td>${escapeHtml(u.email)}<br><span class="text-xs text-muted">${escapeHtml(u.phone || '—')}</span></td>
              <td>
                <select class="form-select" style="padding:6px 10px;font-size:0.82rem;min-width:170px;" data-user-role="${u.id}">
                  ${allRoles.map((r) => `<option value="${r}" ${u.role === r ? 'selected' : ''}>${r} (${ROLE_LABELS[r]})</option>`).join('')}
                </select>
              </td>
              <td>${statusBadge(u.status)}</td>
              <td>
                <div class="flex gap-sm">
                  <button type="button" class="btn btn-outline btn-sm" data-save-role="${u.id}">Đổi quyền</button>
                  <button type="button" class="btn ${u.status === 'ACTIVE' ? 'btn-danger' : 'btn-primary'} btn-sm" data-toggle-lock="${u.id}" data-next-st="${u.status === 'ACTIVE' ? 'LOCKED' : 'ACTIVE'}">
                    ${u.status === 'ACTIVE' ? 'Khóa TK' : 'Mở khóa'}
                  </button>
                </div>
              </td>
            </tr>
          `).join('')}
        </tbody>
      </table>
    </div>

    <h3 class="mb-sm">Nhật ký Thao tác Hệ thống – Audit Logs (${logs.length})</h3>
    <div class="table-wrap">
      <table class="data-table">
        <thead><tr><th>Thời gian</th><th>Người thực hiện</th><th>Hành động</th><th>Đối tượng</th><th>Tóm tắt</th></tr></thead>
        <tbody>
          ${logs.slice(0, 30).map((log) => `
            <tr>
              <td class="text-xs">${formatDateTime(log.createdAt)}</td>
              <td class="text-xs"><strong>${escapeHtml(log.actorEmail || 'System')}</strong><br><span class="text-muted">${escapeHtml(log.actorRole || '')}</span></td>
              <td><code>${escapeHtml(log.action)}</code></td>
              <td class="text-xs">${escapeHtml(log.entityType)} #${escapeHtml(log.entityId || '')}</td>
              <td class="text-xs">${escapeHtml(log.summary || '')}</td>
            </tr>
          `).join('')}
        </tbody>
      </table>
    </div>
  `;

  ws.querySelector('#create-user-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    try {
      await api.post('/api/admin/users', {
        fullName: fd.get('fullName')?.trim(),
        email: fd.get('email')?.trim(),
        phone: fd.get('phone')?.trim() || null,
        password: fd.get('password') || null,
        role: fd.get('role')
      }, { auth: true });
      showToast('Đã tạo tài khoản thành công!', 'success');
      renderSystemTab(ws);
    } catch (err) { showToast(err.message, 'error'); }
  });

  ws.querySelectorAll('[data-save-role]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      const id = btn.dataset.saveRole;
      const role = ws.querySelector(`[data-user-role="${id}"]`).value;
      try {
        await api.patch(`/api/admin/users/${id}`, { role }, { auth: true });
        showToast('Đã cập nhật vai trò người dùng!', 'success');
        renderSystemTab(ws);
      } catch (err) { showToast(err.message, 'error'); }
    });
  });

  ws.querySelectorAll('[data-toggle-lock]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      try {
        await api.patch(`/api/admin/users/${btn.dataset.toggleLock}`, { status: btn.dataset.nextSt }, { auth: true });
        showToast('Đã cập nhật trạng thái tài khoản!', 'success');
        renderSystemTab(ws);
      } catch (err) { showToast(err.message, 'error'); }
    });
  });
}

/* =========================================================================
   TAB 8: AI CHATBOT ANALYTICS, SESSIONS (CUSTOMER/ADMIN) & FAQ KB
   ========================================================================= */
async function renderChatbotTab(ws, modeFilter = '', statusFilter = '', keyword = '') {
  const params = new URLSearchParams();
  if (modeFilter) params.set('assistantMode', modeFilter);
  if (statusFilter) params.set('status', statusFilter);
  if (keyword) params.set('keyword', keyword);
  const qs = params.toString() ? `?${params.toString()}` : '';

  const [statsRes, sessionsRes, faqsRes] = await Promise.all([
    api.get('/api/admin/chatbot/stats', { auth: true }),
    api.get(`/api/admin/chatbot/sessions${qs}`, { auth: true }),
    api.get('/api/admin/chatbot/faqs', { auth: true })
  ]);

  const stats = statsRes.data || {};
  const sessions = sessionsRes.data || [];
  const faqs = faqsRes.data || [];
  const canDeleteFaq = hasRole('ADMIN', 'CONTENT_EDITOR');

  ws.innerHTML = `
    <div class="flex-between flex-wrap gap-md mb-md">
      <div>
        <h2 class="mb-0">Quản trị Chatbot AI & Kho tri thức FAQ</h2>
        <p class="text-sm text-muted mb-0">
          Chế độ Hybrid: ${stats.geminiConfigured ? '<strong>Gemini AI đang kích hoạt</strong> + DB Fallback' : '<strong>DB Knowledge Engine</strong> (chưa cấu hình GEMINI_API_KEY)'} • Tách biệt quyền Khách hàng & Admin Copilot.
        </p>
      </div>
      <button type="button" class="btn btn-outline btn-sm" id="cb-export-csv">⬇ Xuất lịch sử CSV</button>
    </div>

    <div class="grid grid-4 mb-lg">
      <div class="stat-card">
        <div class="stat-label">Tổng phiên hội thoại</div>
        <div class="stat-value">${stats.totalSessions || 0}</div>
        <div class="stat-sub">Khách: ${stats.customerSessions || 0} • Quản trị: ${stats.adminSessions || 0}</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">Tổng tin nhắn</div>
        <div class="stat-value">${stats.totalMessages || 0}</div>
        <div class="stat-sub">Gemini: ${stats.geminiReplies || 0} • DB Engine: ${stats.fallbackReplies || 0}</div>
      </div>
      <div class="stat-card" style="border-top:4px solid var(--color-success);">
        <div class="stat-label">Lead thu từ Chatbot</div>
        <div class="stat-value" style="color:var(--color-success);">${stats.leadsCaptured || 0}</div>
        <div class="stat-sub">Tự động chuyển sang tab Lead</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">Kho tri thức FAQ</div>
        <div class="stat-value">${stats.activeFaqs || 0} / ${faqs.length}</div>
        <div class="stat-sub">Mục đang kích hoạt</div>
      </div>
    </div>

    <div class="card card-body mb-lg">
      <div class="flex-between flex-wrap gap-sm mb-md">
        <h3 class="mb-0">Lịch sử Phiên hội thoại</h3>
        <div class="flex flex-wrap gap-sm">
          <select id="cb-mode-filter" class="form-select" style="width:auto;">
            <option value="">Tất cả chế độ</option>
            <option value="CUSTOMER" ${modeFilter === 'CUSTOMER' ? 'selected' : ''}>Khách hàng (CUSTOMER)</option>
            <option value="ADMIN" ${modeFilter === 'ADMIN' ? 'selected' : ''}>Quản trị (ADMIN)</option>
          </select>
          <select id="cb-status-filter" class="form-select" style="width:auto;">
            <option value="">Tất cả trạng thái</option>
            <option value="OPEN" ${statusFilter === 'OPEN' ? 'selected' : ''}>Đang mở</option>
            <option value="LEAD_CAPTURED" ${statusFilter === 'LEAD_CAPTURED' ? 'selected' : ''}>Đã thu Lead</option>
          </select>
          <input id="cb-kw-filter" class="form-control" style="width:200px;" placeholder="Tìm tên, SĐT, nội dung..." value="${escapeHtml(keyword)}">
          <button type="button" class="btn btn-primary btn-sm" id="cb-filter-btn">Lọc</button>
        </div>
      </div>

      ${!sessions.length ? `<div class="empty-state">Chưa có phiên hội thoại nào phù hợp bộ lọc.</div>` : `
        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr><th>ID</th><th>Chế độ AI</th><th>Người dùng / Khách</th><th>Trạng thái</th><th>Số tin</th><th>Tin nhắn gần nhất</th><th>Cập nhật</th><th>Thao tác</th></tr>
            </thead>
            <tbody>
              ${sessions.map((s) => `
                <tr>
                  <td>#${s.id}</td>
                  <td>${statusBadge(s.assistantMode)}<div class="text-xs text-muted">${escapeHtml(s.actorRole || 'GUEST')}</div></td>
                  <td><strong>${escapeHtml(s.visitorName || 'Khách vãng lai')}</strong><div class="text-xs text-muted">${escapeHtml(s.visitorContact || s.sessionToken?.slice(0, 8) || '')}</div></td>
                  <td>${statusBadge(s.status)}${s.leadId ? `<div class="text-xs text-muted">Lead #${s.leadId}</div>` : ''}</td>
                  <td>${s.messageCount || 0}</td>
                  <td class="text-xs" style="max-width:260px;">${escapeHtml(s.lastMessagePreview || '—')}</td>
                  <td class="text-xs">${formatDateTime(s.lastMessageAt)}</td>
                  <td><button type="button" class="btn btn-outline btn-sm" data-view-session="${s.id}">Xem chat</button></td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      `}
    </div>

    <div class="card card-body">
      <h3 class="mb-sm">Quản lý Kho tri thức FAQ (${faqs.length})</h3>
      <form id="cb-faq-form" class="mb-lg" style="background:var(--color-surface-alt);padding:16px;border-radius:12px;">
        <input type="hidden" name="id" value="">
        <div class="form-row">
          <div class="form-group">
            <label class="form-label">Danh mục *</label>
            <select class="form-select" name="category" required>
              <option value="GENERAL">Chung (GENERAL)</option>
              <option value="CLASSES">Lớp trực tiếp (CLASSES)</option>
              <option value="COURSES">Khóa Online (COURSES)</option>
              <option value="PAYMENT">Thanh toán (PAYMENT)</option>
              <option value="POLICY">Chính sách (POLICY)</option>
              <option value="SCHEDULE">Lịch tập (SCHEDULE)</option>
            </select>
          </div>
          <div class="form-group">
            <label class="form-label">Độ ưu tiên (số nhỏ ưu tiên cao)</label>
            <input type="number" class="form-control" name="priority" value="10" min="1">
          </div>
        </div>
        <div class="form-group">
          <label class="form-label">Câu hỏi mẫu *</label>
          <input class="form-control" name="question" required placeholder="VD: Khóa học Online có xem lại được không?">
        </div>
        <div class="form-group">
          <label class="form-label">Từ khóa khớp (cách nhau dấu phẩy)</label>
          <input class="form-control" name="keywords" placeholder="VD: xem lai, thoi han, tron doi, video">
        </div>
        <div class="form-group">
          <label class="form-label">Câu trả lời chuẩn *</label>
          <textarea class="form-textarea" name="answer" required placeholder="Nhập nội dung trả lời chính xác cho Chatbot..."></textarea>
        </div>
        <div class="form-row">
          <div class="form-group">
            <label class="form-label">Nhãn nút hành động (tùy chọn)</label>
            <input class="form-control" name="actionLabel" placeholder="VD: Xem Khóa Online">
          </div>
          <div class="form-group">
            <label class="form-label">Đường dẫn (tùy chọn)</label>
            <input class="form-control" name="actionUrl" placeholder="VD: courses.html">
          </div>
        </div>
        <div class="flex-between flex-wrap gap-sm">
          <label class="flex gap-sm" style="align-items:center;font-size:0.86rem;">
            <input type="checkbox" name="active" checked> Kích hoạt FAQ này
          </label>
          <div class="flex gap-sm">
            <button type="button" class="btn btn-outline btn-sm hidden" id="cb-faq-cancel-edit">Hủy sửa</button>
            <button type="submit" class="btn btn-primary btn-sm" id="cb-faq-submit-btn">+ Thêm FAQ</button>
          </div>
        </div>
      </form>

      <div class="table-wrap">
        <table class="data-table">
          <thead><tr><th>Ưu tiên</th><th>Danh mục</th><th>Câu hỏi & Từ khóa</th><th>Trạng thái</th><th>Thao tác</th></tr></thead>
          <tbody>
            ${faqs.map((f) => `
              <tr>
                <td>${f.priority}</td>
                <td><span class="badge badge-neutral">${escapeHtml(f.category)}</span></td>
                <td>
                  <strong>${escapeHtml(f.question)}</strong>
                  <div class="text-xs text-muted">Từ khóa: ${escapeHtml(f.keywords || '—')}</div>
                  <div class="text-xs" style="margin-top:4px;white-space:pre-line;">${escapeHtml(f.answer)}</div>
                </td>
                <td>${statusBadge(f.active ? 'ACTIVE' : 'HIDDEN')}</td>
                <td>
                  <div class="flex gap-sm">
                    <button type="button" class="btn btn-outline btn-sm" data-edit-faq="${f.id}">Sửa</button>
                    ${canDeleteFaq ? `<button type="button" class="btn btn-danger btn-sm" data-del-faq="${f.id}">Xóa</button>` : ''}
                  </div>
                </td>
              </tr>
            `).join('')}
          </tbody>
        </table>
      </div>
    </div>
  `;

  ws.querySelector('#cb-filter-btn').addEventListener('click', () => {
    renderChatbotTab(
      ws,
      ws.querySelector('#cb-mode-filter').value,
      ws.querySelector('#cb-status-filter').value,
      ws.querySelector('#cb-kw-filter').value.trim()
    );
  });

  ws.querySelector('#cb-export-csv').addEventListener('click', () => {
    exportToCsv(
      'zenflow-chatbot-sessions.csv',
      ['ID', 'Mode', 'Role', 'Visitor', 'Contact', 'Status', 'LeadID', 'Messages', 'LastMessage', 'LastMessageAt'],
      sessions.map((s) => [s.id, s.assistantMode, s.actorRole, s.visitorName || 'Guest', s.visitorContact || '', s.status, s.leadId || '', s.messageCount, s.lastMessagePreview || '', s.lastMessageAt])
    );
    showToast('Đã xuất lịch sử Chatbot CSV!', 'success');
  });

  ws.querySelectorAll('[data-view-session]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      try {
        const res = await api.get(`/api/admin/chatbot/sessions/${btn.dataset.viewSession}`, { auth: true });
        openSessionTranscriptModal(res.data);
      } catch (err) {
        showToast(err.message, 'error');
      }
    });
  });

  const faqForm = ws.querySelector('#cb-faq-form');
  const cancelBtn = ws.querySelector('#cb-faq-cancel-edit');
  const submitBtn = ws.querySelector('#cb-faq-submit-btn');

  ws.querySelectorAll('[data-edit-faq]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const target = faqs.find((x) => String(x.id) === btn.dataset.editFaq);
      if (!target) return;
      faqForm.querySelector('[name="id"]').value = target.id;
      faqForm.querySelector('[name="category"]').value = target.category;
      faqForm.querySelector('[name="priority"]').value = target.priority ?? 10;
      faqForm.querySelector('[name="question"]').value = target.question;
      faqForm.querySelector('[name="keywords"]').value = target.keywords || '';
      faqForm.querySelector('[name="answer"]').value = target.answer;
      faqForm.querySelector('[name="actionLabel"]').value = target.actionLabel || '';
      faqForm.querySelector('[name="actionUrl"]').value = target.actionUrl || '';
      faqForm.querySelector('[name="active"]').checked = Boolean(target.active);
      submitBtn.textContent = 'Lưu cập nhật FAQ';
      cancelBtn.classList.remove('hidden');
      faqForm.scrollIntoView({ behavior: 'smooth', block: 'center' });
    });
  });

  cancelBtn.addEventListener('click', () => {
    faqForm.reset();
    faqForm.querySelector('[name="id"]').value = '';
    submitBtn.textContent = '+ Thêm FAQ';
    cancelBtn.classList.add('hidden');
  });

  faqForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    const fd = new FormData(faqForm);
    const id = fd.get('id');
    const payload = {
      category: fd.get('category'),
      priority: Number(fd.get('priority') || 10),
      question: fd.get('question')?.trim(),
      keywords: fd.get('keywords')?.trim() || '',
      answer: fd.get('answer')?.trim(),
      actionLabel: fd.get('actionLabel')?.trim() || null,
      actionUrl: fd.get('actionUrl')?.trim() || null,
      active: faqForm.querySelector('[name="active"]').checked
    };
    try {
      if (id) {
        await api.put(`/api/admin/chatbot/faqs/${id}`, payload, { auth: true });
        showToast('Đã cập nhật FAQ thành công!', 'success');
      } else {
        await api.post('/api/admin/chatbot/faqs', payload, { auth: true });
        showToast('Đã thêm FAQ mới thành công!', 'success');
      }
      renderChatbotTab(ws, modeFilter, statusFilter, keyword);
    } catch (err) {
      showToast(err.message, 'error');
    }
  });

  ws.querySelectorAll('[data-del-faq]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      if (!confirm('Bạn chắc chắn muốn xóa mục FAQ này?')) return;
      try {
        await api.delete(`/api/admin/chatbot/faqs/${btn.dataset.delFaq}`, { auth: true });
        showToast('Đã xóa FAQ!', 'success');
        renderChatbotTab(ws, modeFilter, statusFilter, keyword);
      } catch (err) {
        showToast(err.message, 'error');
      }
    });
  });
}

function openSessionTranscriptModal(detail) {
  document.getElementById('cb-session-modal')?.remove();
  const backdrop = document.createElement('div');
  backdrop.id = 'cb-session-modal';
  backdrop.className = 'modal-backdrop';
  backdrop.innerHTML = `
    <div class="modal-box" style="max-width:680px;">
      <div class="modal-header">
        <div>
          <h3 class="mb-0">Chi tiết Hội thoại #${detail.id} ${statusBadge(detail.assistantMode)}</h3>
          <p class="text-xs text-muted mb-0">${escapeHtml(detail.visitorName || 'Khách vãng lai')} (${escapeHtml(detail.actorRole || 'GUEST')}) • ${detail.messageCount || 0} tin nhắn</p>
        </div>
        <button type="button" class="modal-close" id="cb-modal-close">×</button>
      </div>
      <div style="max-height:60vh;overflow-y:auto;display:flex;flex-direction:column;gap:10px;padding:8px 0;">
        ${(detail.messages || []).map((m) => `
          <div style="padding:10px 12px;border-radius:10px;background:${m.sender === 'USER' ? 'var(--color-primary-soft)' : 'var(--color-surface-alt)'};">
            <div class="flex-between text-xs text-muted mb-xs">
              <strong>${m.sender === 'USER' ? '👤 Người dùng' : '🤖 Chatbot'}</strong>
              <span>${m.intent ? escapeHtml(m.intent) + ' • ' : ''}${m.responseSource ? escapeHtml(m.responseSource) + ' • ' : ''}${formatDateTime(m.createdAt)}</span>
            </div>
            <div style="white-space:pre-line;font-size:0.88rem;">${escapeHtml(m.content)}</div>
          </div>
        `).join('')}
      </div>
    </div>
  `;
  backdrop.addEventListener('click', (e) => { if (e.target === backdrop) backdrop.remove(); });
  backdrop.querySelector('#cb-modal-close').addEventListener('click', () => backdrop.remove());
  document.body.appendChild(backdrop);
}

async function init() {
  const user = (await refreshProfile()) || getUser();
  document.getElementById('admin-role-pill').textContent = `${user.role} • ${ROLE_LABELS[user.role] || user.role}`;
  document.getElementById('admin-welcome-sub').textContent = `Xin chào ${user.fullName} (${user.email}) — Hệ thống tự động hiển thị các phân hệ đúng quyền SRS của bạn.`;
  buildTabs();
}

init();
