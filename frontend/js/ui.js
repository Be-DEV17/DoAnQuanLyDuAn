import { API_BASE_URL, ROLE_LABELS, FALLBACK_IMAGES, CLASS_CATEGORY_IMAGES } from './config.js';
import { getUser, isLoggedIn, isBackofficeUser, performLogout } from './auth-state.js';
import { getFavorites, removeFavorite } from './favorites.js';
import { api, applyFormErrors } from './api.js';
import { mountChatbotWidget } from './chatbot-widget.js';

export function escapeHtml(str) {
  if (str === null || str === undefined) return '';
  return String(str)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

export function formatVnd(amount) {
  if (amount === null || amount === undefined || amount === '') return 'Liên hệ';
  const num = Number(amount);
  if (Number.isNaN(num)) return String(amount);
  return new Intl.NumberFormat('vi-VN').format(num) + 'đ';
}

export function formatDate(dateStr) {
  if (!dateStr) return '—';
  const d = new Date(dateStr);
  if (Number.isNaN(d.getTime())) return String(dateStr);
  return d.toLocaleDateString('vi-VN', { day: '2-digit', month: '2-digit', year: 'numeric' });
}

export function formatDateTime(dateStr) {
  if (!dateStr) return '—';
  const d = new Date(dateStr);
  if (Number.isNaN(d.getTime())) return String(dateStr);
  return d.toLocaleString('vi-VN', {
    day: '2-digit', month: '2-digit', year: 'numeric',
    hour: '2-digit', minute: '2-digit'
  });
}

export function formatDuration(seconds) {
  if (!seconds && seconds !== 0) return '—';
  const mins = Math.floor(seconds / 60);
  const secs = seconds % 60;
  return `${mins}:${String(secs).padStart(2, '0')}`;
}

export function pickClassImage(category) {
  if (!category) return FALLBACK_IMAGES.classDefault;
  const key = category.toUpperCase();
  for (const [k, url] of Object.entries(CLASS_CATEGORY_IMAGES)) {
    if (key.includes(k)) return url;
  }
  return FALLBACK_IMAGES.classDefault;
}

const COURSE_GALLERY = [
  'https://images.unsplash.com/photo-1544367567-0f2fcb009e0b?auto=format&fit=crop&w=800&q=80',
  'https://images.unsplash.com/photo-1506126613408-eca07ce68773?auto=format&fit=crop&w=800&q=80',
  'https://images.unsplash.com/photo-1599901860904-17e6ed7083a0?auto=format&fit=crop&w=800&q=80',
  'https://images.unsplash.com/photo-1575052814086-f385e2e2ad1b?auto=format&fit=crop&w=800&q=80',
  'https://images.unsplash.com/photo-1552196563-55cd4e45efb3?auto=format&fit=crop&w=800&q=80',
  'https://images.unsplash.com/photo-1593811167562-9cef47bfc4d7?auto=format&fit=crop&w=800&q=80'
];

export function resolveMediaUrl(url) {
  if (!url) return '';
  if (/^https?:\/\//i.test(url)) return url;
  if (url.startsWith('/')) return `${API_BASE_URL}${url}`;
  return `${API_BASE_URL}/${url}`;
}

export function safeImageUrl(url, fallbackType = 'course', seedIndex = 0) {
  const isPlaceholder = !url || /cdn\.yogadaily\.vn|example\.com/i.test(url);
  if (!isPlaceholder) return resolveMediaUrl(url);
  if (fallbackType === 'hero') return FALLBACK_IMAGES.hero1;
  if (fallbackType === 'instructor') return FALLBACK_IMAGES.instructorDefault;
  if (fallbackType === 'blog') {
    return COURSE_GALLERY[(Math.abs(Number(seedIndex) || 0) + 2) % COURSE_GALLERY.length];
  }
  return COURSE_GALLERY[Math.abs(Number(seedIndex) || 0) % COURSE_GALLERY.length];
}

export function renderRatingSummary(avgRating, reviewCount) {
  const count = Number(reviewCount || 0);
  if (!count || avgRating === null || avgRating === undefined) {
    return `<span class="text-xs text-muted">☆ Chưa có đánh giá</span>`;
  }
  const avg = Number(avgRating).toFixed(1);
  return `<span class="text-xs" style="color:#C97A1B;font-weight:600;">★ ${avg} <span class="text-muted" style="font-weight:400;">(${count} đánh giá)</span></span>`;
}

export function formatModuleTitle(title, index) {
  const clean = (title || '').trim();
  if (/^chương\s+\d+/i.test(clean)) return clean;
  return `Chương ${index + 1}: ${clean}`;
}

const HUMAN_LABELS = {
  // Danh mục lớp & khóa học
  YOGA_CO_BAN: 'Yoga Cơ bản',
  TRI_LIEU: 'Yoga Trị liệu',
  TRI_LIEU_PHUC_HOI: 'Trị liệu & Phục hồi',
  DAO_TAO_HLV: 'Đào tạo HLV',
  CHUYEN_DE: 'Chuyên đề Yoga',
  GIAM_CAN: 'Giảm cân & Săn chắc',
  HATHA: 'Hatha Yoga',
  VINYASA: 'Vinyasa Flow',
  YIN: 'Yin Yoga',
  ASHTANGA: 'Ashtanga Yoga',
  THERAPY: 'Yoga Trị liệu',
  PRENATAL: 'Yoga Bầu',
  // Trình độ
  BEGINNER: 'Cơ bản',
  INTERMEDIATE: 'Trung cấp',
  ADVANCED: 'Nâng cao',
  ALL_LEVELS: 'Mọi trình độ',
  ALL: 'Mọi trình độ',
  MASTER: 'Master Trainer',
  SENIOR_TRAINER: 'HLV Cao cấp',
  CERTIFIED_INSTRUCTOR: 'HLV Chứng chỉ Quốc tế',
  // Hình thức học
  OFFLINE: 'Tại phòng tập',
  ONLINE: 'Học trực tuyến',
  HYBRID: 'Kết hợp (Trực tiếp & Online)',
  // Chuyên mục Blog & CMS
  BLOG_YOGA: 'Blog Yoga',
  VIDEO_PUBLIC: 'Video công khai',
  NGHE_THUAT_SONG: 'Nghệ thuật sống',
  SUC_KHOE_CONG_DONG: 'Sức khỏe cộng đồng',
  NEWS: 'Tin tức & Sự kiện',
  HOME: 'Trang chủ',
  ABOUT: 'Về chúng tôi',
  VISION_MISSION: 'Tầm nhìn & Sứ mệnh',
  FOUNDER: 'Người sáng lập',
  HISTORY: 'Lịch sử hình thành',
  SERVICE: 'Dịch vụ',
  COMMUNITY: 'Cộng đồng',
  RECRUITMENT: 'Tuyển dụng',
  CONTACT_INFO: 'Thông tin liên hệ',
  // Thanh toán, Lead & Nguồn cấp quyền
  ONLINE_GATEWAY: 'Cổng thanh toán Online',
  BANK_TRANSFER: 'Chuyển khoản ngân hàng',
  CASH: 'Tiền mặt tại quầy',
  CONSULTATION: 'Tư vấn khóa học',
  FREE_7_DAYS: 'Khóa miễn phí 7 ngày',
  CONTACT: 'Liên hệ',
  ORDER: 'Đặt mua khóa học',
  ONLINE_PAYMENT: 'Thanh toán Online',
  MANUAL_PAYMENT: 'Chuyển khoản đã duyệt',
  ACTIVATION_CODE: 'Mã kích hoạt',
  WEBSITE: 'Website',
  WEBSITE_MODAL: 'Biểu mẫu nhanh Website',
  HOME_BANNER: 'Banner Trang chủ',
  CONTACT_PAGE: 'Trang Liên hệ',
  CHATBOT: 'Trợ lý AI',
  ADMIN_COPILOT: 'Trợ lý vận hành',
  CUSTOMER: 'Khách hàng',
  ADMIN: 'Quản trị',
  WEB: 'Website',
  WEB_WIDGET: 'Website',
  MESSENGER: 'Facebook Messenger',
  ZALO_OA: 'Zalo OA',
  COUNTER: 'Tại quầy lễ tân',
  IMPORT: 'Nhập Excel/CSV',
  ADMIN_GRANT: 'Cấp quyền nội bộ',
  CLASS_REGISTERED: 'Xác nhận đăng ký lớp',
  CLASS_CONFIRMED: 'Hoàn tất đăng ký lớp',
  CLASS_SWITCHED: 'Thông báo đổi lịch lớp',
  CLASS_CANCELLED: 'Thông báo hủy lịch lớp',
  CLASS_REMINDER: 'Nhắc lịch tập tự động',
  COURSE_ACTIVATION: 'Kích hoạt khóa học'
};

export function formatLabel(code, fallback = '—') {
  if (!code) return fallback;
  const raw = String(code).trim();
  const key = raw.toUpperCase();
  if (HUMAN_LABELS[key]) return HUMAN_LABELS[key];
  if (/^[A-Z0-9_]+$/.test(raw)) {
    return raw
      .toLowerCase()
      .split('_')
      .map((w) => (w ? w[0].toUpperCase() + w.slice(1) : ''))
      .join(' ');
  }
  return raw;
}

export function statusBadge(status) {
  const s = (status || '').toUpperCase();
  const map = {
    PUBLISHED: ['Đã xuất bản', 'badge-success'],
    ACTIVE: ['Đang hoạt động', 'badge-success'],
    OPEN: ['Đang mở', 'badge-success'],
    PAID: ['Đã thanh toán', 'badge-success'],
    COMPLETED: ['Hoàn tất', 'badge-success'],
    APPROVED: ['Đã duyệt', 'badge-success'],
    CONVERTED: ['Đã chuyển đổi', 'badge-success'],
    LEAD_CAPTURED: ['Đã thu Lead', 'badge-success'],
    REGISTERED: ['Đã giữ chỗ', 'badge-success'],
    SENT: ['Đã gửi email', 'badge-success'],
    LOGGED: ['Đã ghi nhận', 'badge-info'],
    GEMINI_AI: ['Trợ lý AI', 'badge-primary'],
    DB_KNOWLEDGE_ENGINE: ['Dữ liệu trung tâm', 'badge-info'],
    STAFF: ['Nhân viên hỗ trợ', 'badge-primary'],
    CUSTOMER: ['Khách hàng', 'badge-info'],
    ADMIN: ['Quản trị', 'badge-primary'],
    WEB_WIDGET: ['Website', 'badge-neutral'],
    WEB: ['Website', 'badge-neutral'],
    MESSENGER: ['Messenger', 'badge-info'],
    ZALO_OA: ['Zalo OA', 'badge-primary'],
    COUNTER: ['Tại quầy', 'badge-neutral'],
    IMPORT: ['Nhập tệp', 'badge-neutral'],
    HANDOFF_REQUESTED: ['Cần nhân viên hỗ trợ', 'badge-danger'],
    STAFF_HANDLING: ['Nhân viên đang xử lý', 'badge-primary'],
    NEARLY_FULL: ['Gần đầy (≥ 80%)', 'badge-warning'],
    EXPIRING_SOON: ['Sắp hết hạn', 'badge-warning'],
    LOW_SESSIONS: ['Sắp hết buổi', 'badge-warning'],
    NORMAL: ['Ổn định', 'badge-success'],
    DRAFT: ['Bản nháp', 'badge-neutral'],
    NEW: ['Mới tiếp nhận', 'badge-info'],
    CONTACTED: ['Đã liên hệ', 'badge-info'],
    QUALIFIED: ['Tiềm năng', 'badge-primary'],
    PENDING: ['Chờ thanh toán', 'badge-warning'],
    PENDING_PAYMENT: ['Chờ thanh toán', 'badge-warning'],
    PENDING_VERIFICATION: ['Chờ Kế toán duyệt', 'badge-warning'],
    PENDING_APPROVAL: ['Chờ duyệt hủy', 'badge-warning'],
    AWAITING_VERIFICATION: ['Chờ đối soát', 'badge-warning'],
    NEED_MORE_INFO: ['Cần bổ sung chứng từ', 'badge-warning'],
    NO_REFUND: ['Không hoàn tiền', 'badge-neutral'],
    UNPAID: ['Chưa thanh toán', 'badge-warning'],
    FREE_OR_CONTACT: ['Liên hệ học phí', 'badge-info'],
    FULL: ['Hết chỗ', 'badge-warning'],
    EXPIRED: ['Hết hạn', 'badge-neutral'],
    HIDDEN: ['Đang ẩn', 'badge-neutral'],
    CLOSED: ['Đã đóng', 'badge-neutral'],
    CLOSED_ENROLLMENT: ['Ngừng tuyển sinh', 'badge-danger'],
    DISCONTINUED: ['Ngừng bán', 'badge-danger'],
    CANCELLED: ['Đã hủy', 'badge-danger'],
    REJECTED: ['Từ chối', 'badge-danger'],
    REFUNDED: ['Đã hoàn tiền', 'badge-danger'],
    REVOKED: ['Đã thu hồi', 'badge-danger'],
    LOCKED: ['Đang khóa', 'badge-danger'],
    FAILED: ['Thất bại', 'badge-danger']
  };
  const [label, cls] = map[s] || [status || '—', 'badge-neutral'];
  return `<span class="badge ${cls}">${escapeHtml(label)}</span>`;
}

export function showToast(message, type = 'info', durationMs = 3600) {
  let container = document.getElementById('toast-container');
  if (!container) {
    container = document.createElement('div');
    container.id = 'toast-container';
    container.className = 'toast-container';
    document.body.appendChild(container);
  }
  const el = document.createElement('div');
  el.className = `toast ${type}`;
  el.innerHTML = `<span>${escapeHtml(message)}</span>`;
  container.appendChild(el);
  setTimeout(() => {
    el.style.opacity = '0';
    el.style.transform = 'translateX(20px)';
    el.style.transition = 'all 0.25s';
    setTimeout(() => el.remove(), 260);
  }, durationMs);
}

/**
 * Export rows to CSV with UTF-8 BOM (opens cleanly with Vietnamese accents in Excel).
 */
export function exportToCsv(filename, headers, rows) {
  const escapeCell = (val) => {
    const str = val === null || val === undefined ? '' : String(val);
    if (/[",\n\r]/.test(str)) {
      return `"${str.replace(/"/g, '""')}"`;
    }
    return str;
  };
  const lines = [
    headers.map(escapeCell).join(','),
    ...rows.map((row) => row.map(escapeCell).join(','))
  ];
  const blob = new Blob(['\uFEFF' + lines.join('\r\n')], { type: 'text/csv;charset=utf-8;' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  URL.revokeObjectURL(url);
}

const LOTUS_SVG = `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3c-2.2 3.2-3 5.8-3 8.5 0 2.6 1.3 4.5 3 5.5 1.7-1 3-2.9 3-5.5 0-2.7-.8-5.3-3-8.5z"/><path d="M12 17c-3.5-.5-6.5-2.6-8-6 2.7-.2 5.2.9 7 2.8"/><path d="M12 17c3.5-.5 6.5-2.6 8-6-2.7-.2-5.2.9-7 2.8"/><path d="M5 20h14"/></svg>`;
const HEART_SVG = `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/></svg>`;
const HEART_FILLED_SVG = `<svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor" stroke="currentColor" stroke-width="2"><path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z"/></svg>`;
const MENU_SVG = `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="3" y1="6" x2="21" y2="6"/><line x1="3" y1="12" x2="21" y2="12"/><line x1="3" y1="18" x2="21" y2="18"/></svg>`;
const BAG_SVG = `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M6 2L3 6v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6l-3-4z"/><line x1="3" y1="6" x2="21" y2="6"/><path d="M16 10a4 4 0 0 1-8 0"/></svg>`;

export function getHeartSvg(active) {
  return active ? HEART_FILLED_SVG : HEART_SVG;
}

/**
 * Render shared ZenflowYOGA sticky Header, Footer, Favorites Drawer, and Consultation/Free-7-Day Modal.
 */
export function mountLayout(activePage = '') {
  const user = getUser();
  const loggedIn = isLoggedIn();
  const backoffice = isBackofficeUser();
  const favCount = getFavorites().length;

  const navItems = [
    { key: 'home', label: 'Trang chủ', href: 'index.html' },
    { key: 'classes', label: 'Lịch học & Lớp', href: 'classes.html' },
    { key: 'courses', label: 'Khóa học Online', href: 'courses.html' },
    { key: 'instructors', label: 'Huấn luyện viên', href: 'instructors.html' },
    { key: 'blog', label: 'Blog & Video', href: 'blog.html' },
    { key: 'about', label: 'Giới thiệu & Liên hệ', href: 'about.html' }
  ];

  const headerHost = document.getElementById('site-header');
  if (headerHost) {
    const initials = user?.fullName
      ? user.fullName.trim().split(/\s+/).slice(-2).map((w) => w[0]).join('').toUpperCase()
      : 'ZF';

    headerHost.className = 'site-header';
    headerHost.innerHTML = `
      <div class="container header-inner">
        <a href="index.html" class="brand-logo">
          <span class="brand-mark">${LOTUS_SVG}</span>
          <span>Zenflow<em>YOGA</em></span>
        </a>

        <nav class="main-nav" id="main-nav">
          ${navItems.map((n) => `
            <a href="${n.href}" class="nav-link ${activePage === n.key ? 'active' : ''}">${n.label}</a>
          `).join('')}
          ${loggedIn ? `<a href="student.html" class="nav-link ${activePage === 'student' ? 'active' : ''}">Học viên</a>` : ''}
          ${backoffice ? `<a href="admin.html" class="nav-link ${activePage === 'admin' ? 'active' : ''}">Quản trị</a>` : ''}
        </nav>

        <div class="header-actions">
          <button type="button" class="icon-btn" id="open-favorites-btn" title="Danh sách yêu thích">
            ${HEART_SVG}
            <span class="icon-badge ${favCount ? '' : 'hidden'}" id="header-fav-count">${favCount}</span>
          </button>

          ${loggedIn ? `
            <a href="student.html#orders" class="icon-btn" id="header-orders-btn" title="Đơn hàng & Thanh toán">
              ${BAG_SVG}
              <span class="icon-badge sage hidden" id="header-pending-orders">0</span>
            </a>
          ` : ''}

          ${loggedIn ? `
            <a href="${backoffice ? 'admin.html' : 'student.html'}" class="user-pill" title="${escapeHtml(ROLE_LABELS[user.role] || user.role)}">
              <span class="user-avatar-circle">${escapeHtml(initials)}</span>
              <span class="btn-text-hide">${escapeHtml(user.fullName.split(' ').slice(-2).join(' '))}</span>
            </a>
            <button type="button" class="btn btn-outline btn-sm btn-text-hide" id="header-logout-btn">Đăng xuất</button>
          ` : `
            <a href="auth.html" class="btn btn-outline btn-sm header-auth-btn">Đăng nhập<span class="btn-text-hide"> / Đăng ký</span></a>
          `}

          <button type="button" class="icon-btn mobile-menu-toggle" id="mobile-menu-toggle" aria-label="Menu">
            ${MENU_SVG}
          </button>
        </div>
      </div>
    `;

    headerHost.querySelector('#mobile-menu-toggle')?.addEventListener('click', () => {
      headerHost.querySelector('#main-nav')?.classList.toggle('open');
    });

    headerHost.querySelector('#open-favorites-btn')?.addEventListener('click', openFavoritesDrawer);

    headerHost.querySelector('#header-logout-btn')?.addEventListener('click', async () => {
      await performLogout();
      showToast('Đã đăng xuất thành công', 'success');
      setTimeout(() => { window.location.href = 'index.html'; }, 400);
    });

    if (loggedIn) {
      hydrateHeaderPendingOrders();
    }
  }

  // Keep Favorites badge synced live
  window.addEventListener('zenflow:favorites-changed', (e) => {
    const badge = document.getElementById('header-fav-count');
    if (badge) {
      const count = e.detail?.count ?? getFavorites().length;
      badge.textContent = String(count);
      badge.classList.toggle('hidden', count === 0);
    }
  });

  // Render Footer
  const footerHost = document.getElementById('site-footer');
  if (footerHost) {
    footerHost.className = 'site-footer';
    footerHost.innerHTML = `
      <div class="container">
        <div class="footer-grid">
          <div>
            <a href="index.html" class="brand-logo" style="color:#fff;margin-bottom:14px;">
              <span class="brand-mark">${LOTUS_SVG}</span>
              <span>Zenflow<em style="color:#9ec5b4;">YOGA</em></span>
            </a>
            <p>Không gian Yoga chữa lành kết hợp đào tạo trực tiếp tại phòng tập và hệ thống khóa học Yoga Online linh hoạt.</p>
          </div>
          <div>
            <h4>Khám phá</h4>
            <ul class="footer-list">
              <li><a href="classes.html">Lịch học & Lớp trực tiếp</a></li>
              <li><a href="courses.html">Khóa học Yoga Online</a></li>
              <li><a href="instructors.html">Đội ngũ huấn luyện viên</a></li>
              <li><a href="blog.html">Blog & Video công khai</a></li>
            </ul>
          </div>
          <div>
            <h4>Hỗ trợ học viên</h4>
            <ul class="footer-list">
              <li><a href="student.html">Không gian học viên</a></li>
              <li><a href="student.html#activate">Kích hoạt mã khóa học</a></li>
              <li><a href="about.html#recruitment">Tuyển dụng & Hợp tác</a></li>
              <li><a href="about.html#contact">Liên hệ trung tâm</a></li>
            </ul>
          </div>
          <div>
            <h4>Liên hệ trung tâm</h4>
            <div id="footer-contact-info" class="footer-list">
              <p class="mb-sm">Đang tải thông tin liên hệ...</p>
            </div>
          </div>
        </div>
        <div class="footer-bottom">
          <span>© 2026 ZenflowYOGA – Trung tâm Đào tạo & Thực hành Yoga</span>
          <span>Sức khỏe thân – tâm – trí mỗi ngày</span>
        </div>
      </div>
    `;
    hydrateFooterContact();
  }

  // Floating Consultation CTA (except on auth/admin pages)
  if (!['auth', 'admin', 'learn'].includes(activePage) && !document.getElementById('floating-consult-btn')) {
    const btn = document.createElement('button');
    btn.id = 'floating-consult-btn';
    btn.type = 'button';
    btn.className = 'floating-cta';
    btn.innerHTML = `🌿 Đăng ký tư vấn / Học thử 7 ngày`;
    btn.addEventListener('click', () => openConsultationModal());
    document.body.appendChild(btn);
  }

  // Mount Role-Aware AI Chatbot Widget (Customer mode on public/student pages, Admin Copilot on admin.html)
  mountChatbotWidget(activePage);
}

async function hydrateHeaderPendingOrders() {
  const badge = document.getElementById('header-pending-orders');
  if (!badge) return;
  try {
    const res = await api.get('/api/orders/my', { auth: true, skipUnauthorizedRedirect: true });
    const orders = res?.data || [];
    const pendingCount = orders.filter((o) =>
      ['PENDING', 'PENDING_PAYMENT', 'AWAITING_VERIFICATION'].includes((o.status || '').toUpperCase())
    ).length;
    badge.textContent = String(pendingCount);
    badge.classList.toggle('hidden', pendingCount === 0);
  } catch {
    // Ignore optional badge error
  }
}

async function hydrateFooterContact() {
  const el = document.getElementById('footer-contact-info');
  if (!el) return;
  try {
    const res = await api.get('/api/site/contact-info', { noAuth: true });
    const c = res?.data;
    if (c) {
      el.innerHTML = `
        <p style="white-space:pre-line;margin:0;">${escapeHtml(c.content || c.summary || '')}</p>
      `;
      return;
    }
  } catch {
    // Fallback text if contact-info page is not published yet
  }
  el.innerHTML = `
    <p class="mb-sm">📍 128 Đường Hoa Sứ, Phú Nhuận, TP.HCM</p>
    <p class="mb-sm">📞 Hotline: 028 3899 6868</p>
    <p class="mb-0">⏰ Mở cửa: 05:30 – 21:30 (Thứ 2 – CN)</p>
  `;
}

/**
 * Client-side Favorites Drawer (Option C)
 */
export function openFavoritesDrawer() {
  document.getElementById('favorites-drawer')?.remove();
  const backdrop = document.createElement('div');
  backdrop.id = 'favorites-drawer';
  backdrop.className = 'drawer-backdrop';

  const renderList = () => {
    const items = getFavorites();
    const body = backdrop.querySelector('#fav-drawer-body');
    if (!items.length) {
      body.innerHTML = `
        <div class="empty-state">
          <p class="mb-sm">Bạn chưa lưu lớp học hoặc khóa học nào.</p>
          <a href="classes.html" class="btn btn-primary btn-sm">Khám phá lớp Yoga</a>
        </div>
      `;
      return;
    }
    body.innerHTML = items.map((item) => `
      <div class="card mb-sm" style="flex-direction:row;align-items:center;padding:12px;gap:12px;">
        <img src="${escapeHtml(item.image || FALLBACK_IMAGES.classDefault)}" alt="${escapeHtml(item.title)}"
             style="width:72px;height:56px;object-fit:cover;border-radius:10px;flex-shrink:0;">
        <div style="flex:1;min-width:0;">
          <span class="badge ${item.type === 'COURSE' ? 'badge-primary' : 'badge-info'}" style="margin-bottom:4px;">
            ${item.type === 'COURSE' ? 'Khóa Online' : 'Lớp trực tiếp'}
          </span>
          <div style="font-weight:600;font-size:0.9rem;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">
            <a href="${escapeHtml(item.href)}">${escapeHtml(item.title)}</a>
          </div>
          <div class="text-xs text-muted">${escapeHtml(item.priceDisplay || item.subtitle || '')}</div>
        </div>
        <button type="button" class="modal-close" data-remove-type="${item.type}" data-remove-id="${item.id}" title="Bỏ lưu">×</button>
      </div>
    `).join('');

    body.querySelectorAll('[data-remove-id]').forEach((btn) => {
      btn.addEventListener('click', () => {
        removeFavorite(btn.dataset.removeType, btn.dataset.removeId);
        renderList();
      });
    });
  };

  backdrop.innerHTML = `
    <div class="drawer-panel">
      <div class="modal-header">
        <div>
          <h3 class="mb-0">Danh sách Yêu thích</h3>
          <p class="text-xs text-muted mb-0">Lưu cục bộ trên trình duyệt của bạn</p>
        </div>
        <button type="button" class="modal-close" id="close-fav-drawer">×</button>
      </div>
      <div id="fav-drawer-body" style="flex:1;"></div>
    </div>
  `;

  backdrop.addEventListener('click', (e) => {
    if (e.target === backdrop) backdrop.remove();
  });
  backdrop.querySelector('#close-fav-drawer').addEventListener('click', () => backdrop.remove());
  document.body.appendChild(backdrop);
  renderList();
}

/**
 * Shared Consultation & Free 7-Day Course Modal (SRS 2.4 & 2.5)
 */
export function openConsultationModal(defaultInterest = '', initialTab = 'consult') {
  document.getElementById('consult-modal')?.remove();
  const user = getUser();
  const backdrop = document.createElement('div');
  backdrop.id = 'consult-modal';
  backdrop.className = 'modal-backdrop';

  backdrop.innerHTML = `
    <div class="modal-box">
      <div class="modal-header">
        <div>
          <span class="section-eyebrow" style="margin-bottom:4px;">Hỗ trợ lộ trình cá nhân hóa</span>
          <h3 class="mb-0">Đăng ký Tư vấn & Khóa Học Thử 7 Ngày</h3>
        </div>
        <button type="button" class="modal-close" id="close-consult-modal">×</button>
      </div>

      <div class="tabs" style="margin-bottom:18px;">
        <button type="button" class="tab-btn ${initialTab === 'consult' ? 'active' : ''}" data-mtab="consult">Tư vấn khóa học</button>
        <button type="button" class="tab-btn ${initialTab === 'free7' ? 'active' : ''}" data-mtab="free7">Khóa miễn phí 7 ngày</button>
      </div>

      <div id="modal-tab-consult" class="${initialTab === 'consult' ? '' : 'hidden'}">
        <form id="quick-consult-form" novalidate>
          <div class="form-group">
            <label class="form-label">Họ và tên *</label>
            <input class="form-control" name="fullName" required value="${escapeHtml(user?.fullName || '')}" placeholder="Nguyễn Minh Anh">
          </div>
          <div class="form-row">
            <div class="form-group">
              <label class="form-label">Số điện thoại</label>
              <input class="form-control" name="phone" value="${escapeHtml(user?.phone || '')}" placeholder="0909 123 456">
            </div>
            <div class="form-group">
              <label class="form-label">Email</label>
              <input class="form-control" type="email" name="email" value="${escapeHtml(user?.email || '')}" placeholder="ban@email.com">
            </div>
          </div>
          <div class="form-group">
            <label class="form-label">Lớp / Khóa học quan tâm *</label>
            <input class="form-control" name="interest" required value="${escapeHtml(defaultInterest)}" placeholder="VD: Hatha Yoga Phục Hồi Cột Sống / Khóa Yoga Online">
          </div>
          <div class="form-group">
            <label class="form-label">Mục tiêu & Ghi chú sức khỏe</label>
            <textarea class="form-textarea" name="message" placeholder="Chia sẻ khung giờ rảnh hoặc lưu ý về cột sống/vai gáy..."></textarea>
          </div>
          <div id="consult-form-alert"></div>
          <button type="submit" class="btn btn-primary btn-block">Gửi yêu cầu tư vấn</button>
        </form>
      </div>

      <div id="modal-tab-free7" class="${initialTab === 'free7' ? '' : 'hidden'}">
        <div class="alert alert-info">
          Nhận ngay chuỗi <strong>7 video Yoga nền tảng miễn phí</strong> gửi thẳng về hộp thư của bạn!
        </div>
        <form id="quick-free7-form" novalidate>
          <div class="form-group">
            <label class="form-label">Họ và tên *</label>
            <input class="form-control" name="fullName" required value="${escapeHtml(user?.fullName || '')}" placeholder="Nguyễn Minh Anh">
          </div>
          <div class="form-group">
            <label class="form-label">Email nhận 7 video *</label>
            <input class="form-control" type="email" name="email" required value="${escapeHtml(user?.email || '')}" placeholder="ban@email.com">
          </div>
          <div class="form-group">
            <label class="form-label">Số điện thoại</label>
            <input class="form-control" name="phone" value="${escapeHtml(user?.phone || '')}" placeholder="0909 123 456">
          </div>
          <div id="free7-form-alert"></div>
          <button type="submit" class="btn btn-primary btn-block">Đăng ký nhận khóa 7 ngày miễn phí</button>
        </form>
      </div>
    </div>
  `;

  backdrop.addEventListener('click', (e) => {
    if (e.target === backdrop) backdrop.remove();
  });
  backdrop.querySelector('#close-consult-modal').addEventListener('click', () => backdrop.remove());

  backdrop.querySelectorAll('[data-mtab]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const target = btn.dataset.mtab;
      backdrop.querySelectorAll('[data-mtab]').forEach((b) => b.classList.toggle('active', b === btn));
      backdrop.querySelector('#modal-tab-consult').classList.toggle('hidden', target !== 'consult');
      backdrop.querySelector('#modal-tab-free7').classList.toggle('hidden', target !== 'free7');
    });
  });

  // Submit Consultation (SRS 2.4)
  const consultForm = backdrop.querySelector('#quick-consult-form');
  consultForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    const alertBox = backdrop.querySelector('#consult-form-alert');
    alertBox.innerHTML = '';
    const fd = new FormData(consultForm);
    const submitBtn = consultForm.querySelector('button[type="submit"]');
    submitBtn.disabled = true;
    try {
      const res = await api.post('/api/leads/consultation', {
        fullName: fd.get('fullName')?.trim(),
        email: fd.get('email')?.trim() || null,
        phone: fd.get('phone')?.trim() || null,
        interest: fd.get('interest')?.trim(),
        message: fd.get('message')?.trim() || null,
        source: 'WEBSITE_MODAL',
        consentGiven: true
      }, { noAuth: true });
      showToast(res.message || 'Đã gửi yêu cầu tư vấn thành công!', 'success');
      backdrop.remove();
    } catch (err) {
      applyFormErrors(consultForm, err);
      alertBox.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
    } finally {
      submitBtn.disabled = false;
    }
  });

  // Submit Free 7-Day Course (SRS 2.5)
  const free7Form = backdrop.querySelector('#quick-free7-form');
  free7Form.addEventListener('submit', async (e) => {
    e.preventDefault();
    const alertBox = backdrop.querySelector('#free7-form-alert');
    alertBox.innerHTML = '';
    const fd = new FormData(free7Form);
    const submitBtn = free7Form.querySelector('button[type="submit"]');
    submitBtn.disabled = true;
    try {
      const res = await api.post('/api/free-courses/7-days/register', {
        fullName: fd.get('fullName')?.trim(),
        email: fd.get('email')?.trim(),
        phone: fd.get('phone')?.trim() || null,
        source: 'WEBSITE_MODAL',
        consentGiven: true
      }, { noAuth: true });
      showToast(res.message || 'Đăng ký khóa 7 ngày miễn phí thành công!', 'success');
      backdrop.remove();
    } catch (err) {
      applyFormErrors(free7Form, err);
      alertBox.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
    } finally {
      submitBtn.disabled = false;
    }
  });

  document.body.appendChild(backdrop);
}
