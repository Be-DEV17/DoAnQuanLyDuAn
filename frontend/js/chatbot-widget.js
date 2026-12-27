import { api } from './api.js';
import { ROLE_LABELS } from './config.js';
import { getUser, isBackofficeUser } from './auth-state.js';
import { escapeHtml, showToast } from './ui.js';

const STORAGE_KEY_CUSTOMER_PREFIX = 'zenflow_chat_session_customer_';
const STORAGE_KEY_ADMIN_PREFIX = 'zenflow_chat_session_admin_';

const BOT_ICON_SVG = `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z"/><path d="M8 10h.01"/><path d="M12 10h.01"/><path d="M16 10h.01"/></svg>`;
const SHIELD_ICON_SVG = `<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z"/><path d="M9 12l2 2 4-4"/></svg>`;
const SEND_ICON_SVG = `<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><line x1="22" y1="2" x2="11" y2="13"/><polygon points="22 2 15 22 11 13 2 9 22 2"/></svg>`;
const FB_ICON_SVG = `<svg width="19" height="19" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M22 12.07C22 6.48 17.52 2 11.93 2S2 6.48 2 12.07c0 5.02 3.66 9.18 8.44 9.93v-7.03H7.9v-2.9h2.54V9.85c0-2.51 1.49-3.9 3.78-3.9 1.1 0 2.24.2 2.24.2v2.47h-1.26c-1.24 0-1.63.77-1.63 1.56v1.89h2.78l-.44 2.9h-2.34V22c4.78-.75 8.43-4.91 8.43-9.93z"/></svg>`;
const ZALO_BADGE_SVG = `<span class="zalo-mark" aria-hidden="true">Zalo</span>`;

function formatChatRichText(raw) {
  let html = escapeHtml(raw || '');
  html = html.replace(/\[([^\]]+)\]\((https?:\/\/[^\s)]+)\)/g, '<a href="$2" target="_blank" rel="noopener noreferrer" style="color:var(--color-primary-dark);text-decoration:underline;font-weight:600;">$1</a>');
  html = html.replace(/(^|[^"'>=])(https?:\/\/[^\s<)]+)/g, '$1<a href="$2" target="_blank" rel="noopener noreferrer" style="color:var(--color-primary-dark);text-decoration:underline;word-break:break-all;">$2</a>');
  html = html.replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>');
  html = html.replace(/`([^`]+)`/g, '<code>$1</code>');
  html = html.replace(/\n/g, '<br>');
  return html;
}

function sourceBadgeLabel(source) {
  if (source === 'GEMINI_AI') return '✨ Trợ lý AI';
  if (source === 'SYSTEM') return '✓ Hệ thống';
  return '✓ Dữ liệu trung tâm';
}

export function mountChatbotWidget(activePage = '') {
  if (activePage === 'auth') return;
  if (document.getElementById('zenflow-chatbot-fab')) return;

  const user = getUser();
  const isAdminMode = activePage === 'admin' && isBackofficeUser();
  const userScope = user?.id ? `u${user.id}` : 'guest';
  const storageKey = (isAdminMode ? STORAGE_KEY_ADMIN_PREFIX : STORAGE_KEY_CUSTOMER_PREFIX) + userScope;
  // Clean up legacy unscoped keys from older builds to prevent cross-account session collisions
  localStorage.removeItem('zenflow_chat_session_customer');
  localStorage.removeItem('zenflow_chat_session_admin');
  const apiPrefix = isAdminMode ? '/api/admin/chatbot/assistant' : '/api/chatbot';
  const roleLabel = user ? (ROLE_LABELS[user.role] || user.role) : 'Khách hàng';

  let sessionToken = localStorage.getItem(storageKey) || '';
  let isOpen = false;
  let initialized = false;
  let isSending = false;
  let leadCaptured = false;

  // Floating Dock (Facebook + Zalo quick contact buttons next to AI Chatbot FAB)
  const dock = document.createElement('div');
  dock.id = 'zenflow-chatbot-dock';
  dock.className = 'chatbot-dock';

  const fbBtn = document.createElement('a');
  fbBtn.id = 'zenflow-social-fb';
  fbBtn.className = 'social-quick-btn social-fb hidden';
  fbBtn.target = '_blank';
  fbBtn.rel = 'noopener noreferrer';
  fbBtn.title = 'Liên hệ qua Facebook';
  fbBtn.setAttribute('aria-label', 'Liên hệ qua Facebook');
  fbBtn.innerHTML = FB_ICON_SVG;

  const zaloBtn = document.createElement('a');
  zaloBtn.id = 'zenflow-social-zalo';
  zaloBtn.className = 'social-quick-btn social-zalo hidden';
  zaloBtn.target = '_blank';
  zaloBtn.rel = 'noopener noreferrer';
  zaloBtn.title = 'Liên hệ qua Zalo';
  zaloBtn.setAttribute('aria-label', 'Liên hệ qua Zalo');
  zaloBtn.innerHTML = ZALO_BADGE_SVG;

  // Floating Action Button
  const fab = document.createElement('button');
  fab.id = 'zenflow-chatbot-fab';
  fab.type = 'button';
  fab.className = `chatbot-fab ${isAdminMode ? 'admin-mode' : ''}`;
  fab.setAttribute('aria-label', isAdminMode ? 'Mở Trợ lý vận hành' : 'Mở Trợ lý AI ZenflowYOGA');
  fab.innerHTML = `
    <span class="chatbot-fab-icon">${isAdminMode ? SHIELD_ICON_SVG : BOT_ICON_SVG}</span>
    <span class="chatbot-fab-text">${isAdminMode ? 'Trợ lý vận hành' : 'Trợ lý AI Yoga'}</span>
  `;

  if (!isAdminMode) {
    dock.appendChild(fbBtn);
    dock.appendChild(zaloBtn);
  }
  dock.appendChild(fab);

  // Floating Panel
  const panel = document.createElement('section');
  panel.id = 'zenflow-chatbot-panel';
  panel.className = `chatbot-panel hidden ${isAdminMode ? 'admin-mode' : ''}`;
  panel.setAttribute('aria-label', isAdminMode ? 'Trợ lý vận hành' : 'Trợ lý AI ZenflowYOGA');
  panel.innerHTML = `
    <div class="chatbot-header">
      <div class="chatbot-header-left">
        <div class="chatbot-avatar">${isAdminMode ? SHIELD_ICON_SVG : BOT_ICON_SVG}</div>
        <div>
          <div class="chatbot-title">${isAdminMode ? 'Trợ lý vận hành' : 'Trợ lý ZenflowYOGA'}</div>
          <div class="chatbot-subtitle">
            <span class="chatbot-status-dot"></span>
            <span id="chatbot-mode-label">${isAdminMode ? `Quản trị • ${escapeHtml(roleLabel)}` : `Khách hàng • ${escapeHtml(roleLabel)}`}</span>
          </div>
        </div>
      </div>
      <div class="chatbot-header-actions">
        <button type="button" class="chatbot-icon-action" id="chatbot-reset-btn" title="Cuộc trò chuyện mới">↻</button>
        <button type="button" class="chatbot-icon-action" id="chatbot-close-btn" title="Thu gọn">×</button>
      </div>
    </div>

    ${!isAdminMode ? `
      <div class="chatbot-social-bar hidden" id="chatbot-social-bar">
        <span>Liên hệ nhanh:</span>
        <a id="chatbot-panel-fb" class="chatbot-social-pill fb hidden" target="_blank" rel="noopener noreferrer">Facebook ↗</a>
        <a id="chatbot-panel-zalo" class="chatbot-social-pill zalo hidden" target="_blank" rel="noopener noreferrer">Zalo ↗</a>
      </div>
    ` : ''}

    <div class="chatbot-messages" id="chatbot-messages"></div>

    <div class="chatbot-chips" id="chatbot-chips"></div>

    <div class="chatbot-lead-slot hidden" id="chatbot-lead-slot"></div>

    <form class="chatbot-input-bar" id="chatbot-form" autocomplete="off">
      <input
        type="text"
        id="chatbot-input"
        class="chatbot-input"
        maxlength="1000"
        placeholder="${isAdminMode ? 'Hỏi doanh thu, đơn chờ duyệt, Lead mới...' : 'Hỏi lớp học, lịch tập, khóa Online, ưu đãi...'}"
      />
      <button type="submit" class="chatbot-send-btn" id="chatbot-send-btn" title="Gửi tin nhắn">
        ${SEND_ICON_SVG}
      </button>
    </form>
  `;

  document.body.appendChild(dock);
  document.body.appendChild(panel);

  function applySocialLinks(links = {}) {
    if (isAdminMode) return;
    const fbUrl = (links.facebookUrl || '').trim();
    const zaloUrl = (links.zaloUrl || '').trim();
    const panelBar = panel.querySelector('#chatbot-social-bar');
    const panelFb = panel.querySelector('#chatbot-panel-fb');
    const panelZalo = panel.querySelector('#chatbot-panel-zalo');

    if (fbUrl) {
      fbBtn.href = fbUrl;
      fbBtn.classList.remove('hidden');
      if (panelFb) { panelFb.href = fbUrl; panelFb.classList.remove('hidden'); }
    } else {
      fbBtn.classList.add('hidden');
      panelFb?.classList.add('hidden');
    }

    if (zaloUrl) {
      zaloBtn.href = zaloUrl;
      zaloBtn.classList.remove('hidden');
      if (panelZalo) { panelZalo.href = zaloUrl; panelZalo.classList.remove('hidden'); }
    } else {
      zaloBtn.classList.add('hidden');
      panelZalo?.classList.add('hidden');
    }

    if (panelBar) {
      panelBar.classList.toggle('hidden', !fbUrl && !zaloUrl);
    }
  }

  if (!isAdminMode) {
    api.get('/api/site/social-links', { noAuth: true, skipUnauthorizedRedirect: true })
      .then((res) => applySocialLinks(res?.data || {}))
      .catch(() => {});
    window.addEventListener('zenflow:social-links-updated', (e) => applySocialLinks(e.detail || {}));
  }

  const messagesEl = panel.querySelector('#chatbot-messages');
  const chipsEl = panel.querySelector('#chatbot-chips');
  const leadSlotEl = panel.querySelector('#chatbot-lead-slot');
  const formEl = panel.querySelector('#chatbot-form');
  const inputEl = panel.querySelector('#chatbot-input');
  const sendBtn = panel.querySelector('#chatbot-send-btn');

  function scrollToBottom() {
    messagesEl.scrollTop = messagesEl.scrollHeight;
  }

  function appendMessage(sender, content, opts = {}) {
    const row = document.createElement('div');
    row.className = `chatbot-row ${sender === 'USER' ? 'user' : 'bot'}`;

    const recs = Array.isArray(opts.recommendedItems) ? opts.recommendedItems : [];
    const recsHtml = recs.length ? `
      <div class="chatbot-rec-list">
        ${recs.map((item) => {
          const href = item.url || '#';
          const isExternal = /^https?:\/\//i.test(href);
          return `
          <a class="chatbot-rec-card" href="${escapeHtml(href)}" ${isExternal ? 'target="_blank" rel="noopener noreferrer"' : ''}>
            <div class="chatbot-rec-title">${escapeHtml(item.title || '')}</div>
            ${item.subtitle ? `<div class="chatbot-rec-sub">${escapeHtml(item.subtitle)}</div>` : ''}
            ${item.priceDisplay ? `<div class="chatbot-rec-price">${escapeHtml(item.priceDisplay)}</div>` : ''}
          </a>
        `;
        }).join('')}
      </div>
    ` : '';

    const metaHtml = sender === 'BOT' && opts.responseSource ? `
      <div class="chatbot-meta">
        <span>${sourceBadgeLabel(opts.responseSource)}</span>
        ${opts.latencyMs ? `<span>• ${opts.latencyMs}ms</span>` : ''}
      </div>
    ` : '';

    row.innerHTML = `
      <div class="chatbot-bubble">
        <div class="chatbot-text">${formatChatRichText(content)}</div>
        ${recsHtml}
        ${metaHtml}
      </div>
    `;
    messagesEl.appendChild(row);
    scrollToBottom();
  }

  function renderQuickReplies(replies = []) {
    if (!replies.length) {
      chipsEl.innerHTML = '';
      return;
    }
    chipsEl.innerHTML = replies.map((text) => `
      <button type="button" class="chatbot-chip" data-quick="${escapeHtml(text)}">${escapeHtml(text)}</button>
    `).join('');
    chipsEl.querySelectorAll('[data-quick]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const text = btn.dataset.quick;
        if (text) sendMessage(text);
      });
    });
  }

  function showTyping() {
    removeTyping();
    const row = document.createElement('div');
    row.id = 'chatbot-typing-row';
    row.className = 'chatbot-row bot';
    row.innerHTML = `
      <div class="chatbot-bubble chatbot-typing">
        <span></span><span></span><span></span>
      </div>
    `;
    messagesEl.appendChild(row);
    scrollToBottom();
  }

  function removeTyping() {
    panel.querySelector('#chatbot-typing-row')?.remove();
  }

  function renderLeadCaptureForm() {
    if (isAdminMode || leadCaptured) return;
    const currentUser = getUser();
    leadSlotEl.classList.remove('hidden');
    leadSlotEl.innerHTML = `
      <div class="chatbot-lead-box">
        <div class="flex-between mb-sm">
          <strong class="text-xs">📞 Để lại thông tin cho Tư vấn viên</strong>
          <button type="button" class="chatbot-lead-close" id="chatbot-hide-lead">×</button>
        </div>
        <form id="chatbot-lead-form" class="chatbot-lead-form" novalidate>
          <input class="form-control" name="fullName" required placeholder="Họ và tên *" value="${escapeHtml(currentUser?.fullName || '')}">
          <div class="chatbot-lead-grid">
            <input class="form-control" name="phone" placeholder="Số điện thoại" value="${escapeHtml(currentUser?.phone || '')}">
            <input class="form-control" name="email" type="email" placeholder="Email" value="${escapeHtml(currentUser?.email || '')}">
          </div>
          <input class="form-control" name="interest" placeholder="Nhu cầu (VD: Yoga cơ bản, Trị liệu vai gáy...)">
          <button type="submit" class="btn btn-primary btn-sm btn-block">Gửi yêu cầu tư vấn</button>
        </form>
      </div>
    `;
    leadSlotEl.querySelector('#chatbot-hide-lead')?.addEventListener('click', () => {
      leadSlotEl.classList.add('hidden');
    });
    leadSlotEl.querySelector('#chatbot-lead-form')?.addEventListener('submit', async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const fullName = fd.get('fullName')?.trim();
      const phone = fd.get('phone')?.trim() || null;
      const email = fd.get('email')?.trim() || null;
      const interest = fd.get('interest')?.trim() || 'Tư vấn từ Chatbot AI';
      if (!fullName) {
        showToast('Vui lòng nhập họ tên của bạn', 'warning');
        return;
      }
      if (!phone && !email) {
        showToast('Vui lòng nhập ít nhất Số điện thoại hoặc Email', 'warning');
        return;
      }
      const btn = e.target.querySelector('button[type="submit"]');
      btn.disabled = true;
      try {
        const res = await api.post('/api/chatbot/lead', {
          sessionToken: sessionToken || null,
          fullName,
          phone,
          email,
          interest,
          message: 'Gửi từ biểu mẫu inline Chatbot Widget'
        }, { auth: Boolean(currentUser), skipUnauthorizedRedirect: true });
        if (res?.data?.sessionToken) {
          sessionToken = res.data.sessionToken;
          localStorage.setItem(storageKey, sessionToken);
        }
        leadCaptured = true;
        leadSlotEl.classList.add('hidden');
        appendMessage('BOT', `✅ Đã chuyển yêu cầu tư vấn của **${fullName}** tới Tư vấn viên (Mã Lead #${res?.data?.leadId || ''}). Chúng tôi sẽ liên hệ sớm nhất!`, {
          responseSource: 'SYSTEM'
        });
        showToast('Đã gửi yêu cầu tư vấn thành công!', 'success');
      } catch (err) {
        showToast(err.message || 'Không thể gửi yêu cầu tư vấn', 'error');
      } finally {
        btn.disabled = false;
      }
    });
  }

  async function loadInitialState() {
    messagesEl.innerHTML = '';
    leadSlotEl.classList.add('hidden');
    leadCaptured = false;

    const reqOpts = isAdminMode
      ? { auth: true, skipUnauthorizedRedirect: true }
      : { auth: Boolean(getUser()), skipUnauthorizedRedirect: true };

    let loadedHistory = false;
    if (sessionToken) {
      try {
        const sessRes = await api.get(`${apiPrefix}/sessions/${encodeURIComponent(sessionToken)}`, reqOpts);
        const sess = sessRes?.data;
        if (sess?.messages?.length) {
          leadCaptured = sess.status === 'LEAD_CAPTURED';
          sess.messages.forEach((m) => {
            appendMessage(m.sender, m.content, {
              recommendedItems: m.recommendedItems,
              responseSource: m.responseSource,
              latencyMs: m.latencyMs
            });
          });
          loadedHistory = true;
        }
      } catch {
        sessionToken = '';
        localStorage.removeItem(storageKey);
      }
    }

    try {
      const sugRes = await api.get(`${apiPrefix}/suggestions`, reqOpts);
      const sug = sugRes?.data;
      if (sug) {
        if (!loadedHistory && sug.welcomeMessage) {
          appendMessage('BOT', sug.welcomeMessage, { responseSource: 'SYSTEM' });
        }
        renderQuickReplies(sug.quickReplies || []);
      }
    } catch {
      if (!loadedHistory) {
        appendMessage('BOT', isAdminMode
          ? 'Xin chào! Admin AI Copilot đã sẵn sàng hỗ trợ tra cứu vận hành.'
          : 'Xin chào! Trợ lý ZenflowYOGA luôn sẵn sàng hỗ trợ bạn.', { responseSource: 'SYSTEM' });
      }
    }
    initialized = true;
  }

  async function sendMessage(text, allowSessionRetry = true) {
    const trimmed = (text || '').trim();
    if (!trimmed || isSending) return;
    isSending = true;
    inputEl.value = '';
    sendBtn.disabled = true;

    if (allowSessionRetry) {
      appendMessage('USER', trimmed);
      showTyping();
    }

    const reqOpts = isAdminMode
      ? { auth: true, skipUnauthorizedRedirect: true }
      : { auth: Boolean(getUser()), skipUnauthorizedRedirect: true };

    try {
      const res = await api.post(`${apiPrefix}/message`, {
        sessionToken: sessionToken || null,
        message: trimmed,
        currentPage: activePage || window.location.pathname
      }, reqOpts);
      removeTyping();
      const data = res?.data;
      if (data?.sessionToken) {
        sessionToken = data.sessionToken;
        localStorage.setItem(storageKey, sessionToken);
      }
      if (data?.botMessage) {
        appendMessage('BOT', data.botMessage.content, {
          recommendedItems: data.botMessage.recommendedItems,
          responseSource: data.botMessage.responseSource,
          latencyMs: data.botMessage.latencyMs
        });
      }
      renderQuickReplies(data?.quickReplies || []);
      if (data?.showLeadCapture && !isAdminMode && !leadCaptured) {
        renderLeadCaptureForm();
      }
    } catch (err) {
      if (err.status === 403 && sessionToken && allowSessionRetry) {
        // Stale or cross-account session token: reset cleanly and retry once with a fresh session
        sessionToken = '';
        localStorage.removeItem(storageKey);
        isSending = false;
        return sendMessage(trimmed, false);
      }
      removeTyping();
      if (err.status === 403 && sessionToken) {
        sessionToken = '';
        localStorage.removeItem(storageKey);
      }
      appendMessage('BOT', `⚠️ ${err.message || 'Hiện không thể kết nối trợ lý AI. Vui lòng thử lại sau.'}`, {
        responseSource: 'SYSTEM'
      });
    } finally {
      isSending = false;
      sendBtn.disabled = false;
      inputEl.focus();
    }
  }

  function togglePanel(forceOpen = null) {
    isOpen = forceOpen !== null ? forceOpen : !isOpen;
    panel.classList.toggle('hidden', !isOpen);
    fab.classList.toggle('active', isOpen);
    if (isOpen) {
      if (!initialized) {
        loadInitialState();
      }
      setTimeout(() => inputEl.focus(), 120);
    }
  }

  fab.addEventListener('click', () => togglePanel());
  panel.querySelector('#chatbot-close-btn')?.addEventListener('click', () => togglePanel(false));
  panel.querySelector('#chatbot-reset-btn')?.addEventListener('click', () => {
    sessionToken = '';
    localStorage.removeItem(storageKey);
    initialized = false;
    loadInitialState();
    showToast('Đã bắt đầu cuộc trò chuyện mới', 'info');
  });

  formEl.addEventListener('submit', (e) => {
    e.preventDefault();
    sendMessage(inputEl.value);
  });
}
