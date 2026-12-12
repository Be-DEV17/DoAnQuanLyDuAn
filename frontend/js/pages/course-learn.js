import { api } from '../api.js';
import { requireAuth } from '../auth-state.js';
import { mountLayout, escapeHtml, formatDate, formatDateTime, formatDuration, formatModuleTitle, statusBadge, showToast } from '../ui.js';

if (!requireAuth()) {
  throw new Error('Redirecting to login');
}

mountLayout('learn');

const qsParams = new URLSearchParams(window.location.search);
const courseId = qsParams.get('courseId');
const requestedLessonId = qsParams.get('lessonId');
let curriculumData = null;
let activeLessonId = null;
let currentPlayback = null;

function renderCurriculum() {
  const host = document.getElementById('curriculum-host');
  const modules = curriculumData?.modules || [];
  if (!modules.length) {
    host.innerHTML = `<div class="empty-state">Khóa học chưa có bài giảng nào.</div>`;
    return;
  }

  host.innerHTML = modules.map((m, idx) => `
    <div class="module-header">${escapeHtml(formatModuleTitle(m.title, idx))}</div>
    ${(m.lessons || []).map((ls) => `
      <button type="button" class="lesson-item ${String(ls.id) === String(activeLessonId) ? 'active' : ''}" data-lesson-id="${ls.id}">
        <span style="text-align:left;">
          ${ls.completed ? '✅' : '▶'} ${escapeHtml(ls.title)}
        </span>
        <span class="text-xs text-muted" style="flex-shrink:0;">${formatDuration(ls.durationSeconds)}</span>
      </button>
    `).join('')}
  `).join('');

  host.querySelectorAll('[data-lesson-id]').forEach((btn) => {
    btn.addEventListener('click', () => playLesson(btn.dataset.lessonId));
  });
}

function updateProgressUI(pct) {
  const safePct = Math.min(100, Math.max(0, Number(pct || 0)));
  document.getElementById('lms-progress-pct').textContent = `${safePct}%`;
  document.getElementById('lms-progress-bar').style.width = `${safePct}%`;
}

function renderVideoStage(playback) {
  const stage = document.getElementById('video-stage');
  const url = playback.signedVideoUrl || '';

  if (url.includes('youtube.com/watch?v=')) {
    const vid = new URL(url).searchParams.get('v');
    stage.innerHTML = `<iframe src="https://www.youtube.com/embed/${encodeURIComponent(vid)}" allowfullscreen></iframe>`;
    return;
  }

  if (url.includes('.mp4') || url.includes('.webm') || url.includes('.m3u8')) {
    stage.innerHTML = `<video id="lms-video-el" controls controlsList="nodownload" src="${escapeHtml(url)}"></video>`;
    const videoEl = stage.querySelector('#lms-video-el');
    if (playback.lastWatchedSeconds > 0) {
      videoEl.addEventListener('loadedmetadata', () => {
        if (playback.lastWatchedSeconds < videoEl.duration - 2) {
          videoEl.currentTime = playback.lastWatchedSeconds;
        }
      }, { once: true });
    }
    videoEl.addEventListener('ended', () => saveProgress(playback.lessonId, Math.floor(videoEl.duration || playback.durationSeconds || 0), true));
    return;
  }

  // Signed streaming endpoint / placeholder video preview
  stage.innerHTML = `
    <div class="text-center" style="padding:28px;max-width:520px;">
      <div style="font-size:2.4rem;margin-bottom:10px;">🎬</div>
      <h3 style="color:#fff;margin-bottom:8px;">${escapeHtml(playback.title)}</h3>
      <p style="color:rgba(255,255,255,0.75);font-size:0.86rem;margin-bottom:16px;">
        Video được bảo vệ bằng <strong>Signed URL + Playback Token</strong> có thời hạn (SRS 2.16).
      </p>
      <a href="${escapeHtml(url)}" target="_blank" rel="noopener" class="btn btn-primary btn-sm">
        Mở luồng Video Signed URL ↗
      </a>
    </div>
  `;
}

async function playLesson(lessonId) {
  activeLessonId = lessonId;
  renderCurriculum();
  const errBanner = document.getElementById('lms-error-banner');
  errBanner.innerHTML = '';

  try {
    const res = await api.get(`/api/lessons/${lessonId}/play`, { auth: true });
    const pb = res.data;
    currentPlayback = pb;

    renderVideoStage(pb);
    document.getElementById('lesson-title').textContent = pb.title;
    document.getElementById('lesson-content').textContent = pb.content || 'Theo dõi hướng dẫn thực hành trong video và giữ nhịp thở đều.';
    document.getElementById('lesson-security-meta').innerHTML = `
      🔒 Token phát có hiệu lực đến: <strong>${formatDateTime(pb.tokenExpiresAt)}</strong>
      • Thời lượng: ${formatDuration(pb.durationSeconds)}
      • Trạng thái: ${pb.completed ? '<span class="badge badge-success">Đã hoàn thành</span>' : '<span class="badge badge-warning">Đang học</span>'}
    `;

    const completeBtn = document.getElementById('mark-complete-btn');
    completeBtn.classList.remove('hidden');
    completeBtn.disabled = pb.completed;
    completeBtn.textContent = pb.completed ? '✅ Đã hoàn thành bài học' : '✓ Đánh dấu hoàn thành bài học';

    // Record real participation in lesson_progress so reviews & used-session tracking reflect actual attendance
    if (!pb.completed && (!pb.lastWatchedSeconds || pb.lastWatchedSeconds === 0)) {
      api.post(`/api/lessons/${lessonId}/progress`, { watchedSeconds: 10, completed: false }, { auth: true }).catch(() => {});
    }
  } catch (err) {
    errBanner.innerHTML = `<div class="alert alert-danger">${escapeHtml(err.message)}</div>`;
    showToast(err.message, 'error');
  }
}

async function saveProgress(lessonId, watchedSeconds, completed) {
  try {
    const res = await api.post(`/api/lessons/${lessonId}/progress`, {
      watchedSeconds,
      completed
    }, { auth: true });
    const newPct = res?.data?.courseProgressPercent ?? res?.data?.progressPercent;
    if (newPct !== undefined) updateProgressUI(newPct);

    // Refresh curriculum checkmarks
    const curRes = await api.get(`/api/courses/${courseId}/curriculum`, { auth: true });
    curriculumData = curRes.data;
    updateProgressUI(curriculumData.progressPercent);
    renderCurriculum();

    if (completed) {
      const btn = document.getElementById('mark-complete-btn');
      btn.disabled = true;
      btn.textContent = '✅ Đã hoàn thành bài học';
      showToast('Đã lưu tiến độ hoàn thành bài học!', 'success');
    }
  } catch (err) {
    showToast(err.message, 'error');
  }
}

document.getElementById('mark-complete-btn').addEventListener('click', () => {
  if (!currentPlayback) return;
  saveProgress(currentPlayback.lessonId, currentPlayback.durationSeconds || 300, true);
});

async function init() {
  if (!courseId) {
    document.getElementById('lms-error-banner').innerHTML = `<div class="alert alert-warning">Thiếu tham số courseId. Vui lòng mở bài học từ Không gian Học viên.</div>`;
    return;
  }
  try {
    const res = await api.get(`/api/courses/${courseId}/curriculum`, { auth: true });
    curriculumData = res.data;
    document.getElementById('lms-course-title').textContent = curriculumData.courseTitle;
    document.getElementById('lms-course-meta').innerHTML = `
      ${statusBadge(curriculumData.enrollmentStatus)}
      <span class="badge badge-neutral">Hạn học: ${curriculumData.expiresAt ? formatDate(curriculumData.expiresAt) : 'Học mãi mãi'}</span>
    `;
    updateProgressUI(curriculumData.progressPercent);
    renderCurriculum();

    const firstLesson = curriculumData.modules?.[0]?.lessons?.[0];
    const startLessonId = requestedLessonId || firstLesson?.id;
    if (startLessonId) {
      playLesson(startLessonId);
    }
  } catch (err) {
    document.getElementById('lms-error-banner').innerHTML = `
      <div class="alert alert-danger">${escapeHtml(err.message)}</div>
    `;
  }
}

init();
