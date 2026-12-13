import { api } from '../api.js';
import { FALLBACK_IMAGES } from '../config.js';
import { mountLayout, escapeHtml, formatDate, resolveMediaUrl, safeImageUrl, showToast } from '../ui.js';

mountLayout('blog');

const CATEGORY_LABELS = {
  BLOG_YOGA: 'Blog Yoga',
  VIDEO_PUBLIC: 'Video công khai',
  NGHE_THUAT_SONG: 'Nghệ thuật sống',
  SUC_KHOE_CONG_DONG: 'Sức khỏe cộng đồng',
  NEWS: 'Tin tức'
};

async function loadPosts() {
  const kw = document.getElementById('blog-keyword').value.trim();
  const cat = document.getElementById('blog-category').value;
  const params = new URLSearchParams();
  if (cat) params.set('category', cat);
  if (kw) params.set('keyword', kw);
  const qs = params.toString() ? `?${params.toString()}` : '';

  const grid = document.getElementById('blog-grid');
  try {
    const res = await api.get(`/api/posts${qs}`, { noAuth: true });
    const posts = res?.data || [];
    if (!posts.length) {
      grid.innerHTML = `<div class="empty-state" style="grid-column:1/-1;">Chưa có bài viết hoặc video công khai nào phù hợp.</div>`;
      return;
    }

    grid.innerHTML = posts.map((p, idx) => `
      <article class="card card-hover">
        <div class="card-media">
          <img src="${escapeHtml(safeImageUrl(p.thumbnailUrl, 'blog', p.id || idx))}" alt="${escapeHtml(p.title)}">
          <div class="card-badges-top">
            <span class="badge ${p.category === 'VIDEO_PUBLIC' ? 'badge-warning' : 'badge-light'}">
              ${p.category === 'VIDEO_PUBLIC' ? '▶ ' : ''}${escapeHtml(CATEGORY_LABELS[p.category] || p.category)}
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
            <button type="button" class="btn btn-outline btn-sm btn-block" data-slug="${escapeHtml(p.slug)}">
              ${p.videoUrl ? '▶ Xem video & hướng dẫn' : 'Đọc chi tiết'}
            </button>
          </div>
        </div>
      </article>
    `).join('');

    grid.querySelectorAll('[data-slug]').forEach((btn) => {
      btn.addEventListener('click', () => openPostModal(btn.dataset.slug));
    });
  } catch (err) {
    grid.innerHTML = `<div class="alert alert-danger" style="grid-column:1/-1;">${escapeHtml(err.message)}</div>`;
  }
}

function renderVideoEmbed(rawUrl, fallbackUrl) {
  if (!rawUrl) return '';
  const url = resolveMediaUrl(rawUrl);
  if (url.includes('youtube.com/watch?v=')) {
    const vid = new URL(url).searchParams.get('v');
    if (vid) {
      return `
        <div class="video-stage mb-md">
          <iframe src="https://www.youtube.com/embed/${encodeURIComponent(vid)}" allowfullscreen></iframe>
        </div>
      `;
    }
  }
  if (url.includes('youtu.be/')) {
    const vid = url.split('youtu.be/')[1]?.split(/[?&]/)[0];
    if (vid) {
      return `
        <div class="video-stage mb-md">
          <iframe src="https://www.youtube.com/embed/${encodeURIComponent(vid)}" allowfullscreen></iframe>
        </div>
      `;
    }
  }
  if (/\.(mp4|webm|ogg|mov)(\?|$)/i.test(url) || rawUrl.startsWith('/uploads/videos/')) {
    return `
      <div class="video-stage mb-md">
        <video controls preload="metadata" playsinline src="${escapeHtml(url)}"></video>
      </div>
    `;
  }
  return `
    <div class="alert alert-info">
      ▶ <strong>Liên kết video:</strong>
      <a href="${escapeHtml(url)}" target="_blank" rel="noopener" style="text-decoration:underline;">Mở video ↗</a>
      ${fallbackUrl ? ` • <a href="${escapeHtml(resolveMediaUrl(fallbackUrl))}" target="_blank" rel="noopener" style="text-decoration:underline;">Link dự phòng ↗</a>` : ''}
    </div>
  `;
}

async function openPostModal(slug) {
  document.getElementById('post-reader-modal')?.remove();
  try {
    const res = await api.get(`/api/posts/${encodeURIComponent(slug)}`, { noAuth: true });
    const p = res?.data;
    if (!p) return;

    const backdrop = document.createElement('div');
    backdrop.id = 'post-reader-modal';
    backdrop.className = 'modal-backdrop';
    backdrop.innerHTML = `
      <div class="modal-box modal-lg">
        <div class="modal-header">
          <div>
            <span class="badge badge-primary mb-sm">${escapeHtml(CATEGORY_LABELS[p.category] || p.category)}</span>
            <h2 class="mb-0">${escapeHtml(p.title)}</h2>
            <p class="text-xs text-muted mt-sm mb-0">Tác giả: ${escapeHtml(p.authorName)} • Xuất bản: ${formatDate(p.publishedAt || p.createdAt)}</p>
          </div>
          <button type="button" class="modal-close" id="close-post-modal">×</button>
        </div>
        ${p.videoUrl
          ? renderVideoEmbed(p.videoUrl, p.fallbackVideoUrl)
          : `<img src="${escapeHtml(safeImageUrl(p.thumbnailUrl, 'blog', p.id))}" alt="${escapeHtml(p.title)}" style="width:100%;max-height:280px;object-fit:cover;border-radius:14px;margin-bottom:18px;">`}
        ${p.summary ? `<p style="font-weight:600;color:var(--color-ink);">${escapeHtml(p.summary)}</p>` : ''}
        <div style="white-space:pre-line;line-height:1.75;color:var(--color-ink-secondary);">${escapeHtml(p.content)}</div>
      </div>
    `;

    backdrop.addEventListener('click', (e) => { if (e.target === backdrop) backdrop.remove(); });
    backdrop.querySelector('#close-post-modal').addEventListener('click', () => backdrop.remove());
    document.body.appendChild(backdrop);
  } catch (err) {
    showToast(err.message, 'error');
  }
}

document.getElementById('blog-search-btn').addEventListener('click', loadPosts);
document.getElementById('blog-category').addEventListener('change', loadPosts);
document.getElementById('blog-keyword').addEventListener('keydown', (e) => {
  if (e.key === 'Enter') loadPosts();
});

loadPosts().then(() => {
  const slug = new URLSearchParams(window.location.search).get('slug');
  if (slug) openPostModal(slug);
});
