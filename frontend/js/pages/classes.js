import { api } from '../api.js';
import { isLoggedIn } from '../auth-state.js';
import { isFavorite, toggleFavorite } from '../favorites.js';
import { openClassCheckoutDrawer } from '../checkout-drawer.js';
import {
  mountLayout,
  escapeHtml,
  formatVnd,
  formatDate,
  formatLabel,
  pickClassImage,
  getHeartSvg,
  statusBadge,
  openConsultationModal,
  showToast
} from '../ui.js';

mountLayout('classes');

let classesList = [];
let schedulesList = [];
let instructorsList = [];
let myRegMap = new Map(); // scheduleId -> ClassRegistrationDto

async function refreshMyRegisteredSchedules() {
  myRegMap = new Map();
  if (!isLoggedIn()) return;
  try {
    const res = await api.get('/api/schedules/my', { auth: true, skipUnauthorizedRedirect: true });
    for (const r of (res?.data || [])) {
      myRegMap.set(r.id, r);
    }
  } catch { /* ignore */ }
}

const cardsSection = document.getElementById('classes-cards-section');
const scheduleSection = document.getElementById('classes-schedule-section');
const viewCardsBtn = document.getElementById('view-cards-btn');
const viewScheduleBtn = document.getElementById('view-schedule-btn');

function switchView(mode) {
  const isCards = mode === 'cards';
  cardsSection.classList.toggle('hidden', !isCards);
  scheduleSection.classList.toggle('hidden', isCards);
  viewCardsBtn.classList.toggle('active', isCards);
  viewScheduleBtn.classList.toggle('active', !isCards);
}

viewCardsBtn.addEventListener('click', () => switchView('cards'));
viewScheduleBtn.addEventListener('click', () => switchView('schedule'));

function populateFilterOptions() {
  const catSel = document.getElementById('filter-category');
  const lvlSel = document.getElementById('filter-level');
  const insSel = document.getElementById('filter-instructor');

  const cats = [...new Set(classesList.map((c) => c.category).filter(Boolean))];
  const lvls = [...new Set(classesList.map((c) => c.level).filter(Boolean))];

  catSel.innerHTML = `<option value="">Loại hình: Tất cả</option>` + cats.map((c) => `<option value="${escapeHtml(c)}">${escapeHtml(formatLabel(c))}</option>`).join('');
  lvlSel.innerHTML = `<option value="">Trình độ: Tất cả</option>` + lvls.map((l) => `<option value="${escapeHtml(l)}">${escapeHtml(formatLabel(l))}</option>`).join('');
  insSel.innerHTML = `<option value="">HLV: Tất cả</option>` + instructorsList.map((i) => `<option value="${i.id}">${escapeHtml(i.fullName)}</option>`).join('');
}

function getClassNextSchedule(classId) {
  return schedulesList.find((s) => s.classId === classId && s.status === 'OPEN')
    || schedulesList.find((s) => s.classId === classId);
}

function renderClasses() {
  const kw = document.getElementById('filter-keyword').value.trim().toLowerCase();
  const cat = document.getElementById('filter-category').value;
  const lvl = document.getElementById('filter-level').value;
  const insId = document.getElementById('filter-instructor').value;
  const openOnly = document.getElementById('filter-open-only').checked;

  const filtered = classesList.filter((c) => {
    if (cat && c.category !== cat) return false;
    if (lvl && c.level !== lvl) return false;
    if (insId && String(c.instructorId) !== insId) return false;
    if (openOnly && !c.acceptingEnrollment) return false;
    if (kw && !(`${c.name} ${c.code} ${c.description || ''}`).toLowerCase().includes(kw)) return false;
    return true;
  });

  const grid = document.getElementById('classes-grid');
  if (!filtered.length) {
    grid.innerHTML = `<div class="empty-state" style="grid-column:1/-1;">Không tìm thấy lớp học nào phù hợp với bộ lọc.</div>`;
    return;
  }

  grid.innerHTML = filtered.map((c) => {
    const img = pickClassImage(c.category);
    const fav = isFavorite('CLASS', c.id);
    const sched = getClassNextSchedule(c.id);
    const cap = sched?.capacity || 15;
    const enrolled = sched?.enrolledCount || 0;
    const pct = Math.min(100, Math.round((enrolled / cap) * 100));
    const fillClass = pct >= 90 ? 'danger' : pct >= 70 ? 'warning' : 'success';

    return `
      <article class="card card-hover">
        <div class="card-media">
          <img src="${escapeHtml(img)}" alt="${escapeHtml(c.name)}">
          <div class="card-badges-top">
            <span class="badge badge-light">${escapeHtml(formatLabel(c.category))}</span>
            <span class="badge badge-dark">${escapeHtml(formatLabel(c.level))}</span>
          </div>
          <button type="button" class="fav-heart-btn ${fav ? 'active' : ''}" data-fav-id="${c.id}" title="Lưu lớp yêu thích">
            ${getHeartSvg(fav)}
          </button>
        </div>
        <div class="card-body">
          <div class="card-meta-row">
            <span>⏱ ${sched ? `${sched.startTime.slice(0, 5)} – ${sched.endTime.slice(0, 5)}` : `${c.durationMinutes || 60} phút`}</span>
            ${sched
              ? `<span class="badge ${sched.availableSlots > 3 ? 'badge-success' : sched.availableSlots > 0 ? 'badge-warning' : 'badge-danger'}">
                  ${sched.availableSlots > 0 ? `Còn ${sched.availableSlots}/${cap} chỗ` : 'Hết chỗ'}
                 </span>`
              : `<span class="badge ${c.acceptingEnrollment ? 'badge-success' : 'badge-danger'}">${c.acceptingEnrollment ? 'Đang mở' : 'Ngừng tuyển sinh'}</span>`}
          </div>
          <h3 class="card-title">${escapeHtml(c.name)}</h3>
          <p class="text-sm text-muted mb-sm">
            👤 ${escapeHtml(c.instructorName || 'HLV ZenflowYOGA')} • ${escapeHtml(formatLabel(c.learningFormat, 'Tại phòng tập'))}
          </p>
          <p class="text-sm mb-sm">
            Học phí: <strong style="color:var(--color-primary-dark);">${escapeHtml(c.contactForPrice ? 'Liên hệ' : formatVnd(c.fee))}</strong>
          </p>
          ${sched ? `
            <div class="progress-wrap">
              <div class="progress-label">
                <span>Sĩ số lịch gần nhất (${formatDate(sched.scheduleDate)})</span>
                <span>${enrolled}/${cap} học viên</span>
              </div>
              <div class="progress-track">
                <div class="progress-fill ${fillClass}" style="width:${pct}%;"></div>
              </div>
            </div>
          ` : ''}
          <div class="card-footer-actions">
            <button type="button" class="btn btn-outline btn-sm" data-detail-id="${c.id}">Xem chi tiết</button>
            ${renderClassActionButton(c, sched)}
          </div>
        </div>
      </article>
    `;
  }).join('');

  grid.querySelectorAll('[data-detail-id]').forEach((btn) => {
    btn.addEventListener('click', () => openClassDetailModal(btn.dataset.detailId));
  });

  grid.querySelectorAll('[data-consult-name]').forEach((btn) => {
    btn.addEventListener('click', () => openConsultationModal(`Lớp trực tiếp: ${btn.dataset.consultName}`));
  });

  grid.querySelectorAll('[data-reg-sched]').forEach((btn) => {
    btn.addEventListener('click', () => handleRegisterSchedule(btn.dataset.regSched));
  });

  grid.querySelectorAll('[data-pay-cls-sched]').forEach((btn) => {
    btn.addEventListener('click', () => openClassPayByScheduleId(Number(btn.dataset.payClsSched)));
  });

  grid.querySelectorAll('[data-unreg-sched]').forEach((btn) => {
    btn.addEventListener('click', () => handleCancelSchedule(btn.dataset.unregSched));
  });

  grid.querySelectorAll('[data-fav-id]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const cls = classesList.find((x) => String(x.id) === btn.dataset.favId);
      if (!cls) return;
      const { added } = toggleFavorite({
        type: 'CLASS',
        id: cls.id,
        title: cls.name,
        subtitle: `${formatLabel(cls.category)} • ${formatLabel(cls.level)}`,
        priceDisplay: cls.contactForPrice ? 'Liên hệ' : formatVnd(cls.fee),
        image: pickClassImage(cls.category),
        href: `classes.html?id=${cls.id}`
      });
      btn.classList.toggle('active', added);
      btn.innerHTML = getHeartSvg(added);
      showToast(added ? 'Đã lưu lớp vào danh sách yêu thích' : 'Đã bỏ lưu lớp yêu thích');
    });
  });
}

function renderSchedules() {
  const kw = document.getElementById('filter-keyword').value.trim().toLowerCase();
  const cat = document.getElementById('filter-category').value;
  const lvl = document.getElementById('filter-level').value;
  const insId = document.getElementById('filter-instructor').value;
  const openOnly = document.getElementById('filter-open-only').checked;

  const filtered = schedulesList.filter((s) => {
    if (cat && s.category !== cat) return false;
    if (lvl && s.level !== lvl) return false;
    if (insId && String(s.instructorId) !== insId) return false;
    if (openOnly && s.status !== 'OPEN') return false;
    if (kw && !(`${s.className} ${s.classCode} ${s.location || ''}`).toLowerCase().includes(kw)) return false;
    return true;
  });

  const tbody = document.getElementById('schedules-tbody');
  if (!filtered.length) {
    tbody.innerHTML = `<tr><td colspan="7" class="text-center text-muted" style="padding:36px;">Chưa có lịch tập nào phù hợp.</td></tr>`;
    return;
  }

  tbody.innerHTML = filtered.map((s) => `
    <tr>
      <td>
        <strong>${formatDate(s.scheduleDate)}</strong><br>
        <span class="text-xs text-muted">${s.startTime?.slice(0, 5)} – ${s.endTime?.slice(0, 5)}</span>
      </td>
      <td>
        <strong>${escapeHtml(s.className)}</strong><br>
        <span class="text-xs text-muted">${escapeHtml(formatLabel(s.category))} • ${escapeHtml(formatLabel(s.level))}</span>
      </td>
      <td>${escapeHtml(s.instructorName || '—')}</td>
      <td>
        ${escapeHtml(s.location)}<br>
        <span class="text-xs text-muted">${escapeHtml(formatLabel(s.learningFormat, ''))}</span>
      </td>
      <td><strong>${s.enrolledCount}/${s.capacity}</strong> <span class="text-xs text-muted">(Còn ${s.availableSlots})</span></td>
      <td>${statusBadge(s.status)}</td>
      <td>
        ${renderScheduleTableAction(s)}
      </td>
    </tr>
  `).join('');

  tbody.querySelectorAll('[data-reg-sched]').forEach((btn) => {
    btn.addEventListener('click', () => handleRegisterSchedule(btn.dataset.regSched));
  });
  tbody.querySelectorAll('[data-pay-cls-sched]').forEach((btn) => {
    btn.addEventListener('click', () => openClassPayByScheduleId(Number(btn.dataset.payClsSched)));
  });
  tbody.querySelectorAll('[data-unreg-sched]').forEach((btn) => {
    btn.addEventListener('click', () => handleCancelSchedule(btn.dataset.unregSched));
  });
}

function renderClassActionButton(c, sched) {
  if (!c.acceptingEnrollment) {
    return `<button type="button" class="btn btn-primary btn-sm" disabled>Ngừng nhận</button>`;
  }
  if (!sched || sched.status !== 'OPEN') {
    return `<button type="button" class="btn btn-primary btn-sm" data-consult-name="${escapeHtml(c.name)}">Đăng ký tư vấn</button>`;
  }
  const existing = myRegMap.get(sched.id);
  const hasPrice = !c.contactForPrice && c.fee != null && Number(c.fee) > 0;
  if (existing) {
    if (existing.paymentStatus === 'PAID') {
      return `<a href="student.html" class="btn btn-outline btn-sm" style="color:var(--color-success);border-color:var(--color-success);">✓ Đã thanh toán</a>`;
    }
    if (hasPrice) {
      return `<button type="button" class="btn btn-primary btn-sm" data-pay-cls-sched="${sched.id}">Thanh toán Online</button>`;
    }
    return `<button type="button" class="btn btn-outline btn-sm" style="color:var(--color-danger);" data-unreg-sched="${sched.id}">✓ Đã tham gia (Hủy)</button>`;
  }
  if (hasPrice) {
    return `<button type="button" class="btn btn-primary btn-sm" data-pay-cls-sched="${sched.id}">Đăng ký & Thanh toán</button>`;
  }
  return `<button type="button" class="btn btn-primary btn-sm" data-reg-sched="${sched.id}">Đăng ký tham gia</button>`;
}

function renderScheduleTableAction(s) {
  const cls = classesList.find((c) => c.id === s.classId);
  const existing = myRegMap.get(s.id);
  const hasPrice = cls && !cls.contactForPrice && cls.fee != null && Number(cls.fee) > 0;
  if (existing) {
    if (existing.paymentStatus === 'PAID') {
      return `<span class="badge badge-success">✓ Đã thanh toán</span>`;
    }
    if (hasPrice) {
      return `<button type="button" class="btn btn-primary btn-sm" data-pay-cls-sched="${s.id}">Thanh toán Online</button>`;
    }
    return `<button type="button" class="btn btn-outline btn-sm" style="color:var(--color-danger);" data-unreg-sched="${s.id}">Hủy tham gia</button>`;
  }
  if (s.status !== 'OPEN') {
    return `<button type="button" class="btn btn-outline btn-sm" disabled>${s.status === 'FULL' ? 'Đã đủ chỗ' : 'Đã đóng'}</button>`;
  }
  if (hasPrice) {
    return `<button type="button" class="btn btn-primary btn-sm" data-pay-cls-sched="${s.id}">Đăng ký & Thanh toán</button>`;
  }
  return `<button type="button" class="btn btn-primary btn-sm" data-reg-sched="${s.id}">Đăng ký tham gia</button>`;
}

function openClassPayByScheduleId(scheduleId) {
  const sched = schedulesList.find((s) => s.id === scheduleId);
  const existing = myRegMap.get(scheduleId) || null;
  const cls = classesList.find((c) => c.id === (sched?.classId || existing?.classId));
  openClassCheckoutDrawer(cls, sched, existing, {
    onSuccess: async () => {
      await Promise.all([refreshMyRegisteredSchedules(), fetchSchedules()]);
    }
  });
}

async function handleRegisterSchedule(scheduleId) {
  if (!isLoggedIn()) {
    showToast('Vui lòng đăng nhập để đăng ký tham gia lớp học', 'warning');
    const next = encodeURIComponent(window.location.pathname + window.location.search);
    setTimeout(() => { window.location.href = `auth.html?next=${next}`; }, 600);
    return;
  }
  try {
    const res = await api.post(`/api/schedules/${scheduleId}/register`, null, { auth: true });
    showToast(res.message || 'Đăng ký tham gia lớp thành công!', 'success');
    await Promise.all([refreshMyRegisteredSchedules(), fetchSchedules()]);
  } catch (err) {
    showToast(err.message, 'error');
  }
}

async function handleCancelSchedule(scheduleId) {
  if (!confirm('Xác nhận hủy đăng ký tham gia lịch lớp này?')) return;
  try {
    const res = await api.delete(`/api/schedules/${scheduleId}/register`, { auth: true });
    showToast(res.message || 'Đã hủy đăng ký lớp', 'info');
    await Promise.all([refreshMyRegisteredSchedules(), fetchSchedules()]);
  } catch (err) {
    showToast(err.message, 'error');
  }
}

async function openClassDetailModal(classId) {
  document.getElementById('class-detail-modal')?.remove();
  try {
    const res = await api.get(`/api/classes/${classId}`, { noAuth: true });
    const c = res?.data;
    if (!c) return;
    const relatedScheds = schedulesList.filter((s) => s.classId === c.id);

    const backdrop = document.createElement('div');
    backdrop.id = 'class-detail-modal';
    backdrop.className = 'modal-backdrop';
    backdrop.innerHTML = `
      <div class="modal-box modal-lg">
        <div class="modal-header">
          <div>
            <div class="flex gap-sm mb-sm">
              <span class="badge badge-primary">${escapeHtml(formatLabel(c.category))}</span>
              <span class="badge badge-neutral">${escapeHtml(formatLabel(c.level))}</span>
              ${statusBadge(c.publishStatus)}
            </div>
            <h2 class="mb-0">${escapeHtml(c.name)}</h2>
          </div>
          <button type="button" class="modal-close" id="close-class-detail">×</button>
        </div>

        <img src="${escapeHtml(pickClassImage(c.category))}" alt="${escapeHtml(c.name)}"
             style="width:100%;height:220px;object-fit:cover;border-radius:14px;margin-bottom:18px;">

        <div class="grid grid-3 mb-md" style="gap:12px;">
          <div class="stat-card" style="padding:14px;">
            <div class="stat-label">Học phí</div>
            <div style="font-weight:700;color:var(--color-primary-dark);">${escapeHtml(c.contactForPrice ? 'Liên hệ' : formatVnd(c.fee))}</div>
          </div>
          <div class="stat-card" style="padding:14px;">
            <div class="stat-label">Huấn luyện viên</div>
            <div style="font-weight:700;">${escapeHtml(c.instructorName || 'Đội ngũ HLV')}</div>
          </div>
          <div class="stat-card" style="padding:14px;">
            <div class="stat-label">Thời lượng / Hình thức</div>
            <div style="font-weight:700;">${c.durationMinutes || 60}p • ${escapeHtml(formatLabel(c.learningFormat, 'Tại phòng tập'))}</div>
          </div>
        </div>

        <p><strong>Đối tượng phù hợp:</strong> ${escapeHtml(c.targetAudience || 'Mọi đối tượng')}</p>
        <p style="white-space:pre-line;">${escapeHtml(c.content || c.description || '')}</p>

        ${relatedScheds.length ? `
          <h4 class="mt-md mb-sm">Lịch khai giảng sắp tới</h4>
          <div class="table-wrap mb-md">
            <table class="data-table">
              <thead><tr><th>Ngày</th><th>Giờ học</th><th>Phòng / Địa điểm</th><th>Còn trống</th><th>Trạng thái</th></tr></thead>
              <tbody>
                ${relatedScheds.map((s) => `
                  <tr>
                    <td>${formatDate(s.scheduleDate)}</td>
                    <td>${s.startTime?.slice(0, 5)} – ${s.endTime?.slice(0, 5)}</td>
                    <td>${escapeHtml(s.location)}</td>
                    <td>${s.availableSlots}/${s.capacity}</td>
                    <td>${statusBadge(s.status)}</td>
                  </tr>
                `).join('')}
              </tbody>
            </table>
          </div>
        ` : ''}

        <div class="flex-between flex-wrap gap-sm mt-md">
          <span class="text-xs text-muted">Mã lớp: <code>${escapeHtml(c.code)}</code></span>
          <div class="flex gap-sm flex-wrap">
            <button type="button" class="btn btn-outline" id="modal-consult-class-btn" ${c.acceptingEnrollment ? '' : 'disabled'}>
              Đăng ký tư vấn
            </button>
            ${!c.contactForPrice && c.acceptingEnrollment && relatedScheds.some((s) => s.status === 'OPEN')
              ? `<button type="button" class="btn btn-primary" id="modal-pay-class-btn">Đăng ký & Thanh toán Online</button>`
              : ''}
          </div>
        </div>
      </div>
    `;

    backdrop.addEventListener('click', (e) => { if (e.target === backdrop) backdrop.remove(); });
    backdrop.querySelector('#close-class-detail').addEventListener('click', () => backdrop.remove());
    backdrop.querySelector('#modal-consult-class-btn')?.addEventListener('click', () => {
      backdrop.remove();
      openConsultationModal(`Lớp trực tiếp: ${c.name} (${c.code})`);
    });
    backdrop.querySelector('#modal-pay-class-btn')?.addEventListener('click', () => {
      const openSched = relatedScheds.find((s) => s.status === 'OPEN');
      backdrop.remove();
      if (openSched) openClassPayByScheduleId(openSched.id);
    });
    document.body.appendChild(backdrop);
  } catch (err) {
    showToast(err.message, 'error');
  }
}

async function fetchSchedules() {
  const from = document.getElementById('sched-from').value;
  const to = document.getElementById('sched-to').value;
  const params = new URLSearchParams();
  if (from) params.set('from', from);
  if (to) params.set('to', to);
  const qs = params.toString() ? `?${params.toString()}` : '';
  const res = await api.get(`/api/schedules${qs}`, { noAuth: true });
  schedulesList = res?.data || [];
  renderClasses();
  renderSchedules();
}

async function init() {
  if (window.location.hash === '#schedule') {
    switchView('schedule');
  }
  try {
    const [clsRes, schedRes, insRes] = await Promise.all([
      api.get('/api/classes', { noAuth: true }),
      api.get('/api/schedules', { noAuth: true }),
      api.get('/api/instructors', { noAuth: true }),
      refreshMyRegisteredSchedules()
    ]);
    classesList = clsRes?.data || [];
    schedulesList = schedRes?.data || [];
    instructorsList = insRes?.data || [];
    populateFilterOptions();
    renderClasses();
    renderSchedules();

    const urlId = new URLSearchParams(window.location.search).get('id');
    if (urlId) openClassDetailModal(urlId);
  } catch (err) {
    document.getElementById('classes-grid').innerHTML = `
      <div class="alert alert-danger" style="grid-column:1/-1;">${escapeHtml(err.message)}</div>
    `;
  }
}

['filter-keyword', 'filter-category', 'filter-level', 'filter-instructor', 'filter-open-only'].forEach((id) => {
  document.getElementById(id).addEventListener('input', () => {
    renderClasses();
    renderSchedules();
  });
  document.getElementById(id).addEventListener('change', () => {
    renderClasses();
    renderSchedules();
  });
});

document.getElementById('sched-filter-btn').addEventListener('click', fetchSchedules);

init();
