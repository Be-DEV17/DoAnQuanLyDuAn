import { api } from '../api.js';
import { isLoggedIn } from '../auth-state.js';
import { isFavorite, toggleFavorite } from '../favorites.js';
import { openCheckoutDrawer } from '../checkout-drawer.js';
import {
  mountLayout,
  escapeHtml,
  formatVnd,
  formatDateTime,
  formatDuration,
  formatLabel,
  formatModuleTitle,
  safeImageUrl,
  renderRatingSummary,
  getHeartSvg,
  openConsultationModal,
  showToast
} from '../ui.js';

mountLayout('courses');

let coursesList = [];
let ownedMap = new Map(); // courseId -> EnrollmentDto (ACTIVE only)

async function refreshOwnedEnrollments() {
  ownedMap = new Map();
  if (!isLoggedIn()) return;
  try {
    const res = await api.get('/api/enrollments/my', { auth: true, skipUnauthorizedRedirect: true });
    for (const e of (res?.data || [])) {
      if ((e.status || '').toUpperCase() === 'ACTIVE') {
        ownedMap.set(e.courseId, e);
      }
    }
  } catch { /* ignore */ }
}

function renderCourses(list) {
  const grid = document.getElementById('courses-grid');
  if (!list.length) {
    grid.innerHTML = `<div class="empty-state" style="grid-column:1/-1;">Không tìm thấy khóa học Online nào phù hợp.</div>`;
    return;
  }

  grid.innerHTML = list.map((c, idx) => {
    const img = safeImageUrl(c.thumbnailUrl, 'course', c.id || idx);
    const fav = isFavorite('COURSE', c.id);
    const owned = ownedMap.get(c.id);
    const hasSale = c.salePrice && c.price && Number(c.salePrice) < Number(c.price);
    return `
      <article class="card card-hover">
        <div class="card-media">
          <img src="${escapeHtml(img)}" alt="${escapeHtml(c.title)}">
          <div class="card-badges-top">
            <span class="badge badge-light">${escapeHtml(formatLabel(c.category))}</span>
            ${owned
              ? `<span class="badge badge-success">✓ Đã mở khóa (${owned.progressPercent || 0}%)</span>`
              : `<span class="badge badge-dark">${escapeHtml(c.accessDisplay)}</span>`}
          </div>
          <button type="button" class="fav-heart-btn ${fav ? 'active' : ''}" data-fav-id="${c.id}" title="Lưu khóa học yêu thích">
            ${getHeartSvg(fav)}
          </button>
        </div>
        <div class="card-body">
          <div class="card-meta-row">
            <span>🎓 ${escapeHtml(c.instructorName || 'HLV ZenflowYOGA')}</span>
            ${renderRatingSummary(c.averageRating, c.reviewCount)}
          </div>
          <h3 class="card-title">${escapeHtml(c.title)}</h3>
          <p class="card-desc">${escapeHtml(c.summary || '')}</p>
          <div class="price-block">
            <span class="price-current">${c.contactForPrice ? 'Liên hệ' : formatVnd(c.effectivePrice)}</span>
            ${hasSale ? `<span class="price-original">${formatVnd(c.price)}</span>` : ''}
          </div>
          <div class="card-footer-actions">
            <button type="button" class="btn btn-outline btn-sm" data-detail-id="${c.id}">Xem chi tiết</button>
            ${owned
              ? `<a href="course-learn.html?courseId=${c.id}" class="btn btn-primary btn-sm">▶ Vào học ngay</a>`
              : (c.purchasable
                ? `<button type="button" class="btn btn-primary btn-sm" data-buy-id="${c.id}">Đặt mua ngay</button>`
                : `<button type="button" class="btn btn-primary btn-sm" data-consult-title="${escapeHtml(c.title)}">Liên hệ tư vấn</button>`)}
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
      if (course) {
        openCheckoutDrawer(course, {
          onSuccess: async () => {
            await refreshOwnedEnrollments();
            await loadCourses();
          }
        });
      }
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
    const owned = ownedMap.get(c.id);

    const [reviewsRes, eligRes] = await Promise.all([
      api.get(`/api/courses/${c.id}/reviews`, { noAuth: true }).catch(() => ({ data: { totalReviews: 0, reviews: [] } })),
      isLoggedIn()
        ? api.get(`/api/courses/${c.id}/reviews/eligibility`, { auth: true, skipUnauthorizedRedirect: true }).catch(() => null)
        : Promise.resolve(null)
    ]);

    const revData = reviewsRes?.data || { averageRating: null, totalReviews: 0, reviews: [] };
    const elig = eligRes?.data || null;

    const backdrop = document.createElement('div');
    backdrop.id = 'course-detail-modal';
    backdrop.className = 'modal-backdrop';
    backdrop.innerHTML = `
      <div class="modal-box modal-lg">
        <div class="modal-header">
          <div>
            <div class="flex gap-sm flex-wrap mb-sm">
              <span class="badge badge-primary">${escapeHtml(formatLabel(c.category))}</span>
              <span class="badge badge-neutral">${escapeHtml(c.accessDisplay)}</span>
              <span class="badge badge-info">${outline.length} chương • ${totalLessons} bài học</span>
              ${owned ? `<span class="badge badge-success">✓ Đã thanh toán & mở khóa</span>` : ''}
            </div>
            <h2 class="mb-0">${escapeHtml(c.title)}</h2>
          </div>
          <button type="button" class="modal-close" id="close-course-detail">×</button>
        </div>

        <img src="${escapeHtml(safeImageUrl(c.thumbnailUrl, 'course', c.id))}" alt="${escapeHtml(c.title)}"
             style="width:100%;height:230px;object-fit:cover;border-radius:14px;margin-bottom:18px;">

        <div class="flex-between flex-wrap gap-md mb-md" style="background:var(--color-primary-tint);padding:16px 20px;border-radius:14px;">
          <div>
            <div class="text-xs text-muted">${owned ? `Tiến độ học hiện tại: ${owned.progressPercent || 0}%` : 'Học phí trọn khóa'}</div>
            <div class="price-block" style="margin:2px 0 0;">
              <span class="price-current">${c.contactForPrice ? 'Liên hệ' : formatVnd(c.effectivePrice)}</span>
              ${c.salePrice && c.price && Number(c.salePrice) < Number(c.price) ? `<span class="price-original">${formatVnd(c.price)}</span>` : ''}
            </div>
          </div>
          ${owned
            ? `<a href="course-learn.html?courseId=${c.id}" class="btn btn-primary">▶ Vào học ngay</a>`
            : (c.purchasable
              ? `<button type="button" class="btn btn-primary" id="detail-buy-btn">Đặt mua & Thanh toán</button>`
              : `<button type="button" class="btn btn-primary" id="detail-consult-btn">Đăng ký tư vấn</button>`)}
        </div>

        <p style="white-space:pre-line;">${escapeHtml(detail.description || c.summary || '')}</p>

        ${c.introVideoUrl ? `
          <div class="alert alert-info">
            🎬 <strong>Video giới thiệu khóa học:</strong>
            <a href="${escapeHtml(c.introVideoUrl)}" target="_blank" rel="noopener" style="text-decoration:underline;margin-left:6px;">Mở video giới thiệu ↗</a>
          </div>
        ` : ''}

        <h3 class="mt-md mb-sm">Mục lục chương trình học</h3>
        <div class="curriculum-box mb-lg">
          ${outline.length ? outline.map((m, idx) => `
            <div class="module-header">${escapeHtml(formatModuleTitle(m.title, idx))}</div>
            ${(m.lessons || []).map((ls) => {
              const unlocked = Boolean(owned || ls.previewFree);
              const href = owned
                ? `course-learn.html?courseId=${c.id}&lessonId=${ls.id}`
                : '';
              return unlocked && href
                ? `<a href="${href}" class="lesson-item">
                     <span>🔓 ${escapeHtml(ls.title)}</span>
                     <span class="text-xs text-muted">${formatDuration(ls.durationSeconds)} • Bấm để học</span>
                   </a>`
                : `<div class="lesson-item" style="cursor:default;">
                     <span>${unlocked ? '🔓' : '🔒'} ${escapeHtml(ls.title)}</span>
                     <span class="text-xs text-muted">${formatDuration(ls.durationSeconds)} ${ls.previewFree ? '• Học thử' : ''}</span>
                   </div>`;
            }).join('')}
          `).join('') : '<div class="empty-state">Mục lục bài học đang được cập nhật.</div>'}
        </div>

        <!-- Real-Data Course Reviews Section (Ý 2) -->
        <div style="border-top:1px solid var(--color-border);padding-top:20px;">
          <div class="flex-between flex-wrap gap-sm mb-md">
            <div>
              <h3 class="mb-0">Đánh giá thực tế từ học viên</h3>
              <div class="mt-sm">${renderRatingSummary(revData.averageRating, revData.totalReviews)}</div>
            </div>
          </div>

          <div id="review-form-container" class="mb-md">
            ${renderReviewFormSection(elig, c.id)}
          </div>

          <div id="reviews-list-host" class="flex" style="flex-direction:column;gap:10px;">
            ${renderReviewsList(revData.reviews)}
          </div>
        </div>
      </div>
    `;

    backdrop.addEventListener('click', (e) => { if (e.target === backdrop) backdrop.remove(); });
    backdrop.querySelector('#close-course-detail').addEventListener('click', () => backdrop.remove());
    backdrop.querySelector('#detail-buy-btn')?.addEventListener('click', () => {
      backdrop.remove();
      openCheckoutDrawer(c, {
        onSuccess: async () => {
          await refreshOwnedEnrollments();
          await loadCourses();
        }
      });
    });
    backdrop.querySelector('#detail-consult-btn')?.addEventListener('click', () => {
      backdrop.remove();
      openConsultationModal(`Khóa Online: ${c.title}`);
    });

    bindReviewForm(backdrop, c.id);
    document.body.appendChild(backdrop);
  } catch (err) {
    showToast(err.message, 'error');
  }
}

function renderReviewFormSection(elig, courseId) {
  if (!isLoggedIn()) {
    return `<div class="alert alert-info text-sm">Đăng nhập bằng tài khoản đã mua & tham gia học khóa này để gửi đánh giá thực tế.</div>`;
  }
  if (!elig || !elig.eligible) {
    return `<div class="alert alert-warning text-sm">${escapeHtml(elig?.reason || 'Bạn cần mua khóa học và tham gia học ít nhất 1 bài để gửi đánh giá thực tế.')}</div>`;
  }
  const currentRating = elig.existingReview?.rating || 5;
  const currentComment = elig.existingReview?.comment || '';
  return `
    <form id="course-review-form" class="panel-card" style="background:var(--color-primary-tint);">
      <h4 class="mb-sm">${elig.existingReview ? 'Cập nhật đánh giá của bạn' : 'Gửi đánh giá thực tế của bạn'}</h4>
      <div class="form-group">
        <label class="form-label">Chọn mức độ hài lòng *</label>
        <div class="flex gap-sm" id="star-picker">
          ${[1, 2, 3, 4, 5].map((n) => `
            <button type="button" class="filter-pill ${n <= currentRating ? 'active' : ''}" data-star="${n}" style="padding:6px 12px;">${n} ★</button>
          `).join('')}
        </div>
        <input type="hidden" name="rating" id="review-rating-input" value="${currentRating}">
      </div>
      <div class="form-group">
        <label class="form-label">Nhận xét thực tế sau khi tham gia học</label>
        <textarea class="form-textarea" name="comment" style="min-height:74px;" placeholder="Chia sẻ trải nghiệm thực tế của bạn về giáo trình và giảng viên...">${escapeHtml(currentComment)}</textarea>
      </div>
      <button type="submit" class="btn btn-primary btn-sm">Lưu đánh giá thực tế</button>
    </form>
  `;
}

function renderReviewsList(reviews) {
  if (!reviews || !reviews.length) {
    return `<div class="empty-state" style="padding:24px;">Chưa có đánh giá thực tế nào. Đánh giá chỉ được ghi nhận khi học viên đã mua và tham gia học khóa này.</div>`;
  }
  return reviews.map((r) => `
    <div class="panel-card" style="padding:14px 16px;">
      <div class="flex-between mb-sm">
        <strong>${escapeHtml(r.userName)}</strong>
        <span style="color:#C97A1B;font-weight:700;">${'★'.repeat(r.rating)}${'☆'.repeat(5 - r.rating)}</span>
      </div>
      ${r.comment ? `<p class="text-sm mb-sm">${escapeHtml(r.comment)}</p>` : ''}
      <span class="text-xs text-muted">${formatDateTime(r.updatedAt || r.createdAt)}</span>
    </div>
  `).join('');
}

function bindReviewForm(backdrop, courseId) {
  const form = backdrop.querySelector('#course-review-form');
  if (!form) return;
  const ratingInput = form.querySelector('#review-rating-input');
  form.querySelectorAll('[data-star]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const val = Number(btn.dataset.star);
      ratingInput.value = String(val);
      form.querySelectorAll('[data-star]').forEach((b) => {
        b.classList.toggle('active', Number(b.dataset.star) <= val);
      });
    });
  });

  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    const fd = new FormData(form);
    const btn = form.querySelector('button[type="submit"]');
    btn.disabled = true;
    try {
      await api.post(`/api/courses/${courseId}/reviews`, {
        rating: Number(fd.get('rating') || 5),
        comment: fd.get('comment')?.trim() || ''
      }, { auth: true });
      showToast('Đã lưu đánh giá thực tế thành công!', 'success');
      await loadCourses();
      openCourseDetailModal(courseId);
    } catch (err) {
      showToast(err.message, 'error');
      btn.disabled = false;
    }
  });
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
  await refreshOwnedEnrollments();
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
    if (target) {
      if (ownedMap.has(target.id)) {
        window.location.href = `course-learn.html?courseId=${target.id}`;
      } else {
        openCheckoutDrawer(target, {
          onSuccess: async () => {
            await refreshOwnedEnrollments();
            await loadCourses();
          }
        });
      }
    }
  }
}

document.getElementById('course-search-btn').addEventListener('click', loadCourses);
document.getElementById('course-category').addEventListener('change', loadCourses);
document.getElementById('course-search').addEventListener('keydown', (e) => {
  if (e.key === 'Enter') loadCourses();
});

init();
