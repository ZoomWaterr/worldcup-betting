import { getCurrentUser, getUserHistory, listMatches, placeBet } from '../api/index.js';
import {
  $,
  betStatusLabel,
  escapeHtml,
  formatDate,
  formatPercent,
  requireLogin,
  showToast,
  statusLabel,
  toPercent
} from './ui.js';

const matchList = $('[data-match-list]');
const historyBody = $('[data-history-body]');
const userBadge = $('[data-user-badge]');
const refreshButton = $('[data-refresh]');
const matchMap = new Map();

function currentUserLabel() {
  const user = getCurrentUser();
  if (!user) return '未登录';
  const points = Number.isFinite(Number(user.points)) ? ` · ${user.points} 分` : '';
  return `${user.username || 'player'}${points}`;
}

export function renderLoading() {
  matchList.innerHTML = `
    <div class="state state-loading">
      <span></span><span></span><span></span>
      <p>正在读取赛事和 Elo 预测</p>
    </div>
  `;
}

export function renderEmpty() {
  matchList.innerHTML = `
    <div class="state">
      <p class="eyebrow">match room</p>
      <h2>暂无开放赛事</h2>
      <p>后端创建赛事后，这里会自动显示队伍、胜率和下注入口。</p>
    </div>
  `;
}

export function renderError(error) {
  matchList.innerHTML = `
    <div class="state state-error">
      <p class="eyebrow">gateway</p>
      <h2>赛事读取失败</h2>
      <p>${escapeHtml(error.message || '请确认 Gateway 正在 localhost:9000 运行。')}</p>
    </div>
  `;
}

function drawPercent(match) {
  const a = toPercent(match.aiPredictA);
  const b = toPercent(match.aiPredictB);
  return Math.max(0, 100 - a - b);
}

function renderMatch(match) {
  const a = toPercent(match.aiPredictA);
  const b = toPercent(match.aiPredictB);
  const draw = drawPercent(match);
  const disabled = Number(match.status) !== 0;

  return `
    <article class="match-card" data-match-id="${match.id}">
      <div class="match-card-top">
        <p class="eyebrow">${escapeHtml(statusLabel(match.status))}</p>
        <span>${escapeHtml(formatDate(match.startTime))}</span>
      </div>
      <h2>${escapeHtml(match.title || `${match.teamA} vs ${match.teamB}`)}</h2>
      <div class="teams">
        <strong>${escapeHtml(match.teamA)}</strong>
        <span>vs</span>
        <strong>${escapeHtml(match.teamB)}</strong>
      </div>
      <div class="probability" aria-label="Elo probability">
        <div class="probability-a" style="width:${a}%">${formatPercent(a)}</div>
        <div class="probability-draw" style="width:${draw}%">${draw > 8 ? formatPercent(draw) : ''}</div>
        <div class="probability-b" style="width:${b}%">${formatPercent(b)}</div>
      </div>
      <div class="match-meta">
        <span>置信度 ${Number(match.confidence || 0)}%</span>
        <span>爆冷风险 ${escapeHtml(match.upsetRisk || 'low')}</span>
      </div>
      <div class="bet-row">
        <label>
          <span>积分</span>
          <input type="number" min="1" step="1" value="10" data-amount="${match.id}" ${disabled ? 'disabled' : ''}>
        </label>
        <button type="button" data-bet-a="${match.id}" ${disabled ? 'disabled' : ''}>投 ${escapeHtml(match.teamA)}</button>
        <button type="button" data-bet-b="${match.id}" ${disabled ? 'disabled' : ''}>投 ${escapeHtml(match.teamB)}</button>
      </div>
    </article>
  `;
}

function bindBetButtons(matches) {
  matches.forEach((match) => {
    const input = $(`[data-amount="${match.id}"]`);
    $(`[data-bet-a="${match.id}"]`)?.addEventListener('click', async () => {
      await submitBet(match, 1, input);
    });
    $(`[data-bet-b="${match.id}"]`)?.addEventListener('click', async () => {
      await submitBet(match, 2, input);
    });
  });
}

async function submitBet(match, betOn, input) {
  if (!requireLogin()) return;

  const amount = Number(input.value);
  if (!Number.isInteger(amount) || amount <= 0) {
    showToast('请输入大于 0 的整数积分', 'warn');
    return;
  }

  const team = betOn === 1 ? match.teamA : match.teamB;
  try {
    input.disabled = true;
    await placeBet(match.id, betOn, amount);
    showToast(`已投 ${team} ${amount} 分`, 'success');
    await renderHistory();
  } catch (error) {
    showToast(error.message || '下注失败', 'error');
  } finally {
    input.disabled = false;
  }
}

function renderMatches(matches) {
  matchMap.clear();
  matches.forEach((match) => matchMap.set(Number(match.id), match));
  if (!matches.length) {
    renderEmpty();
    return;
  }
  matchList.innerHTML = matches.map(renderMatch).join('');
  bindBetButtons(matches);
}

export async function renderHistory() {
  const user = getCurrentUser();
  if (!user) {
    historyBody.innerHTML = `
      <tr><td colspan="5">登录后显示你的下注记录。</td></tr>
    `;
    return;
  }

  try {
    const records = await getUserHistory();
    if (!Array.isArray(records) || records.length === 0) {
      historyBody.innerHTML = `
        <tr><td colspan="5">还没有下注记录。</td></tr>
      `;
      return;
    }
    historyBody.innerHTML = records.map((record) => {
      const match = matchMap.get(Number(record.matchId));
      const side = Number(record.betOn) === 1 ? match?.teamA || 'A 队' : match?.teamB || 'B 队';
      return `
        <tr>
          <td>${escapeHtml(match?.title || `赛事 #${record.matchId}`)}</td>
          <td>${escapeHtml(side)}</td>
          <td>${Number(record.amount || 0)} 分</td>
          <td>${escapeHtml(betStatusLabel(record.status))}</td>
          <td>${Number(record.reward || 0)} 分</td>
        </tr>
      `;
    }).join('');
  } catch (error) {
    historyBody.innerHTML = `
      <tr><td colspan="5">${escapeHtml(error.message || '记录读取失败')}</td></tr>
    `;
  }
}

async function load() {
  userBadge.textContent = currentUserLabel();
  renderLoading();
  try {
    const matches = await listMatches();
    renderMatches(Array.isArray(matches) ? matches : []);
  } catch (error) {
    renderError(error);
  }
  await renderHistory();
}

refreshButton.addEventListener('click', load);
load();
