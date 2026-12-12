import { api } from '../api.js';
import { FALLBACK_IMAGES } from '../config.js';
import { mountLayout, escapeHtml, formatDate, safeImageUrl, openConsultationModal } from '../ui.js';

mountLayout('instructors');

const LEVEL_LABELS = {
  MASTER: 'Master Trainer',
  SENIOR_TRAINER: 'Senior Trainer',
  CERTIFIED_INSTRUCTOR: 'HLV Chứng chỉ Quốc tế'
};

async function init() {
  const grid = document.getElementById('instructors-grid');
  try {
    const [insRes, schedRes] = await Promise.all([
      api.get('/api/instructors', { noAuth: true }),
      api.get('/api/schedules', { noAuth: true })
    ]);
    const instructors = insRes?.data || [];
    const schedules = schedRes?.data || [];

    if (!instructors.length) {
      grid.innerHTML = `<div class="empty-state" style="grid-column:1/-1;">Chưa có thông tin huấn luyện viên.</div>`;
      return;
    }

    grid.innerHTML = instructors.map((ins, idx) => {
      const myScheds = schedules.filter((s) => s.instructorId === ins.id).slice(0, 3);
      return `
        <article class="card card-hover">
          <div class="card-media">
            <img src="${escapeHtml(safeImageUrl(ins.avatarUrl, 'instructor', idx))}" alt="${escapeHtml(ins.fullName)}">
            <div class="card-badges-top">
              <span class="badge badge-light">${escapeHtml(ins.title || 'Yoga Instructor')}</span>
              <span class="badge badge-dark">${escapeHtml(LEVEL_LABELS[ins.level] || ins.level || 'HLV')}</span>
            </div>
          </div>
          <div class="card-body">
            <h3 class="card-title">${escapeHtml(ins.fullName)}</h3>
            <p class="text-sm" style="color:var(--color-primary);font-weight:600;margin-bottom:8px;">
              ${escapeHtml(ins.specialty)} • ${ins.experienceYears || 1} năm kinh nghiệm
            </p>
            <p class="text-sm mb-md">${escapeHtml(ins.bio || '')}</p>
            ${myScheds.length ? `
              <div style="background:var(--color-primary-tint);padding:12px;border-radius:10px;margin-bottom:14px;">
                <div class="text-xs text-muted" style="font-weight:600;margin-bottom:6px;">Lịch giảng dạy gần nhất:</div>
                ${myScheds.map((s) => `
                  <div class="text-xs" style="margin-bottom:4px;">
                    • <strong>${escapeHtml(s.className)}</strong> (${formatDate(s.scheduleDate)} ${s.startTime?.slice(0, 5)})
                  </div>
                `).join('')}
              </div>
            ` : ''}
            <div class="card-footer-single">
              <button type="button" class="btn btn-outline btn-sm btn-block" data-ins-consult="${escapeHtml(ins.fullName)}">
                Đăng ký tư vấn lớp của HLV này
              </button>
            </div>
          </div>
        </article>
      `;
    }).join('');

    grid.querySelectorAll('[data-ins-consult]').forEach((btn) => {
      btn.addEventListener('click', () => openConsultationModal(`Tư vấn lớp do ${btn.dataset.insConsult} giảng dạy`));
    });
  } catch (err) {
    grid.innerHTML = `<div class="alert alert-danger" style="grid-column:1/-1;">${escapeHtml(err.message)}</div>`;
  }
}

init();
