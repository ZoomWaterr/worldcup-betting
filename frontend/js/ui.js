export function $(selector, root = document) {
  return root.querySelector(selector);
}

export function $all(selector, root = document) {
  return [...root.querySelectorAll(selector)];
}

export function escapeHtml(value) {
  return String(value ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#039;');
}

export function toPercent(value, fallback = 0) {
  const number = Number(value);
  if (!Number.isFinite(number)) return fallback;
  return Math.max(0, Math.min(100, number <= 1 ? number * 100 : number));
}

export function formatPercent(value, fallback = 0) {
  return `${toPercent(value, fallback).toFixed(1)}%`;
}

export function formatDate(value) {
  if (!value) return '未定';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return String(value).replace('T', ' ');
  return new Intl.DateTimeFormat('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  }).format(date);
}

export function statusLabel(status) {
  if (status === 1) return '已开奖';
  return '开放下注';
}

export function betStatusLabel(status) {
  if (status === 1) return '赢';
  if (status === 2) return '输';
  return '待开奖';
}

export function showToast(message, tone = 'info') {
  const host = document.querySelector('[data-toast-host]') || createToastHost();
  const toast = document.createElement('div');
  toast.className = `toast toast-${tone}`;
  toast.textContent = message;
  host.appendChild(toast);
  window.setTimeout(() => {
    toast.classList.add('is-leaving');
    window.setTimeout(() => toast.remove(), 260);
  }, 2800);
}

function createToastHost() {
  const host = document.createElement('div');
  host.className = 'toast-host';
  host.dataset.toastHost = '';
  document.body.appendChild(host);
  return host;
}

export function requireLogin() {
  const token = localStorage.getItem('wc_token');
  if (token) return true;
  showToast('请先登录后再下注', 'warn');
  window.setTimeout(() => {
    window.location.href = 'login.html';
  }, 900);
  return false;
}

export function setText(id, value) {
  const node = document.getElementById(id);
  if (node) node.textContent = value;
}
