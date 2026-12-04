/*
 * 全站共用的前端工具函数。
 * 关键点只有三个：
 *   1) token 存在 localStorage，每个请求手动放进 Authorization 头（拦截器只认这个头）
 *   2) 任何请求收到 401 → 清掉本地票、跳登录页（票过期或被我改坏时唯一的正确反应）
 *   3) 下载必须用 fetch + blob，因为 <a href> 发不出 Authorization 头
 */
const API_BASE = location.origin + '/api';

const CATEGORIES = { 1: '高等数学', 2: '数据结构', 3: '计算机组成', 4: '大学英语' };

/* ---------- 会话 ---------- */
function getToken() { return localStorage.getItem('token') || ''; }
function getUsername() { return localStorage.getItem('username') || ''; }
function getRole() { return Number(localStorage.getItem('role') || 0); }

function saveSession(data) {
  // 后端 LoginResponse 的字段名就是 token（不是 accessToken），照抄会让 localStorage 存成 undefined
  localStorage.setItem('token', data.token);
  localStorage.setItem('username', data.username);
  localStorage.setItem('role', data.role);
  // 本地记一个过期时间，只是为了提前提示；真正判定过期的是服务端（exp 在 token 里）
  localStorage.setItem('expiresAt', String(Date.now() + (data.expiresIn || 7200) * 1000));
}

function clearSession() {
  ['token', 'username', 'role', 'expiresAt'].forEach(k => localStorage.removeItem(k));
}

/** 页面进入前调用：没票直接赶去登录页 */
function requireLogin() {
  if (!getToken()) {
    location.replace('login.html');
    return false;
  }
  return true;
}

/** 顶栏右侧的「当前用户 + 退出」 */
function renderUserBox() {
  const box = document.getElementById('userbox');
  if (!box) return;
  if (!getToken()) { box.innerHTML = '<a href="login.html">登录</a>'; return; }
  box.innerHTML = `<span>${escapeHtml(getUsername())}</span>
    <span class="tag">${getRole() >= 2 ? '管理员' : '普通用户'}</span>
    <button id="btn-logout">退出</button>`;
  document.getElementById('btn-logout').onclick = () => {
    clearSession();
    location.replace('login.html');
  };
}

/* ---------- 请求封装 ---------- */
async function request(path, options = {}) {
  // authRedirect=false 的用途：登录/注册这类"本身就是去换票"的请求，
  // 它们的 401 是"口令错"而不是"票过期"，不能统一跳转登录页，否则会显示成"登录已过期"
  const { authRedirect = true, ...init } = options;

  const headers = Object.assign({}, init.headers || {});
  const token = getToken();
  if (token) headers['Authorization'] = 'Bearer ' + token;

  const res = await fetch(API_BASE + path, Object.assign({}, init, { headers }));

  if (res.status === 401 && authRedirect) {
    clearSession();
    location.replace('login.html?expired=1');
    throw new Error('未登录或登录已过期');
  }

  const contentType = res.headers.get('content-type') || '';
  const body = contentType.includes('application/json') ? await res.json() : await res.text();

  if (!res.ok) {
    // 后端统一返回 {code, message}，直接把 message 抛给调用方展示
    const msg = (body && body.message) ? body.message : ('请求失败 HTTP ' + res.status);
    throw new Error(msg);
  }
  return body;
}

/* ---------- 下载：必须走 fetch，因为 <a href> 带不上 Authorization 头 ---------- */
async function downloadDocument(id) {
  try {
    const res = await fetch(`${API_BASE}/documents/${id}/download`, {
      headers: { 'Authorization': 'Bearer ' + getToken() }
    });
    if (res.status === 401) { clearSession(); location.replace('login.html?expired=1'); return; }
    if (!res.ok) {
      let msg = '下载失败 HTTP ' + res.status;
      try { const j = await res.json(); if (j.message) msg = j.message; } catch (_) { }
      throw new Error(msg);
    }
    // 文件名在响应头里，形如 attachment; filename="%E6%B5%8B%E8%AF%95.txt"
    const disposition = res.headers.get('content-disposition') || '';
    const match = /filename="?([^";]+)"?/.exec(disposition);
    const filename = match ? decodeURIComponent(match[1]) : ('document-' + id);

    const blob = await res.blob();
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
  } catch (e) {
    showAlert(e.message, 'error');
  }
}

/* ---------- 小工具 ---------- */
function escapeHtml(text) {
  return String(text == null ? '' : text).replace(/[&<>"']/g, c => (
    { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]
  ));
}

function formatSize(bytes) {
  const n = Number(bytes || 0);
  if (n < 1024) return n + ' B';
  if (n < 1024 * 1024) return (n / 1024).toFixed(1) + ' KB';
  return (n / 1024 / 1024).toFixed(1) + ' MB';
}

/** 后端给的 createdAt 形如 "2026-12-03 15:19:59.0"，截到分钟 */
function formatTime(value) {
  if (!value) return '—';
  return String(value).replace('T', ' ').replace(/\.\d+$/, '').slice(0, 16);
}

function categoryName(id) { return CATEGORIES[id] || ('分类' + id); }

function showAlert(message, type = 'error') {
  const box = document.getElementById('alert');
  if (!box) { alert(message); return; }
  box.className = 'alert show ' + (type === 'ok' ? 'ok' : 'error');
  box.textContent = message;
}

function hideAlert() {
  const box = document.getElementById('alert');
  if (box) box.className = 'alert';
}

/** 从 URL 取查询参数，如 detail.html?id=1031 */
function queryParam(name) {
  return new URLSearchParams(location.search).get(name);
}
