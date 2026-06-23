import { getCurrentUser, getRank } from '../api/index.js';
import { $, escapeHtml, showToast } from './ui.js';

const rankList = $('[data-rank-list]');
const myRank = $('[data-my-rank]');
let latestRanks = [];

function renderLoading() {
  rankList.innerHTML = `
    <div class="state state-loading">
      <span></span><span></span><span></span>
      <p>正在读取 Redis 积分榜</p>
    </div>
  `;
}

function renderEmpty() {
  rankList.innerHTML = `
    <div class="state">
      <p class="eyebrow">leaderboard</p>
      <h2>暂无排名</h2>
      <p>登录用户下注或结算后，Redis ZSet 榜单会在这里展示。</p>
    </div>
  `;
}

function renderError(error) {
  rankList.innerHTML = `
    <div class="state state-error">
      <p class="eyebrow">redis</p>
      <h2>榜单读取失败</h2>
      <p>${escapeHtml(error.message || '请确认用户服务和 Redis 正常运行。')}</p>
    </div>
  `;
}

function scoreWidth(points, maxPoints) {
  if (!maxPoints) return 8;
  return Math.max(8, Math.min(100, (points / maxPoints) * 100));
}

function rowTemplate(item, maxPoints) {
  const rank = Number(item.rank || 0);
  const points = Number(item.points || 0);
  const tier = rank === 1 ? 'first' : rank === 2 ? 'second' : rank === 3 ? 'third' : 'standard';
  return `
    <div class="rank-row rank-${tier}" data-user-id="${item.userId}">
      <div class="rank-number">No. ${String(rank).padStart(2, '0')}</div>
      <div class="rank-player">
        <strong>${escapeHtml(item.username || item.userId)}</strong>
        <span>user ${escapeHtml(item.userId)}</span>
      </div>
      <div class="rank-meter"><span style="width:${scoreWidth(points, maxPoints)}%"></span></div>
      <div class="rank-score">${points} 分</div>
    </div>
  `;
}

function updateMyRank(ranks) {
  const user = getCurrentUser();
  if (!user) {
    myRank.textContent = '未登录，登录后显示你的排名。';
    return;
  }
  const mine = ranks.find((item) => String(item.userId) === String(user.id));
  if (!mine) {
    myRank.textContent = `${user.username || 'player'} 暂未进入前 10`;
    return;
  }
  myRank.textContent = `${mine.username} 当前排名 #${mine.rank} | ${mine.points} 分`;
}

function renderRows(ranks) {
  const maxPoints = ranks.reduce((max, item) => Math.max(max, Number(item.points || 0)), 0);
  rankList.innerHTML = ranks.map((item) => rowTemplate(item, maxPoints)).join('');
  updateMyRank(ranks);
}

function animateRows(previousRects) {
  [...rankList.querySelectorAll('[data-user-id]')].forEach((row) => {
    const previous = previousRects.get(row.dataset.userId);
    if (!previous) return;
    const next = row.getBoundingClientRect();
    const deltaY = previous.top - next.top;
    if (Math.abs(deltaY) < 1) return;
    row.animate([
      { transform: `translateY(${deltaY}px)`, opacity: 0.68 },
      { transform: 'translateY(0)', opacity: 1 }
    ], {
      duration: 520,
      easing: 'cubic-bezier(0.16, 1, 0.3, 1)'
    });
  });
}

export async function refreshRank() {
  const previousRects = new Map(
    [...rankList.querySelectorAll('[data-user-id]')]
      .map((row) => [row.dataset.userId, row.getBoundingClientRect()])
  );

  try {
    const ranks = await getRank();
    latestRanks = Array.isArray(ranks) ? ranks : [];
    if (!latestRanks.length) {
      renderEmpty();
      return;
    }
    renderRows(latestRanks);
    requestAnimationFrame(() => animateRows(previousRects));
  } catch (error) {
    renderError(error);
    showToast(error.message || '榜单刷新失败', 'error');
  }
}

renderLoading();
refreshRank();
setInterval(refreshRank, 5000);
