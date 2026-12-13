import { api, applyFormErrors } from '../api.js';
import { mountLayout, escapeHtml, formatLabel, openConsultationModal, showToast } from '../ui.js';

mountLayout('about');

async function init() {
  try {
    const [pagesRes, svcRes, recRes, contactRes] = await Promise.allSettled([
      api.get('/api/site/pages', { noAuth: true }),
      api.get('/api/site/services', { noAuth: true }),
      api.get('/api/site/recruitment', { noAuth: true }),
      api.get('/api/site/contact-info', { noAuth: true })
    ]);

    const pages = pagesRes.status === 'fulfilled' ? (pagesRes.value?.data || []) : [];
    const aboutItems = pages.filter((p) => ['ABOUT', 'VISION_MISSION', 'FOUNDER', 'HISTORY', 'COMMUNITY'].includes(p.sectionType));
    const aboutGrid = document.getElementById('about-cms-grid');
    aboutGrid.innerHTML = aboutItems.length
      ? aboutItems.map((p) => `
          <article class="panel-card">
            <span class="badge badge-primary mb-sm">${escapeHtml(formatLabel(p.sectionType))}</span>
            <h3>${escapeHtml(p.title)}</h3>
            ${p.summary ? `<p style="font-weight:600;">${escapeHtml(p.summary)}</p>` : ''}
            <p class="mb-0" style="white-space:pre-line;">${escapeHtml(p.content)}</p>
          </article>
        `).join('')
      : `<div class="empty-state" style="grid-column:1/-1;">Nội dung giới thiệu đang được cập nhật từ CMS.</div>`;

    const services = svcRes.status === 'fulfilled' ? (svcRes.value?.data || []) : [];
    const svcGrid = document.getElementById('services-grid');
    svcGrid.innerHTML = services.length
      ? services.map((s) => `
          <article class="panel-card flex" style="flex-direction:column;">
            <h3>${escapeHtml(s.title)}</h3>
            <p class="text-sm" style="white-space:pre-line;flex:1;">${escapeHtml(s.summary || s.content)}</p>
            <button type="button" class="btn btn-outline btn-sm mt-sm" data-svc-consult="${escapeHtml(s.title)}">Nhận tư vấn dịch vụ</button>
          </article>
        `).join('')
      : `<div class="empty-state" style="grid-column:1/-1;">Danh sách dịch vụ đang được cập nhật.</div>`;

    svcGrid.querySelectorAll('[data-svc-consult]').forEach((btn) => {
      btn.addEventListener('click', () => openConsultationModal(`Dịch vụ: ${btn.dataset.svcConsult}`));
    });

    const jobs = recRes.status === 'fulfilled' ? (recRes.value?.data || []) : [];
    const recList = document.getElementById('recruitment-list');
    recList.innerHTML = jobs.length
      ? jobs.map((j) => `
          <div class="panel-card">
            <div class="flex-between mb-sm">
              <h4 class="mb-0">${escapeHtml(j.title)}</h4>
              <button type="button" class="btn btn-ghost btn-sm" data-fill-pos="${escapeHtml(j.title)}">Ứng tuyển →</button>
            </div>
            <p class="text-sm mb-0" style="white-space:pre-line;">${escapeHtml(j.summary || j.content)}</p>
          </div>
        `).join('')
      : `<div class="empty-state">Hiện chưa có tin tuyển dụng mở. Bạn vẫn có thể gửi hồ sơ dự tuyển bên cạnh.</div>`;

    recList.querySelectorAll('[data-fill-pos]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const input = document.getElementById('apply-position-input');
        input.value = btn.dataset.fillPos;
        input.focus();
      });
    });

    const contactInfo = contactRes.status === 'fulfilled' ? contactRes.value?.data : null;
    const contactCard = document.getElementById('contact-info-card');
    if (contactInfo) {
      contactCard.innerHTML = `
        <h3>${escapeHtml(contactInfo.title)}</h3>
        ${contactInfo.summary ? `<p>${escapeHtml(contactInfo.summary)}</p>` : ''}
        <div style="white-space:pre-line;line-height:1.8;">${escapeHtml(contactInfo.content)}</div>
      `;
    } else {
      contactCard.innerHTML = `
        <h3>ZenflowYOGA Studio</h3>
        <p class="mb-sm">📍 128 Đường Hoa Sứ, Phú Nhuận, TP.HCM</p>
        <p class="mb-sm">📞 Hotline: 028 3899 6868</p>
        <p class="mb-0">⏰ Mở cửa: 05:30 – 21:30 (Thứ 2 – CN)</p>
      `;
    }
  } catch (err) {
    showToast(err.message, 'error');
  }
}

document.getElementById('recruitment-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const form = e.target;
  const alertBox = document.getElementById('recruitment-alert');
  alertBox.innerHTML = '';
  const fd = new FormData(form);
  const btn = form.querySelector('button[type="submit"]');
  btn.disabled = true;
  try {
    const res = await api.post('/api/recruitment/apply', {
      fullName: fd.get('fullName')?.trim(),
      email: fd.get('email')?.trim(),
      phone: fd.get('phone')?.trim(),
      position: fd.get('position')?.trim(),
      message: fd.get('message')?.trim() || null
    }, { noAuth: true });
    alertBox.innerHTML = `<div class="alert alert-success">${escapeHtml(res.message || 'Đã gửi hồ sơ ứng tuyển thành công!')}</div>`;
    form.reset();
    showToast('Đã tiếp nhận hồ sơ ứng tuyển!', 'success');
  } catch (err) {
    applyFormErrors(form, err);
    alertBox.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
  } finally {
    btn.disabled = false;
  }
});

document.getElementById('contact-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const form = e.target;
  const alertBox = document.getElementById('contact-alert');
  alertBox.innerHTML = '';
  const fd = new FormData(form);
  const btn = form.querySelector('button[type="submit"]');
  btn.disabled = true;
  try {
    const res = await api.post('/api/contacts', {
      fullName: fd.get('fullName')?.trim(),
      email: fd.get('email')?.trim() || null,
      phone: fd.get('phone')?.trim() || null,
      subject: fd.get('subject')?.trim() || null,
      message: fd.get('message')?.trim(),
      source: 'CONTACT_PAGE'
    }, { noAuth: true });
    alertBox.innerHTML = `<div class="alert alert-success">${escapeHtml(res.message || 'Đã gửi yêu cầu liên hệ thành công!')}</div>`;
    form.reset();
    showToast('Đã gửi yêu cầu liên hệ thành công!', 'success');
  } catch (err) {
    applyFormErrors(form, err);
    alertBox.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
  } finally {
    btn.disabled = false;
  }
});

init();
