import { api, applyFormErrors } from '../api.js';
import { FALLBACK_IMAGES } from '../config.js';
import { isLoggedIn } from '../auth-state.js';
import { isFavorite, toggleFavorite } from '../favorites.js';
import {
  mountLayout,
  escapeHtml,
  formatVnd,
  formatDate,
  formatLabel,
  pickClassImage,
  safeImageUrl,
  renderRatingSummary,
  getHeartSvg,
  openConsultationModal,
  showToast
} from '../ui.js';

mountLayout('home');

let allClasses = [];
let ownedCoursesMap = new Map();
let selectedCategory = 'ALL';
let heroIdx = 0;
let heroTimer = null;

const DEFAULT_HERO_SLIDES = [
  {
    eyebrow: 'Không gian Yoga Chữa Lành & Đào Tạo Chuẩn Quốc Tế',
    title: 'Tìm lại sự cân bằng trong từng nhịp thở',
    summary: 'Đắm mình trong không gian tràn ngập ánh sáng tự nhiên. Trải nghiệm lớp Yoga trực tiếp tại phòng tập và hệ thống khóa học Online bài bản.',
    mediaUrl: FALLBACK_IMAGES.hero1,
    cta1: { label: 'Khám phá lớp trực tiếp', href: 'classes.html' },
    cta2: { label: 'Khóa học Yoga Online', href: 'courses.html' }
  },
  {
    eyebrow: 'Vinyasa Flow & Ashtanga • Năng lượng bứt phá',
    title: 'Đánh thức sức mạnh nội tại cùng lộ trình bài bản',
    summary: 'Chuỗi chuyển động liên hoàn hòa quyện cùng hơi thở, giúp giải phóng căng thẳng, tăng cường sức bền và sự dẻo dai toàn diện.',
    mediaUrl: FALLBACK_IMAGES.hero2,
    cta1: { label: 'Xem lịch khai giảng', href: 'classes.html#schedule' },
    cta2: { label: 'Đăng ký tư vấn lộ trình', action: 'consult' }
  },
  {
    eyebrow: 'Yin Yoga & Phục hồi cột sống • Dành cho người mới',
    title: 'Thư giãn sâu & Phục hồi tâm trí mỗi ngày',
    summary: 'Đăng ký ngay chuỗi 7 video Yoga nền tảng miễn phí cho người mới bắt đầu và dân văn phòng cần cải thiện cột sống, giấc ngủ.',
    mediaUrl: FALLBACK_IMAGES.hero3,
    cta1: { label: 'Nhận khóa 7 ngày miễn phí', action: 'free7' },
    cta2: { label: 'Đọc Blog & Video công khai', href: 'blog.html' }
  }
];

function renderHero(cmsHeroList) {
  const slides = DEFAULT_HERO_SLIDES.map((def, i) => {
    const cms = cmsHeroList?.[i];
    if (!cms) return def;
    return {
      ...def,
      title: cms.title || def.title,
      summary: cms.summary || cms.content || def.summary,
      mediaUrl: safeImageUrl(cms.mediaUrl, 'hero', i) === FALLBACK_IMAGES.hero1 ? def.mediaUrl : cms.mediaUrl
    };
  });

  const host = document.getElementById('hero-slides-host');
  const dotsHost = document.getElementById('hero-dots');

  host.innerHTML = slides.map((s, i) => `
    <div class="hero-slide ${i === 0 ? 'active' : ''}" data-slide="${i}">
      <img src="${escapeHtml(s.mediaUrl)}" alt="${escapeHtml(s.title)}" class="hero-slide-bg">
      <div class="hero-slide-overlay"></div>
      <div class="container">
        <div class="hero-content">
          <span class="hero-eyebrow">${escapeHtml(s.eyebrow)}</span>
          ${i === 0 ? `<h1>${escapeHtml(s.title)}</h1>` : `<h2>${escapeHtml(s.title)}</h2>`}
          <p>${escapeHtml(s.summary)}</p>
          <div class="flex flex-wrap gap-sm">
            ${s.cta1.href
              ? `<a href="${s.cta1.href}" class="btn btn-primary btn-lg">${escapeHtml(s.cta1.label)}</a>`
              : `<button type="button" class="btn btn-primary btn-lg" data-hero-action="${s.cta1.action}">${escapeHtml(s.cta1.label)}</button>`}
            ${s.cta2.href
              ? `<a href="${s.cta2.href}" class="btn btn-outline btn-lg" style="background:rgba(255,255,255,0.14);color:#fff;border-color:rgba(255,255,255,0.5);">${escapeHtml(s.cta2.label)}</a>`
              : `<button type="button" class="btn btn-outline btn-lg" style="background:rgba(255,255,255,0.14);color:#fff;border-color:rgba(255,255,255,0.5);" data-hero-action="${s.cta2.action}">${escapeHtml(s.cta2.label)}</button>`}
          </div>
        </div>
      </div>
    </div>
  `).join('');

  dotsHost.innerHTML = slides.map((_, i) => `
    <button type="button" class="hero-dot ${i === 0 ? 'active' : ''}" data-dot="${i}" aria-label="Slide ${i + 1}"></button>
  `).join('');

  const showSlide = (idx) => {
    heroIdx = (idx + slides.length) % slides.length;
    host.querySelectorAll('.hero-slide').forEach((el, i) => el.classList.toggle('active', i === heroIdx));
    dotsHost.querySelectorAll('.hero-dot').forEach((el, i) => el.classList.toggle('active', i === heroIdx));
  };

  document.getElementById('hero-prev').onclick = () => showSlide(heroIdx - 1);
  document.getElementById('hero-next').onclick = () => showSlide(heroIdx + 1);
  dotsHost.querySelectorAll('[data-dot]').forEach((d) => {
    d.addEventListener('click', () => showSlide(Number(d.dataset.dot)));
  });

  host.querySelectorAll('[data-hero-action]').forEach((btn) => {
    btn.addEventListener('click', () => {
      openConsultationModal('', btn.dataset.heroAction === 'free7' ? 'free7' : 'consult');
    });
  });

  clearInterval(heroTimer);
  heroTimer = setInterval(() => showSlide(heroIdx + 1), 6500);
}

function renderClassFilters() {
  const categories = ['ALL', ...new Set(allClasses.map((c) => c.category).filter(Boolean))];
  const host = document.getElementById('home-class-filters');
  host.innerHTML = categories.map((cat) => `
    <button type="button" class="filter-pill ${selectedCategory === cat ? 'active' : ''}" data-cat="${escapeHtml(cat)}">
      ${cat === 'ALL' ? `Tất cả lớp (${allClasses.length})` : escapeHtml(formatLabel(cat))}
    </button>
  `).join('');

  host.querySelectorAll('[data-cat]').forEach((btn) => {
    btn.addEventListener('click', () => {
      selectedCategory = btn.dataset.cat;
      renderClassFilters();
      renderClassesGrid();
    });
  });
}

function renderClassesGrid() {
  const grid = document.getElementById('home-classes-grid');
  const filtered = (selectedCategory === 'ALL'
    ? allClasses
    : allClasses.filter((c) => c.category === selectedCategory)
  ).slice(0, 6);

  if (!filtered.length) {
    grid.innerHTML = `<div class="empty-state" style="grid-column:1/-1;">Chưa có lớp học trực tiếp nào đang mở.</div>`;
    return;
  }

  grid.innerHTML = filtered.map((c) => {
    const img = pickClassImage(c.category);
    const fav = isFavorite('CLASS', c.id);
    return `
      <article class="card card-hover">
        <div class="card-media">
          <img src="${escapeHtml(img)}" alt="${escapeHtml(c.name)}">
          <div class="card-badges-top">
            <span class="badge badge-light">${escapeHtml(formatLabel(c.category))}</span>
            <span class="badge badge-dark">${escapeHtml(formatLabel(c.level))}</span>
          </div>
          <button type="button" class="fav-heart-btn ${fav ? 'active' : ''}" data-fav-class="${c.id}" title="Lưu lớp yêu thích">
            ${getHeartSvg(fav)}
          </button>
        </div>
        <div class="card-body">
          <div class="card-meta-row">
            <span>⏱ ${c.durationMinutes || 60} phút • ${escapeHtml(formatLabel(c.learningFormat, 'Tại phòng tập'))}</span>
            <span class="badge ${c.acceptingEnrollment ? 'badge-success' : 'badge-danger'}">
              ${c.acceptingEnrollment ? 'Đang tuyển sinh' : 'Ngừng tuyển sinh'}
            </span>
          </div>
          <h3 class="card-title">${escapeHtml(c.name)}</h3>
          <p class="text-sm text-muted mb-sm">
            👤 ${escapeHtml(c.instructorName || 'Đội ngũ HLV ZenflowYOGA')} • Học phí: <strong>${escapeHtml(c.contactForPrice ? 'Liên hệ' : formatVnd(c.fee))}</strong>
          </p>
          <p class="card-desc">${escapeHtml(c.description || '')}</p>
          <div class="card-footer-actions">
            <a href="classes.html?id=${c.id}" class="btn btn-outline btn-sm">Xem chi tiết</a>
            <button type="button" class="btn btn-primary btn-sm" data-consult-class="${escapeHtml(c.name)}" ${c.acceptingEnrollment ? '' : 'disabled'}>
              ${c.acceptingEnrollment ? 'Đăng ký tư vấn' : 'Đã ngừng nhận'}
            </button>
          </div>
        </div>
      </article>
    `;
  }).join('');

  grid.querySelectorAll('[data-consult-class]').forEach((btn) => {
    btn.addEventListener('click', () => openConsultationModal(`Lớp trực tiếp: ${btn.dataset.consultClass}`));
  });

  grid.querySelectorAll('[data-fav-class]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const cls = allClasses.find((x) => String(x.id) === btn.dataset.favClass);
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
      showToast(added ? 'Đã lưu vào danh sách yêu thích' : 'Đã bỏ lưu lớp yêu thích');
    });
  });
}

function renderCoursesGrid(courses) {
  const grid = document.getElementById('home-courses-grid');
  if (!courses?.length) {
    grid.innerHTML = `<div class="empty-state" style="grid-column:1/-1;">Chưa có khóa học Online nào được xuất bản.</div>`;
    return;
  }

  grid.innerHTML = courses.slice(0, 6).map((c, idx) => {
    const img = safeImageUrl(c.thumbnailUrl, 'course', c.id || idx);
    const fav = isFavorite('COURSE', c.id);
    const owned = ownedCoursesMap.get(c.id);
    const hasSale = c.salePrice && c.price && Number(c.salePrice) < Number(c.price);
    return `
      <article class="card card-hover">
        <div class="card-media">
          <img src="${escapeHtml(img)}" alt="${escapeHtml(c.title)}">
          <div class="card-badges-top">
            <span class="badge badge-light">${escapeHtml(formatLabel(c.category))}</span>
            ${owned
              ? `<span class="badge badge-success">✓ Đã mở khóa</span>`
              : `<span class="badge badge-dark">${escapeHtml(c.accessDisplay)}</span>`}
          </div>
          <button type="button" class="fav-heart-btn ${fav ? 'active' : ''}" data-fav-course="${c.id}" title="Lưu khóa học yêu thích">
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
            <a href="courses.html?id=${c.id}" class="btn btn-outline btn-sm">Xem chi tiết</a>
            ${owned
              ? `<a href="course-learn.html?courseId=${c.id}" class="btn btn-primary btn-sm">▶ Vào học ngay</a>`
              : `<a href="courses.html?buy=${c.id}" class="btn btn-primary btn-sm">${c.purchasable ? 'Đặt mua ngay' : 'Đăng ký tư vấn'}</a>`}
          </div>
        </div>
      </article>
    `;
  }).join('');

  grid.querySelectorAll('[data-fav-course]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const course = courses.find((x) => String(x.id) === btn.dataset.favCourse);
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

function renderInstructors(instructors) {
  const grid = document.getElementById('home-instructors-grid');
  if (!instructors?.length) {
    grid.innerHTML = `<div class="empty-state" style="grid-column:1/-1;">Đang cập nhật đội ngũ huấn luyện viên.</div>`;
    return;
  }
  grid.innerHTML = instructors.slice(0, 3).map((ins, idx) => `
    <article class="card card-hover">
      <div class="card-media">
        <img src="${escapeHtml(safeImageUrl(ins.avatarUrl, 'instructor', idx))}" alt="${escapeHtml(ins.fullName)}">
        <div class="card-badges-top">
          <span class="badge badge-light">${escapeHtml(ins.title || ins.level || 'Yoga Instructor')}</span>
        </div>
      </div>
      <div class="card-body">
        <h3 class="card-title">${escapeHtml(ins.fullName)}</h3>
        <p class="text-sm" style="color:var(--color-primary);font-weight:600;margin-bottom:8px;">
          ${escapeHtml(ins.specialty)} • ${ins.experienceYears || 1} năm kinh nghiệm
        </p>
        <p class="card-desc mb-0">${escapeHtml(ins.bio || '')}</p>
      </div>
    </article>
  `).join('');
}

function renderPosts(posts) {
  const grid = document.getElementById('home-posts-grid');
  if (!posts?.length) {
    grid.innerHTML = `<div class="empty-state" style="grid-column:1/-1;">Chưa có bài viết công khai nào.</div>`;
    return;
  }
  grid.innerHTML = posts.slice(0, 3).map((p, idx) => `
    <article class="card card-hover">
      <div class="card-media">
        <img src="${escapeHtml(safeImageUrl(p.thumbnailUrl, 'blog', p.id || idx))}" alt="${escapeHtml(p.title)}">
        <div class="card-badges-top">
          <span class="badge ${p.category === 'VIDEO_PUBLIC' ? 'badge-warning' : 'badge-light'}">
            ${p.category === 'VIDEO_PUBLIC' ? '▶ Video công khai' : escapeHtml(formatLabel(p.category))}
          </span>
        </div>
      </div>
      <div class="card-body">
        <div class="card-meta-row">
          <span>✍️ ${escapeHtml(p.authorName)}</span>
          <span>${formatDate(p.publishedAt || p.createdAt)}</span>
        </div>
        <h3 class="card-title">${escapeHtml(p.title)}</h3>
        <p class="card-desc">${escapeHtml(p.summary || '')}</p>
        <div class="card-footer-single">
          <a href="blog.html?slug=${encodeURIComponent(p.slug)}" class="btn btn-outline btn-sm btn-block">
            ${p.videoUrl ? 'Xem video & hướng dẫn' : 'Đọc bài viết'}
          </a>
        </div>
      </div>
    </article>
  `).join('');
}

async function loadPromotionsBanner() {
  const host = document.getElementById('home-promo-bar');
  try {
    const res = await api.get('/api/promotions/active', { noAuth: true });
    const promos = res?.data || [];
    if (!promos.length) return;
    host.innerHTML = `
      <div class="alert alert-success flex-between flex-wrap" style="margin-bottom:24px;">
        <div>
          <strong>🎉 Ưu đãi đang áp dụng:</strong>
          ${promos.map((p) => `<span class="badge badge-light" style="margin-left:6px;">Mã <strong>${escapeHtml(p.code)}</strong> – ${escapeHtml(p.title)}</span>`).join('')}
        </div>
        <a href="courses.html" class="btn btn-sm btn-primary">Áp mã khi mua khóa</a>
      </div>
    `;
  } catch {
    // Ignore optional promo bar failure
  }
}

async function initHome() {
  try {
    const [res, enrollRes] = await Promise.all([
      api.get('/api/site/home', { noAuth: true }),
      isLoggedIn() ? api.get('/api/enrollments/my', { auth: true, skipUnauthorizedRedirect: true }).catch(() => null) : Promise.resolve(null)
    ]);
    ownedCoursesMap = new Map();
    for (const e of (enrollRes?.data || [])) {
      if ((e.status || '').toUpperCase() === 'ACTIVE') {
        ownedCoursesMap.set(e.courseId, e);
      }
    }
    const data = res?.data || {};
    renderHero(data.heroAndHighlights || []);
    allClasses = data.featuredClasses || [];
    renderClassFilters();
    renderClassesGrid();
    renderCoursesGrid(data.featuredOnlineCourses || []);
    renderInstructors(data.instructors || []);
    renderPosts(data.latestPosts || []);
  } catch (err) {
    renderHero([]);
    document.getElementById('home-classes-grid').innerHTML = `
      <div class="alert alert-danger" style="grid-column:1/-1;">${escapeHtml(err.message)}</div>
    `;
  }
  loadPromotionsBanner();
}

// Home inline Free 7-Day Course Form (SRS 2.5)
document.getElementById('home-free7-form')?.addEventListener('submit', async (e) => {
  e.preventDefault();
  const form = e.target;
  const alertBox = document.getElementById('home-free7-alert');
  alertBox.innerHTML = '';
  const fd = new FormData(form);
  const btn = form.querySelector('button[type="submit"]');
  btn.disabled = true;
  try {
    const res = await api.post('/api/free-courses/7-days/register', {
      fullName: fd.get('fullName')?.trim(),
      email: fd.get('email')?.trim(),
      phone: fd.get('phone')?.trim() || null,
      source: 'HOME_BANNER',
      consentGiven: true
    }, { noAuth: true });
    alertBox.innerHTML = `<div class="alert alert-success">${escapeHtml(res.message || 'Đăng ký thành công!')}</div>`;
    form.reset();
    showToast('Đã gửi chuỗi 7 video miễn phí về email của bạn!', 'success');
  } catch (err) {
    applyFormErrors(form, err);
    alertBox.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
  } finally {
    btn.disabled = false;
  }
});

initHome();
