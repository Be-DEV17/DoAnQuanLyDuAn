import { api } from '../api.js';
import { API_BASE_URL, BACKOFFICE_ROLES, ROLE_LABELS } from '../config.js';
import { requireAuth, getUser, getToken, hasRole, refreshProfile } from '../auth-state.js';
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
  { id: 'registrations', label: '📋 Đăng ký lớp & Import', roles: ['CONSULTANT', 'COURSE_MANAGER', 'ACCOUNTANT', 'ADMIN'] },
  { id: 'monitoring', label: '⏰ Gói tập, Cảnh báo & Email', roles: ['CONSULTANT', 'COURSE_MANAGER', 'ACCOUNTANT', 'ADMIN'] },
  { id: 'finance', label: '💳 Đối soát Kế toán & Đơn hàng', roles: ['ACCOUNTANT', 'ADMIN'] },
  { id: 'leads', label: '📞 Chăm sóc Lead & Tư vấn', roles: ['CONSULTANT', 'ADMIN'] },
  { id: 'lms', label: '🎓 Khóa Online & Mã kích hoạt', roles: ['COURSE_MANAGER', 'ADMIN', 'ACCOUNTANT'] },
  { id: 'catalog', label: '📅 Lớp trực tiếp, Lịch & Ưu đãi', roles: ['COURSE_MANAGER', 'ADMIN'] },
  { id: 'cms', label: '🎬 Blog, Video & Nội dung', roles: ['CONTENT_EDITOR', 'INSTRUCTOR', 'CONSULTANT', 'COURSE_MANAGER', 'ADMIN'] },
  { id: 'chatbot', label: '🤖 Trợ lý AI & Đa kênh', roles: ['ADMIN', 'CONSULTANT', 'CONTENT_EDITOR'] },
  { id: 'system', label: '🛡️ Tài khoản, Phân quyền & Nhật ký', roles: ['ADMIN'] }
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
    else if (tabId === 'registrations') await renderRegistrationsTab(ws);
    else if (tabId === 'monitoring') await renderMonitoringTab(ws);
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
        <h2 class="mb-0">Báo cáo Tổng hợp & Doanh thu</h2>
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
          <h3 class="mb-md">Tạo Mã kích hoạt khóa học</h3>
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
      <h3 class="mb-md">Tạo tài khoản nhân sự / hội viên mới</h3>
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
          <label class="form-label">Vai trò *</label>
          <select class="form-select" name="role">
            ${allRoles.map((r) => `<option value="${r}">${r} – ${escapeHtml(ROLE_LABELS[r])}</option>`).join('')}
          </select>
        </div>
        <button type="submit" class="btn btn-primary btn-sm">+ Tạo tài khoản</button>
      </form>
    </div>

    <h3 class="mb-sm">Quản trị Tài khoản & Phân quyền (${users.length})</h3>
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
   TAB: CENTRALIZED CLASS REGISTRATIONS & EXCEL/CSV MEMBER IMPORT
   ========================================================================= */
async function renderRegistrationsTab(ws, filters = {}) {
  const params = new URLSearchParams();
  if (filters.classId) params.set('classId', filters.classId);
  if (filters.instructorId) params.set('instructorId', filters.instructorId);
  if (filters.channel) params.set('channel', filters.channel);
  if (filters.status) params.set('status', filters.status);
  if (filters.keyword) params.set('keyword', filters.keyword);
  const qs = params.toString() ? `?${params.toString()}` : '';

  const [regsRes, classesRes, schedulesRes, instructorsRes, studentsRes] = await Promise.all([
    api.get(`/api/admin/registrations${qs}`, { auth: true }),
    api.get('/api/classes?size=100'),
    api.get('/api/schedules'),
    api.get('/api/instructors'),
    api.get('/api/admin/users/students', { auth: true })
  ]);

  const regs = regsRes.data || [];
  const classes = classesRes.data?.items || classesRes.data || [];
  const schedules = (schedulesRes.data || []).filter((s) => s.status === 'OPEN' || s.status === 'FULL');
  const openSchedules = schedules.filter((s) => s.status === 'OPEN');
  const instructors = instructorsRes.data || [];
  const students = studentsRes.data || [];
  const canBookOrImport = hasRole('ADMIN', 'CONSULTANT', 'COURSE_MANAGER');

  const activeRegsCount = regs.filter((r) => r.status === 'REGISTERED').length;
  const paidRegsCount = regs.filter((r) => r.status === 'REGISTERED' && r.paymentStatus === 'PAID').length;
  const multiChannelCount = regs.filter((r) => r.sourceChannel === 'MESSENGER' || r.sourceChannel === 'ZALO_OA').length;

  ws.innerHTML = `
    <div class="flex-between flex-wrap gap-md mb-md">
      <div>
        <h2 class="mb-0">Quản lý Đăng ký Lớp tập trung & Nhập Hội viên</h2>
        <p class="text-sm text-muted mb-0">Đồng bộ sĩ số theo thời gian thực giữa Website, Quầy lễ tân, Facebook Messenger và Zalo OA.</p>
      </div>
      <button type="button" class="btn btn-outline btn-sm" id="reg-export-csv">⬇ Xuất danh sách CSV</button>
    </div>

    <div class="grid grid-4 mb-lg">
      <div class="stat-card">
        <div class="stat-label">Lượt đăng ký khớp lọc</div>
        <div class="stat-value">${regs.length}</div>
        <div class="stat-sub">Đang giữ chỗ: ${activeRegsCount}</div>
      </div>
      <div class="stat-card" style="border-top:4px solid var(--color-success);">
        <div class="stat-label">Đã xác nhận học phí</div>
        <div class="stat-value" style="color:var(--color-success);">${paidRegsCount}</div>
        <div class="stat-sub">Lượt đã thanh toán</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">Từ Messenger / Zalo OA</div>
        <div class="stat-value">${multiChannelCount}</div>
        <div class="stat-sub">Đặt chỗ qua kênh nhắn tin</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">Lịch lớp đang mở</div>
        <div class="stat-value">${openSchedules.length}</div>
        <div class="stat-sub">Tổng lịch hoạt động: ${schedules.length}</div>
      </div>
    </div>

    ${canBookOrImport ? `
      <div class="grid grid-2 mb-lg">
        <div class="panel-card">
          <h3 class="mb-sm">Đăng ký lớp trực tiếp cho hội viên</h3>
          <p class="text-xs text-muted mb-md">Chọn hội viên có sẵn hoặc nhập Email/SĐT khách hàng từ quầy, Facebook Messenger, Zalo OA để giữ chỗ ngay.</p>
          <form id="staff-register-form">
            <div class="form-group">
              <label class="form-label">Chọn lịch lớp đang mở *</label>
              <select class="form-select" name="scheduleId" required>
                ${openSchedules.length
                  ? openSchedules.map((s) => `<option value="${s.id}">${escapeHtml(s.className)} • ${formatDate(s.scheduleDate)} ${escapeHtml(s.startTime)} (Còn ${s.availableSlots}/${s.capacity} chỗ)</option>`).join('')
                  : '<option value="">Hiện không có lịch nào còn chỗ trống</option>'}
              </select>
            </div>
            <div class="form-row">
              <div class="form-group">
                <label class="form-label">Hội viên đã có tài khoản</label>
                <select class="form-select" name="userId">
                  <option value="">— Nhập thông tin mới bên dưới —</option>
                  ${students.map((st) => `<option value="${st.id}">${escapeHtml(st.fullName)} (${escapeHtml(st.email)})</option>`).join('')}
                </select>
              </div>
              <div class="form-group">
                <label class="form-label">Nguồn đăng ký *</label>
                <select class="form-select" name="sourceChannel">
                  <option value="COUNTER">Tại quầy lễ tân</option>
                  <option value="MESSENGER">Facebook Messenger</option>
                  <option value="ZALO_OA">Zalo OA</option>
                  <option value="WEB">Website</option>
                </select>
              </div>
            </div>
            <div class="form-row">
              <div class="form-group"><label class="form-label">Họ tên khách (nếu tạo mới)</label><input class="form-control" name="memberFullName" placeholder="VD: Nguyễn Minh Châu"></div>
              <div class="form-group"><label class="form-label">Số điện thoại</label><input class="form-control" name="memberPhone" placeholder="0909 123 456"></div>
            </div>
            <div class="form-row">
              <div class="form-group"><label class="form-label">Email hội viên</label><input class="form-control" type="email" name="memberEmail" placeholder="khachhang@email.com"></div>
              <div class="form-group">
                <label class="form-label">Hình thức thanh toán</label>
                <select class="form-select" name="paymentMethod">
                  <option value="CASH">Tiền mặt tại quầy</option>
                  <option value="BANK_TRANSFER">Chuyển khoản ngân hàng</option>
                  <option value="ONLINE_GATEWAY">Thanh toán trực tuyến</option>
                </select>
              </div>
            </div>
            <div class="form-group">
              <label class="form-label">Ghi chú giữ chỗ</label>
              <input class="form-control" name="note" placeholder="VD: Khách đặt qua tin nhắn buổi sáng...">
            </div>
            <div class="flex-between flex-wrap gap-sm">
              <label class="flex gap-sm" style="align-items:center;font-size:0.86rem;">
                <input type="checkbox" name="markPaid"> Đã thu đủ học phí ngay
              </label>
              <button type="submit" class="btn btn-primary btn-sm" ${openSchedules.length ? '' : 'disabled'}>+ Xác nhận giữ chỗ</button>
            </div>
          </form>
        </div>

        <div class="panel-card">
          <div class="flex-between flex-wrap gap-sm mb-sm">
            <h3 class="mb-0">Nhập Hội viên & Gói tập từ Excel / CSV</h3>
            <div class="flex gap-sm">
              <button type="button" class="btn btn-outline btn-sm" data-dl-template="xlsx">⬇ Mẫu .xlsx</button>
              <button type="button" class="btn btn-outline btn-sm" data-dl-template="csv">⬇ Mẫu .csv</button>
            </div>
          </div>
          <p class="text-xs text-muted mb-md">Hỗ trợ tệp <strong>.xlsx</strong> và <strong>.csv</strong> (cột: <code>fullName, email, phone, courseCode, totalSessions, usedSessions, expiresAt, status</code>).</p>
          <div class="form-group">
            <label class="form-label">Chọn tệp dữ liệu (.xlsx / .csv)</label>
            <input type="file" id="member-import-file" class="form-control" accept=".xlsx,.csv">
          </div>
          <div class="flex gap-sm flex-wrap mb-md">
            <button type="button" class="btn btn-outline btn-sm" id="btn-import-preview">Kiểm tra dữ liệu trước</button>
            <button type="button" class="btn btn-primary btn-sm" id="btn-import-commit">Nhập vào hệ thống</button>
          </div>
          <div id="member-import-result"></div>
        </div>
      </div>
    ` : ''}

    <div class="card card-body">
      <div class="flex-between flex-wrap gap-sm mb-md">
        <h3 class="mb-0">Danh sách Đăng ký Lớp (${regs.length})</h3>
        <div class="flex flex-wrap gap-sm">
          <select id="reg-f-class" class="form-select" style="width:auto;">
            <option value="">Tất cả lớp</option>
            ${classes.map((c) => `<option value="${c.id}" ${String(filters.classId || '') === String(c.id) ? 'selected' : ''}>${escapeHtml(c.name)}</option>`).join('')}
          </select>
          <select id="reg-f-inst" class="form-select" style="width:auto;">
            <option value="">Tất cả HLV</option>
            ${instructors.map((i) => `<option value="${i.id}" ${String(filters.instructorId || '') === String(i.id) ? 'selected' : ''}>${escapeHtml(i.fullName)}</option>`).join('')}
          </select>
          <select id="reg-f-channel" class="form-select" style="width:auto;">
            <option value="">Tất cả kênh</option>
            <option value="WEB" ${filters.channel === 'WEB' ? 'selected' : ''}>Website</option>
            <option value="MESSENGER" ${filters.channel === 'MESSENGER' ? 'selected' : ''}>Facebook Messenger</option>
            <option value="ZALO_OA" ${filters.channel === 'ZALO_OA' ? 'selected' : ''}>Zalo OA</option>
            <option value="COUNTER" ${filters.channel === 'COUNTER' ? 'selected' : ''}>Tại quầy</option>
          </select>
          <select id="reg-f-status" class="form-select" style="width:auto;">
            <option value="">Mọi trạng thái</option>
            <option value="REGISTERED" ${filters.status === 'REGISTERED' ? 'selected' : ''}>Đang giữ chỗ</option>
            <option value="CANCELLED" ${filters.status === 'CANCELLED' ? 'selected' : ''}>Đã hủy</option>
          </select>
          <input id="reg-f-kw" class="form-control" style="width:180px;" placeholder="Tìm tên, email, mã..." value="${escapeHtml(filters.keyword || '')}">
          <button type="button" class="btn btn-primary btn-sm" id="reg-filter-btn">Lọc</button>
        </div>
      </div>

      ${!regs.length ? `<div class="empty-state">Chưa có lượt đăng ký nào khớp điều kiện lọc.</div>` : `
        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr><th>Mã đơn / Kênh</th><th>Hội viên</th><th>Lớp & Lịch học</th><th>Sĩ số lớp</th><th>Thanh toán</th><th>Trạng thái</th><th>Thao tác</th></tr>
            </thead>
            <tbody>
              ${regs.map((r) => `
                <tr>
                  <td>
                    <strong>${escapeHtml(r.orderCode || '#' + r.id)}</strong>
                    <div class="mt-xs">${statusBadge(r.sourceChannel || 'WEB')}</div>
                  </td>
                  <td>
                    <strong>${escapeHtml(r.memberName)}</strong>
                    <div class="text-xs text-muted">${escapeHtml(r.memberEmail || '')}${r.memberPhone ? ' • ' + escapeHtml(r.memberPhone) : ''}</div>
                  </td>
                  <td>
                    <strong>${escapeHtml(r.className)}</strong>
                    <div class="text-xs text-muted">${formatDate(r.scheduleDate)} (${escapeHtml(r.startTime)}–${escapeHtml(r.endTime)}) • ${escapeHtml(r.instructorName || 'HLV')}</div>
                    ${r.note ? `<div class="text-xs text-muted">${escapeHtml(r.note)}</div>` : ''}
                  </td>
                  <td><strong>${r.enrolledCount}/${r.capacity}</strong><div class="text-xs text-muted">Còn ${r.availableSlots} chỗ</div></td>
                  <td>
                    <strong>${formatVnd(r.finalAmount || 0)}</strong>
                    <div>${statusBadge(r.paymentStatus)}</div>
                  </td>
                  <td>${statusBadge(r.status)}</td>
                  <td>
                    ${r.status === 'REGISTERED' ? `
                      <div class="flex gap-sm flex-wrap">
                        ${r.paymentStatus !== 'PAID' && r.paymentStatus !== 'FREE_OR_CONTACT'
                          ? `<button type="button" class="btn btn-primary btn-sm" data-reg-confirm="${r.id}">Xác nhận</button>` : ''}
                        ${canBookOrImport ? `<button type="button" class="btn btn-outline btn-sm" data-reg-switch="${r.id}" data-cur-sch="${r.scheduleId}">Đổi lớp</button>` : ''}
                        <button type="button" class="btn btn-danger btn-sm" data-reg-cancel="${r.id}">Hủy</button>
                      </div>
                    ` : '<span class="text-xs text-muted">Đã đóng</span>'}
                  </td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      `}
    </div>
  `;

  ws.querySelector('#reg-filter-btn').addEventListener('click', () => {
    renderRegistrationsTab(ws, {
      classId: ws.querySelector('#reg-f-class').value,
      instructorId: ws.querySelector('#reg-f-inst').value,
      channel: ws.querySelector('#reg-f-channel').value,
      status: ws.querySelector('#reg-f-status').value,
      keyword: ws.querySelector('#reg-f-kw').value.trim()
    });
  });

  ws.querySelector('#reg-export-csv').addEventListener('click', () => {
    exportToCsv(
      'zenflow-dang-ky-lop.csv',
      ['MaDon', 'Kenh', 'HoiVien', 'Email', 'SDT', 'Lop', 'NgayHoc', 'Gio', 'HLV', 'HocPhi', 'ThanhToan', 'TrangThai'],
      regs.map((r) => [r.orderCode, formatLabel(r.sourceChannel), r.memberName, r.memberEmail, r.memberPhone || '', r.className, r.scheduleDate, r.startTime, r.instructorName || '', r.finalAmount || 0, r.paymentStatus, r.status])
    );
    showToast('Đã xuất danh sách đăng ký lớp!', 'success');
  });

  const staffForm = ws.querySelector('#staff-register-form');
  if (staffForm) {
    staffForm.addEventListener('submit', async (e) => {
      e.preventDefault();
      const fd = new FormData(staffForm);
      const scheduleId = Number(fd.get('scheduleId'));
      if (!scheduleId) { showToast('Vui lòng chọn lịch lớp đang mở', 'error'); return; }
      try {
        await api.post('/api/admin/registrations', {
          scheduleId,
          userId: fd.get('userId') ? Number(fd.get('userId')) : null,
          memberFullName: fd.get('memberFullName')?.trim() || null,
          memberEmail: fd.get('memberEmail')?.trim() || null,
          memberPhone: fd.get('memberPhone')?.trim() || null,
          sourceChannel: fd.get('sourceChannel') || 'COUNTER',
          paymentMethod: fd.get('paymentMethod') || 'CASH',
          markPaid: staffForm.querySelector('[name="markPaid"]').checked,
          note: fd.get('note')?.trim() || null
        }, { auth: true });
        showToast('Đã giữ chỗ lớp học và đồng bộ sĩ số!', 'success');
        renderRegistrationsTab(ws, filters);
      } catch (err) { showToast(err.message, 'error'); }
    });
  }

  ws.querySelectorAll('[data-dl-template]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      const fmt = btn.dataset.dlTemplate;
      try {
        const resp = await fetch(`${API_BASE_URL}/api/admin/imports/members/template?format=${fmt}`, {
          headers: { Authorization: `Bearer ${getToken()}` }
        });
        if (!resp.ok) throw new Error('Không thể tải tệp mẫu');
        const blob = await resp.blob();
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `zenflow_members_template.${fmt}`;
        a.click();
        URL.revokeObjectURL(url);
      } catch (err) { showToast(err.message, 'error'); }
    });
  });

  const runImport = async (endpoint) => {
    const fileInput = ws.querySelector('#member-import-file');
    const resultHost = ws.querySelector('#member-import-result');
    if (!fileInput?.files?.length) {
      showToast('Vui lòng chọn tệp .xlsx hoặc .csv trước', 'error');
      return;
    }
    const fd = new FormData();
    fd.append('file', fileInput.files[0]);
    resultHost.innerHTML = `<div class="text-xs text-muted">Đang xử lý tệp dữ liệu...</div>`;
    try {
      const res = await api.post(endpoint, fd, { auth: true });
      const d = res.data;
      resultHost.innerHTML = `
        <div class="alert ${d.errorRows > 0 ? 'alert-warning' : 'alert-success'} text-xs mb-sm">
          <strong>${d.committed ? 'Đã nhập dữ liệu' : 'Kết quả kiểm tra'}:</strong>
          ${d.validRows}/${d.totalRows} dòng hợp lệ • ${d.errorRows} dòng lỗi
          ${d.committed ? ` (Tạo mới ${d.membersCreated} HV, cập nhật ${d.membersUpdated} HV, nạp ${d.packagesUpserted} gói tập)` : ''}
        </div>
        <div class="table-wrap" style="max-height:220px;overflow-y:auto;">
          <table class="data-table">
            <thead><tr><th>Dòng</th><th>Họ tên / Email</th><th>Mã gói</th><th>Buổi / Hạn</th><th>Kết quả</th></tr></thead>
            <tbody>
              ${(d.rows || []).map((row) => `
                <tr>
                  <td>#${row.rowNumber}</td>
                  <td class="text-xs"><strong>${escapeHtml(row.fullName || '—')}</strong><br>${escapeHtml(row.email || '—')}</td>
                  <td class="text-xs">${escapeHtml(row.courseCode || '—')}</td>
                  <td class="text-xs">${row.totalSessions != null ? `${row.usedSessions ?? 0}/${row.totalSessions}` : '—'}${row.expiresAt ? ' • ' + escapeHtml(row.expiresAt) : ''}</td>
                  <td class="text-xs">${row.valid
                    ? `<span class="badge badge-success">${row.action === 'CREATE' ? 'Tạo mới' : 'Cập nhật'}</span>`
                    : `<span class="badge badge-danger">Lỗi</span> ${escapeHtml((row.errors || []).join('; '))}`}</td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      `;
      if (d.committed) showToast('Hoàn tất nhập danh sách hội viên & gói tập!', 'success');
    } catch (err) {
      resultHost.innerHTML = `<div class="alert alert-danger text-xs">${escapeHtml(err.message)}</div>`;
    }
  };

  ws.querySelector('#btn-import-preview')?.addEventListener('click', () => runImport('/api/admin/imports/members/preview'));
  ws.querySelector('#btn-import-commit')?.addEventListener('click', () => runImport('/api/admin/imports/members/commit'));

  ws.querySelectorAll('[data-reg-confirm]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      try {
        await api.patch(`/api/admin/registrations/${btn.dataset.regConfirm}/confirm`, {}, { auth: true });
        showToast('Đã xác nhận đăng ký và gửi email thông báo!', 'success');
        renderRegistrationsTab(ws, filters);
      } catch (err) { showToast(err.message, 'error'); }
    });
  });

  ws.querySelectorAll('[data-reg-cancel]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      const reason = prompt('Nhập lý do hủy đăng ký lớp:', 'Hủy theo yêu cầu hội viên');
      if (reason === null) return;
      try {
        await api.patch(`/api/admin/registrations/${btn.dataset.regCancel}/cancel`, { reason }, { auth: true });
        showToast('Đã hủy đăng ký và mở lại chỗ trống!', 'success');
        renderRegistrationsTab(ws, filters);
      } catch (err) { showToast(err.message, 'error'); }
    });
  });

  ws.querySelectorAll('[data-reg-switch]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const regId = btn.dataset.regSwitch;
      const curScheduleId = btn.dataset.curSch;
      const choices = openSchedules.filter((s) => String(s.id) !== String(curScheduleId));
      if (!choices.length) {
        showToast('Hiện không còn lịch lớp nào khác đang mở chỗ trống để chuyển sang.', 'info');
        return;
      }
      openSwitchScheduleModal(regId, choices, () => renderRegistrationsTab(ws, filters));
    });
  });
}

function openSwitchScheduleModal(regId, choices, onDone) {
  document.getElementById('switch-schedule-modal')?.remove();
  const backdrop = document.createElement('div');
  backdrop.id = 'switch-schedule-modal';
  backdrop.className = 'modal-backdrop';
  backdrop.innerHTML = `
    <div class="modal-box" style="max-width:520px;">
      <div class="modal-header">
        <h3 class="mb-0">Đổi lịch lớp cho hội viên</h3>
        <button type="button" class="modal-close" id="sw-close">×</button>
      </div>
      <form id="sw-form">
        <div class="form-group">
          <label class="form-label">Chọn lịch lớp mới *</label>
          <select class="form-select" name="targetScheduleId" required>
            ${choices.map((s) => `<option value="${s.id}">${escapeHtml(s.className)} • ${formatDate(s.scheduleDate)} ${escapeHtml(s.startTime)} (Còn ${s.availableSlots}/${s.capacity} chỗ)</option>`).join('')}
          </select>
        </div>
        <div class="form-group">
          <label class="form-label">Lý do đổi lịch</label>
          <input class="form-control" name="reason" placeholder="VD: Hội viên đổi sang khung giờ phù hợp hơn">
        </div>
        <div class="flex gap-sm" style="justify-content:flex-end;">
          <button type="button" class="btn btn-outline btn-sm" id="sw-cancel">Đóng</button>
          <button type="submit" class="btn btn-primary btn-sm">Xác nhận đổi lịch</button>
        </div>
      </form>
    </div>
  `;
  const close = () => backdrop.remove();
  backdrop.addEventListener('click', (e) => { if (e.target === backdrop) close(); });
  backdrop.querySelector('#sw-close').addEventListener('click', close);
  backdrop.querySelector('#sw-cancel').addEventListener('click', close);
  backdrop.querySelector('#sw-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    try {
      await api.patch(`/api/admin/registrations/${regId}/switch-schedule`, {
        targetScheduleId: Number(fd.get('targetScheduleId')),
        reason: fd.get('reason')?.trim() || null
      }, { auth: true });
      showToast('Đã đổi lịch lớp và đồng bộ chỗ trống cả 2 lớp!', 'success');
      close();
      onDone();
    } catch (err) { showToast(err.message, 'error'); }
  });
  document.body.appendChild(backdrop);
}

/* =========================================================================
   TAB: PACKAGE MONITORING, NEARLY-FULL CLASS ALERTS & EMAIL REMINDERS
   ========================================================================= */
async function renderMonitoringTab(ws) {
  const [monRes, emailsRes] = await Promise.all([
    api.get('/api/admin/monitoring/packages-and-slots', { auth: true }),
    api.get('/api/notifications/emails', { auth: true })
  ]);
  const data = monRes.data || {};
  const summary = data.summary || {};
  const packages = data.packages || [];
  const schedules = data.schedules || [];
  const emails = emailsRes.data || [];
  const canEditSessions = hasRole('ADMIN', 'CONSULTANT', 'COURSE_MANAGER');

  ws.innerHTML = `
    <div class="flex-between flex-wrap gap-md mb-md">
      <div>
        <h2 class="mb-0">Theo dõi Gói tập, Cảnh báo Chỗ trống & Email Nhắc lịch</h2>
        <p class="text-sm text-muted mb-0">Cảnh báo sớm hội viên sắp hết buổi/hết hạn (≤ 7 ngày), lớp đạt ≥ 80% sĩ số và nhật ký gửi email tự động.</p>
      </div>
      ${canEditSessions ? `<button type="button" class="btn btn-primary btn-sm" id="btn-run-reminders">🔔 Gửi nhắc lịch tập sắp diễn ra</button>` : ''}
    </div>

    <div class="grid grid-4 mb-lg">
      <div class="stat-card">
        <div class="stat-label">Gói hội viên đang dùng</div>
        <div class="stat-value">${summary.totalActivePackages || 0}</div>
        <div class="stat-sub">Đang hoạt động</div>
      </div>
      <div class="stat-card" style="border-top:4px solid var(--color-warning);">
        <div class="stat-label">Gói sắp hết hạn / Quá hạn</div>
        <div class="stat-value" style="color:var(--color-warning);">${summary.expiringSoonCount || 0}</div>
        <div class="stat-sub">Ngưỡng cảnh báo ≤ 7 ngày</div>
      </div>
      <div class="stat-card" style="border-top:4px solid var(--color-danger);">
        <div class="stat-label">Gói sắp hết buổi</div>
        <div class="stat-value" style="color:var(--color-danger);">${summary.lowSessionsCount || 0}</div>
        <div class="stat-sub">Còn ≤ 2 buổi tập</div>
      </div>
      <div class="stat-card" style="border-top:4px solid var(--color-primary);">
        <div class="stat-label">Lớp gần đầy / Hết chỗ</div>
        <div class="stat-value">${summary.nearlyFullClassesCount || 0}</div>
        <div class="stat-sub">Lấp đầy ≥ 80% (Đầy: ${summary.fullClassesCount || 0})</div>
      </div>
    </div>

    <div class="card card-body mb-lg">
      <h3 class="mb-sm">Theo dõi Sĩ số & Cảnh báo Lớp gần đầy (${schedules.length})</h3>
      ${!schedules.length ? `<div class="empty-state">Chưa có lịch lớp sắp diễn ra.</div>` : `
        <div class="table-wrap">
          <table class="data-table">
            <thead><tr><th>Lớp học & Địa điểm</th><th>Lịch học & HLV</th><th>Sĩ số / Tỷ lệ</th><th>Cảnh báo</th></tr></thead>
            <tbody>
              ${schedules.map((s) => `
                <tr>
                  <td><strong>${escapeHtml(s.className)}</strong><div class="text-xs text-muted">${escapeHtml(s.location)}</div></td>
                  <td class="text-xs">${formatDate(s.scheduleDate)} (${escapeHtml(s.startTime)}–${escapeHtml(s.endTime)})<br>${escapeHtml(s.instructorName)}</td>
                  <td style="min-width:170px;">
                    <div class="flex-between text-xs mb-xs"><strong>${s.enrolledCount}/${s.capacity} HV</strong><span>${s.fillPercent}%</span></div>
                    <div class="progress-track"><div class="progress-fill ${s.fillPercent >= 100 ? 'danger' : (s.fillPercent >= 80 ? 'warning' : 'success')}" style="width:${s.fillPercent}%;"></div></div>
                  </td>
                  <td>${statusBadge(s.alertLevel)}</td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      `}
    </div>

    <div class="card card-body mb-lg">
      <h3 class="mb-sm">Theo dõi Gói tập & Số buổi còn lại của Hội viên (${packages.length})</h3>
      ${!packages.length ? `<div class="empty-state">Chưa có hội viên nào sở hữu gói đang hoạt động.</div>` : `
        <div class="table-wrap">
          <table class="data-table">
            <thead><tr><th>Hội viên</th><th>Gói / Khóa học</th><th>Số buổi</th><th>Hạn sử dụng</th><th>Cảnh báo</th>${canEditSessions ? '<th>Thao tác</th>' : ''}</tr></thead>
            <tbody>
              ${packages.map((p) => `
                <tr>
                  <td><strong>${escapeHtml(p.memberName)}</strong><div class="text-xs text-muted">${escapeHtml(p.memberEmail)}${p.memberPhone ? ' • ' + escapeHtml(p.memberPhone) : ''}</div></td>
                  <td><strong>${escapeHtml(p.courseTitle)}</strong><div class="text-xs text-muted">${escapeHtml(p.courseCode)} • ${escapeHtml(formatLabel(p.grantSource))}</div></td>
                  <td>${p.totalSessions != null
                    ? `<strong>Còn ${p.remainingSessions}/${p.totalSessions}</strong><div class="text-xs text-muted">Đã dùng ${p.usedSessions} buổi</div>`
                    : `<span class="text-xs text-muted">Không giới hạn (${p.progressPercent || 0}%)</span>`}</td>
                  <td class="text-xs">${p.expiresAt ? formatDate(p.expiresAt) : 'Trọn đời'}${p.daysUntilExpiry != null ? `<div class="text-muted">${p.daysUntilExpiry >= 0 ? 'Còn ' + p.daysUntilExpiry + ' ngày' : 'Quá hạn ' + Math.abs(p.daysUntilExpiry) + ' ngày'}</div>` : ''}</td>
                  <td>${statusBadge(p.alertLevel)}<div class="text-xs text-muted">${escapeHtml(p.alertMessage)}</div></td>
                  ${canEditSessions ? `<td><button type="button" class="btn btn-outline btn-sm" data-edit-pkg="${p.enrollmentId}" data-total="${p.totalSessions ?? ''}" data-used="${p.usedSessions ?? 0}" data-exp="${p.expiresAt ? p.expiresAt.slice(0, 10) : ''}">Cập nhật buổi</button></td>` : ''}
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      `}
    </div>

    <div class="card card-body">
      <h3 class="mb-sm">Nhật ký Gửi Email Tự động gần nhất (${emails.length})</h3>
      ${!emails.length ? `<div class="empty-state">Chưa có email nào được ghi nhận.</div>` : `
        <div class="table-wrap">
          <table class="data-table">
            <thead><tr><th>Thời gian</th><th>Người nhận</th><th>Loại thông báo</th><th>Tiêu đề</th><th>Trạng thái</th></tr></thead>
            <tbody>
              ${emails.slice(0, 30).map((em) => `
                <tr>
                  <td class="text-xs">${formatDateTime(em.sentAt)}</td>
                  <td class="text-xs"><strong>${escapeHtml(em.recipientEmail)}</strong></td>
                  <td class="text-xs">${escapeHtml(formatLabel(em.emailType))}</td>
                  <td class="text-xs">${escapeHtml(em.subject)}</td>
                  <td>${statusBadge(em.status)}</td>
                </tr>
              `).join('')}
            </tbody>
          </table>
        </div>
      `}
    </div>
  `;

  ws.querySelector('#btn-run-reminders')?.addEventListener('click', async () => {
    try {
      const res = await api.post('/api/notifications/reminders/run-now?hoursAhead=48', {}, { auth: true });
      showToast(res.message || 'Đã kiểm tra và gửi nhắc lịch học!', 'success');
      renderMonitoringTab(ws);
    } catch (err) { showToast(err.message, 'error'); }
  });

  ws.querySelectorAll('[data-edit-pkg]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      const id = btn.dataset.editPkg;
      const totalStr = prompt('Tổng số buổi của gói (để trống nếu không giới hạn):', btn.dataset.total);
      if (totalStr === null) return;
      const usedStr = prompt('Số buổi đã sử dụng:', btn.dataset.used || '0');
      if (usedStr === null) return;
      const expStr = prompt('Ngày hết hạn (yyyy-MM-dd, để trống giữ nguyên):', btn.dataset.exp || '');
      if (expStr === null) return;
      try {
        await api.patch(`/api/admin/monitoring/enrollments/${id}/sessions`, {
          totalSessions: totalStr.trim() ? Number(totalStr.trim()) : null,
          usedSessions: usedStr.trim() ? Number(usedStr.trim()) : 0,
          expiresDate: expStr.trim() || null
        }, { auth: true });
        showToast('Đã cập nhật thông tin buổi tập của hội viên!', 'success');
        renderMonitoringTab(ws);
      } catch (err) { showToast(err.message, 'error'); }
    });
  });
}

/* =========================================================================
   TAB 8: AI CHATBOT, OMNICHANNEL INBOX (WEB / MESSENGER / ZALO OA) & FAQ KB
   ========================================================================= */
async function renderChatbotTab(ws, modeFilter = '', statusFilter = '', keyword = '', channelFilter = '', handoffOnly = false) {
  const params = new URLSearchParams();
  if (modeFilter) params.set('assistantMode', modeFilter);
  if (statusFilter) params.set('status', statusFilter);
  if (channelFilter) params.set('channel', channelFilter);
  if (handoffOnly) params.set('handoffOnly', 'true');
  if (keyword) params.set('keyword', keyword);
  const qs = params.toString() ? `?${params.toString()}` : '';

  const [statsRes, omniRes, socialRes, sessionsRes, faqsRes] = await Promise.all([
    api.get('/api/admin/chatbot/stats', { auth: true }),
    api.get('/api/admin/omnichannel/status', { auth: true }),
    api.get('/api/admin/omnichannel/social-links', { auth: true }),
    api.get(`/api/admin/chatbot/sessions${qs}`, { auth: true }),
    api.get('/api/admin/chatbot/faqs', { auth: true })
  ]);

  const stats = statsRes.data || {};
  const omni = omniRes.data || {};
  const social = socialRes.data || {};
  const fb = omni.messenger || {};
  const zalo = omni.zaloOa || {};
  const sessions = sessionsRes.data || [];
  const faqs = faqsRes.data || [];
  const canDeleteFaq = hasRole('ADMIN', 'CONTENT_EDITOR');
  const canRespondChannel = hasRole('ADMIN', 'CONSULTANT');

  ws.innerHTML = `
    <div class="flex-between flex-wrap gap-md mb-md">
      <div>
        <h2 class="mb-0">Quản trị Trợ lý AI Đa kênh & Kho tri thức FAQ</h2>
        <p class="text-sm text-muted mb-0">
          ${stats.geminiConfigured ? '<strong>Trợ lý AI đang hoạt động</strong> (đồng bộ Website, Facebook Messenger & Zalo OA)' : '<strong>Chế độ tra cứu dữ liệu trung tâm</strong> • Đồng bộ đa kênh'}
        </p>
      </div>
      <button type="button" class="btn btn-outline btn-sm" id="cb-export-csv">⬇ Xuất lịch sử CSV</button>
    </div>

    <div class="grid grid-4 mb-lg">
      <div class="stat-card">
        <div class="stat-label">Tổng phiên đa kênh</div>
        <div class="stat-value">${stats.totalSessions || 0}</div>
        <div class="stat-sub">Web: ${omni.webSessions || 0} • FB: ${fb.totalSessions || 0} • Zalo: ${zalo.totalSessions || 0}</div>
      </div>
      <div class="stat-card" style="border-top:4px solid var(--color-danger);">
        <div class="stat-label">Cần nhân viên tiếp nhận</div>
        <div class="stat-value" style="color:var(--color-danger);">${omni.totalHandoffPending || 0}</div>
        <div class="stat-sub">Messenger: ${fb.handoffPendingCount || 0} • Zalo OA: ${zalo.handoffPendingCount || 0}</div>
      </div>
      <div class="stat-card" style="border-top:4px solid var(--color-success);">
        <div class="stat-label">Khách quan tâm (Lead)</div>
        <div class="stat-value" style="color:var(--color-success);">${stats.leadsCaptured || 0}</div>
        <div class="stat-sub">Tự động chuyển sang tab Chăm sóc Lead</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">Kho tri thức FAQ</div>
        <div class="stat-value">${stats.activeFaqs || 0} / ${faqs.length}</div>
        <div class="stat-sub">Phản hồi AI: ${stats.geminiReplies || 0} • Dữ liệu: ${stats.fallbackReplies || 0}</div>
      </div>
    </div>

    <div class="grid grid-2 mb-lg">
      <div class="panel-card">
        <div class="flex-between mb-sm">
          <h3 class="mb-0">Facebook & Messenger</h3>
          ${statusBadge(social.facebookUrl ? 'ACTIVE' : 'OPEN')}
        </div>
        <p class="text-xs text-muted mb-sm">Liên kết đang gắn: ${social.facebookUrl ? `<a href="${escapeHtml(social.facebookUrl)}" target="_blank" rel="noopener noreferrer" style="color:var(--color-primary-dark);text-decoration:underline;word-break:break-all;">${escapeHtml(social.facebookUrl)}</a>` : '<em>Chưa nhập đường dẫn</em>'}</p>
        <p class="text-xs text-muted mb-0">Phiên hội thoại: <strong>${fb.totalSessions || 0}</strong> • Chờ hỗ trợ: <strong>${fb.handoffPendingCount || 0}</strong></p>
      </div>
      <div class="panel-card">
        <div class="flex-between mb-sm">
          <h3 class="mb-0">Zalo & Zalo OA</h3>
          ${statusBadge(social.zaloUrl ? 'ACTIVE' : 'OPEN')}
        </div>
        <p class="text-xs text-muted mb-sm">Liên kết đang gắn: ${social.zaloUrl ? `<a href="${escapeHtml(social.zaloUrl)}" target="_blank" rel="noopener noreferrer" style="color:var(--color-primary-dark);text-decoration:underline;word-break:break-all;">${escapeHtml(social.zaloUrl)}</a>` : '<em>Chưa nhập đường dẫn</em>'}</p>
        <p class="text-xs text-muted mb-0">Phiên hội thoại: <strong>${zalo.totalSessions || 0}</strong> • Chờ hỗ trợ: <strong>${zalo.handoffPendingCount || 0}</strong></p>
      </div>
    </div>

    ${canRespondChannel ? `
      <div class="card card-body mb-lg">
        <div class="flex-between flex-wrap gap-sm mb-sm">
          <div>
            <h3 class="mb-0">🔗 Liên hệ thông qua Link liên kết (Facebook & Zalo)</h3>
            <p class="text-xs text-muted mb-0">Nhập đường dẫn Facebook và Zalo của bạn. Các nút liên hệ nhanh cạnh Trợ lý AI trên website và câu trả lời của AI sẽ tự động trỏ đúng về đường dẫn này.</p>
          </div>
          <div class="flex gap-sm flex-wrap">
            ${social.facebookUrl ? `<a href="${escapeHtml(social.facebookUrl)}" target="_blank" rel="noopener noreferrer" class="btn btn-outline btn-sm">Mở Facebook ↗</a>` : ''}
            ${social.zaloUrl ? `<a href="${escapeHtml(social.zaloUrl)}" target="_blank" rel="noopener noreferrer" class="btn btn-outline btn-sm">Mở Zalo ↗</a>` : ''}
          </div>
        </div>
        <form id="social-links-form" class="mt-sm">
          <div class="form-row">
            <div class="form-group">
              <label class="form-label">Đường dẫn Facebook / Fanpage</label>
              <input class="form-control" type="url" name="facebookUrl" value="${escapeHtml(social.facebookUrl || '')}" placeholder="https://www.facebook.com/...">
            </div>
            <div class="form-group">
              <label class="form-label">Đường dẫn Zalo / Zalo OA</label>
              <input class="form-control" type="url" name="zaloUrl" value="${escapeHtml(social.zaloUrl || '')}" placeholder="https://zalo.me/...">
            </div>
          </div>
          <div class="flex-between flex-wrap gap-sm">
            <span class="text-xs text-muted">Để trống một kênh nếu muốn tạm ẩn nút tương ứng bên cạnh Trợ lý AI.</span>
            <button type="submit" class="btn btn-primary btn-sm">Lưu liên kết Facebook & Zalo</button>
          </div>
        </form>
      </div>
    ` : ''}

    <div class="card card-body mb-lg">
      <div class="flex-between flex-wrap gap-sm mb-md">
        <h3 class="mb-0">Hộp thư & Lịch sử Hội thoại Đa kênh</h3>
        <div class="flex flex-wrap gap-sm" style="align-items:center;">
          <select id="cb-channel-filter" class="form-select" style="width:auto;">
            <option value="">Tất cả kênh</option>
            <option value="WEB_WIDGET" ${channelFilter === 'WEB_WIDGET' ? 'selected' : ''}>Website</option>
            <option value="MESSENGER" ${channelFilter === 'MESSENGER' ? 'selected' : ''}>Facebook Messenger</option>
            <option value="ZALO_OA" ${channelFilter === 'ZALO_OA' ? 'selected' : ''}>Zalo OA</option>
          </select>
          <select id="cb-mode-filter" class="form-select" style="width:auto;">
            <option value="">Tất cả chế độ</option>
            <option value="CUSTOMER" ${modeFilter === 'CUSTOMER' ? 'selected' : ''}>Khách hàng</option>
            <option value="ADMIN" ${modeFilter === 'ADMIN' ? 'selected' : ''}>Nội bộ</option>
          </select>
          <select id="cb-status-filter" class="form-select" style="width:auto;">
            <option value="">Tất cả trạng thái</option>
            <option value="OPEN" ${statusFilter === 'OPEN' ? 'selected' : ''}>Đang mở</option>
            <option value="HANDOFF_REQUESTED" ${statusFilter === 'HANDOFF_REQUESTED' ? 'selected' : ''}>Cần nhân viên hỗ trợ</option>
            <option value="STAFF_HANDLING" ${statusFilter === 'STAFF_HANDLING' ? 'selected' : ''}>Nhân viên đang xử lý</option>
            <option value="LEAD_CAPTURED" ${statusFilter === 'LEAD_CAPTURED' ? 'selected' : ''}>Đã thu Lead</option>
          </select>
          <label class="flex gap-sm text-xs" style="align-items:center;">
            <input type="checkbox" id="cb-handoff-only" ${handoffOnly ? 'checked' : ''}> Chờ nhân viên
          </label>
          <input id="cb-kw-filter" class="form-control" style="width:180px;" placeholder="Tìm tên, SĐT, nội dung..." value="${escapeHtml(keyword)}">
          <button type="button" class="btn btn-primary btn-sm" id="cb-filter-btn">Lọc</button>
        </div>
      </div>

      ${!sessions.length ? `<div class="empty-state">Chưa có phiên hội thoại nào phù hợp bộ lọc.</div>` : `
        <div class="table-wrap">
          <table class="data-table">
            <thead>
              <tr><th>ID</th><th>Kênh / Chế độ</th><th>Khách hàng</th><th>Trạng thái</th><th>Số tin</th><th>Tin nhắn gần nhất</th><th>Cập nhật</th><th>Thao tác</th></tr>
            </thead>
            <tbody>
              ${sessions.map((s) => `
                <tr>
                  <td>#${s.id}</td>
                  <td>${statusBadge(s.channel || 'WEB_WIDGET')}<div class="text-xs text-muted">${escapeHtml(formatLabel(s.assistantMode))}</div></td>
                  <td><strong>${escapeHtml(s.visitorName || 'Khách vãng lai')}</strong><div class="text-xs text-muted">${escapeHtml(s.visitorContact || s.externalUserId || '')}</div></td>
                  <td>${statusBadge(s.status)}${s.handoffRequested ? '<div class="text-xs" style="color:var(--color-danger);font-weight:600;">⚡ Cần tiếp nhận</div>' : ''}${s.leadId ? `<div class="text-xs text-muted">Lead #${s.leadId}</div>` : ''}</td>
                  <td>${s.messageCount || 0}</td>
                  <td class="text-xs" style="max-width:250px;">${escapeHtml(s.lastMessagePreview || '—')}</td>
                  <td class="text-xs">${formatDateTime(s.lastMessageAt)}</td>
                  <td><button type="button" class="btn btn-outline btn-sm" data-view-session="${s.id}">Mở hội thoại</button></td>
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
              <option value="GENERAL">Chung</option>
              <option value="CLASSES">Lớp trực tiếp</option>
              <option value="COURSES">Khóa Online</option>
              <option value="PAYMENT">Thanh toán</option>
              <option value="POLICY">Chính sách</option>
              <option value="SCHEDULE">Lịch tập</option>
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
          <textarea class="form-textarea" name="answer" required placeholder="Nhập nội dung trả lời chuẩn cho Trợ lý AI..."></textarea>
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
                <td><span class="badge badge-neutral">${escapeHtml(formatLabel(f.category))}</span></td>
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
      ws.querySelector('#cb-kw-filter').value.trim(),
      ws.querySelector('#cb-channel-filter').value,
      ws.querySelector('#cb-handoff-only').checked
    );
  });

  ws.querySelector('#social-links-form')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    try {
      const res = await api.put('/api/admin/omnichannel/social-links', {
        facebookUrl: fd.get('facebookUrl')?.trim() || '',
        zaloUrl: fd.get('zaloUrl')?.trim() || ''
      }, { auth: true });
      window.dispatchEvent(new CustomEvent('zenflow:social-links-updated', { detail: res.data }));
      showToast('Đã lưu liên kết Facebook & Zalo! Nút liên hệ cạnh Trợ lý AI đã tự động cập nhật.', 'success');
      renderChatbotTab(ws, modeFilter, statusFilter, keyword, channelFilter, handoffOnly);
    } catch (err) {
      showToast(err.message, 'error');
    }
  });

  ws.querySelector('#cb-export-csv').addEventListener('click', () => {
    exportToCsv(
      'zenflow-hoi-thoai-da-kenh.csv',
      ['ID', 'Kenh', 'CheDo', 'KhachHang', 'LienHe', 'TrangThai', 'CanNhanVien', 'SoTin', 'TinGanNhat', 'CapNhat'],
      sessions.map((s) => [s.id, formatLabel(s.channel), formatLabel(s.assistantMode), s.visitorName || 'Khách', s.visitorContact || '', s.status, s.handoffRequested ? 'Co' : 'Khong', s.messageCount, s.lastMessagePreview || '', s.lastMessageAt])
    );
    showToast('Đã xuất lịch sử hội thoại CSV!', 'success');
  });

  ws.querySelectorAll('[data-view-session]').forEach((btn) => {
    btn.addEventListener('click', async () => {
      try {
        const res = await api.get(`/api/admin/chatbot/sessions/${btn.dataset.viewSession}`, { auth: true });
        openSessionTranscriptModal(res.data, () => renderChatbotTab(ws, modeFilter, statusFilter, keyword, channelFilter, handoffOnly));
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
      renderChatbotTab(ws, modeFilter, statusFilter, keyword, channelFilter, handoffOnly);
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
        renderChatbotTab(ws, modeFilter, statusFilter, keyword, channelFilter, handoffOnly);
      } catch (err) {
        showToast(err.message, 'error');
      }
    });
  });
}

async function openSessionTranscriptModal(detail, onUpdated) {
  document.getElementById('cb-session-modal')?.remove();
  const canAct = hasRole('ADMIN', 'CONSULTANT');
  let openSchedules = [];
  if (canAct && detail.assistantMode === 'CUSTOMER') {
    try {
      const sRes = await api.get('/api/schedules');
      openSchedules = (sRes.data || []).filter((s) => s.status === 'OPEN');
    } catch { openSchedules = []; }
  }

  const bookingChannel = detail.channel === 'MESSENGER' || detail.channel === 'ZALO_OA' ? detail.channel : 'WEB';
  const backdrop = document.createElement('div');
  backdrop.id = 'cb-session-modal';
  backdrop.className = 'modal-backdrop';
  backdrop.innerHTML = `
    <div class="modal-box" style="max-width:740px;">
      <div class="modal-header">
        <div>
          <h3 class="mb-0">Hội thoại #${detail.id} ${statusBadge(detail.channel || 'WEB_WIDGET')} ${statusBadge(detail.status)}</h3>
          <p class="text-xs text-muted mb-0">${escapeHtml(detail.visitorName || 'Khách vãng lai')} • ${escapeHtml(detail.visitorContact || detail.externalUserId || '')} • ${detail.messageCount || 0} tin nhắn</p>
        </div>
        <button type="button" class="modal-close" id="cb-modal-close">×</button>
      </div>
      <div style="max-height:42vh;overflow-y:auto;display:flex;flex-direction:column;gap:10px;padding:8px 0;">
        ${(detail.messages || []).map((m) => `
          <div style="padding:10px 12px;border-radius:10px;background:${m.sender === 'USER' ? 'var(--color-primary-soft)' : (m.sender === 'STAFF' ? '#eef5ff' : 'var(--color-surface-alt)')};">
            <div class="flex-between text-xs text-muted mb-xs">
              <strong>${m.sender === 'USER' ? '👤 Khách hàng' : (m.sender === 'STAFF' ? '🧑‍💼 Nhân viên' : '🤖 Trợ lý AI')}</strong>
              <span>${m.responseSource ? escapeHtml(formatLabel(m.responseSource)) + ' • ' : ''}${formatDateTime(m.createdAt)}</span>
            </div>
            <div style="white-space:pre-line;font-size:0.88rem;">${escapeHtml(m.content)}</div>
          </div>
        `).join('')}
      </div>

      ${canAct && detail.assistantMode === 'CUSTOMER' ? `
        <div style="border-top:1px solid var(--color-border);padding-top:12px;margin-top:10px;">
          <div class="flex-between flex-wrap gap-sm mb-sm">
            <strong class="text-sm">Phản hồi trực tiếp & Tiếp nhận hội thoại</strong>
            <div class="flex gap-sm">
              <button type="button" class="btn btn-outline btn-sm" id="cb-take-handoff">Nhận xử lý</button>
              <button type="button" class="btn btn-outline btn-sm" id="cb-close-session">Đóng phiên</button>
            </div>
          </div>
          <form id="cb-staff-reply-form" class="flex gap-sm mb-md">
            <input class="form-control" name="reply" required placeholder="Nhập tin nhắn trả lời trực tiếp cho khách qua ${escapeHtml(formatLabel(detail.channel || 'WEB_WIDGET'))}...">
            <button type="submit" class="btn btn-primary btn-sm">Gửi</button>
          </form>

          <details style="background:var(--color-surface-alt);padding:12px;border-radius:10px;">
            <summary style="cursor:pointer;font-weight:600;font-size:0.86rem;">📅 Đăng ký lớp trực tiếp cho khách từ hội thoại này (${escapeHtml(formatLabel(bookingChannel))})</summary>
            <form id="cb-quick-book-form" class="mt-sm">
              <div class="form-group">
                <label class="form-label">Chọn lịch lớp đang mở *</label>
                <select class="form-select" name="scheduleId" required>
                  ${openSchedules.length
                    ? openSchedules.map((s) => `<option value="${s.id}">${escapeHtml(s.className)} • ${formatDate(s.scheduleDate)} ${escapeHtml(s.startTime)} (Còn ${s.availableSlots}/${s.capacity})</option>`).join('')
                    : '<option value="">Không có lịch lớp nào đang mở</option>'}
                </select>
              </div>
              <div class="form-row">
                <div class="form-group"><label class="form-label">Họ tên hội viên *</label><input class="form-control" name="memberFullName" required value="${escapeHtml(detail.visitorName || '')}"></div>
                <div class="form-group"><label class="form-label">Số điện thoại / Email *</label><input class="form-control" name="contact" required placeholder="VD: 0909123456 hoặc email"></div>
              </div>
              <button type="submit" class="btn btn-primary btn-sm" ${openSchedules.length ? '' : 'disabled'}>Xác nhận giữ chỗ ngay</button>
            </form>
          </details>
        </div>
      ` : ''}
    </div>
  `;
  const close = () => backdrop.remove();
  backdrop.addEventListener('click', (e) => { if (e.target === backdrop) close(); });
  backdrop.querySelector('#cb-modal-close').addEventListener('click', close);

  backdrop.querySelector('#cb-take-handoff')?.addEventListener('click', async () => {
    try {
      await api.patch(`/api/admin/omnichannel/sessions/${detail.id}/handoff`, { assignToMe: true, status: 'STAFF_HANDLING' }, { auth: true });
      showToast('Bạn đã tiếp nhận hội thoại này!', 'success');
      close();
      onUpdated?.();
    } catch (err) { showToast(err.message, 'error'); }
  });

  backdrop.querySelector('#cb-close-session')?.addEventListener('click', async () => {
    try {
      await api.patch(`/api/admin/omnichannel/sessions/${detail.id}/handoff`, { assignToMe: false, status: 'CLOSED' }, { auth: true });
      showToast('Đã đóng phiên hội thoại!', 'success');
      close();
      onUpdated?.();
    } catch (err) { showToast(err.message, 'error'); }
  });

  backdrop.querySelector('#cb-staff-reply-form')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const text = new FormData(e.target).get('reply')?.trim();
    if (!text) return;
    try {
      await api.post(`/api/admin/omnichannel/sessions/${detail.id}/reply`, { message: text }, { auth: true });
      showToast('Đã gửi phản hồi tới khách hàng!', 'success');
      const refreshed = await api.get(`/api/admin/chatbot/sessions/${detail.id}`, { auth: true });
      openSessionTranscriptModal(refreshed.data, onUpdated);
      onUpdated?.();
    } catch (err) { showToast(err.message, 'error'); }
  });

  backdrop.querySelector('#cb-quick-book-form')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const fd = new FormData(e.target);
    const contact = fd.get('contact')?.trim() || '';
    const isEmail = contact.includes('@');
    try {
      await api.post('/api/admin/registrations', {
        scheduleId: Number(fd.get('scheduleId')),
        memberFullName: fd.get('memberFullName')?.trim(),
        memberEmail: isEmail ? contact : null,
        memberPhone: !isEmail ? contact : null,
        sourceChannel: bookingChannel,
        chatSessionId: detail.id,
        paymentMethod: 'CASH',
        markPaid: false,
        note: `Đăng ký từ hội thoại #${detail.id} (${formatLabel(bookingChannel)})`
      }, { auth: true });
      showToast('Đã đăng ký lớp và đồng bộ chỗ trống trên toàn hệ thống!', 'success');
      close();
      onUpdated?.();
    } catch (err) { showToast(err.message, 'error'); }
  });

  document.body.appendChild(backdrop);
}

async function init() {
  const user = (await refreshProfile()) || getUser();
  document.getElementById('admin-role-pill').textContent = ROLE_LABELS[user.role] || user.role;
  document.getElementById('admin-welcome-sub').textContent = `Xin chào ${user.fullName} (${user.email}) — Cổng quản trị vận hành ZenflowYOGA.`;
  buildTabs();
}

init();
