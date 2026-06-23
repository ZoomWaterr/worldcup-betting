import { getCurrentUser, getUserHistory, listMatches, placeBet } from '../api/index.js';
import {
  $,
  betStatusLabel,
  escapeHtml,
  formatDate,
  requireLogin,
  showToast,
  statusLabel
} from './ui.js';

const matchList = $('[data-match-list]');
const historyBody = $('[data-history-body]');
const userBadge = $('[data-user-badge]');
const refreshButton = $('[data-refresh]');
const matchMap = new Map();

// ===== 队伍→小组映射（用于卡片显示小组标签）=====
const TEAM_GROUP = {
  "Mexico":"A","South Africa":"A","South Korea":"A","Czech Republic":"A",
  "Canada":"B","Switzerland":"B","Qatar":"B","Bosnia":"B",
  "Brazil":"C","Morocco":"C","Scotland":"C","Haiti":"C",
  "USA":"D","Paraguay":"D","Australia":"D","Turkey":"D",
  "Germany":"E","Curacao":"E","Ivory Coast":"E","Ecuador":"E",
  "Netherlands":"F","Japan":"F","Tunisia":"F","Sweden":"F",
  "Belgium":"G","Egypt":"G","Iran":"G","New Zealand":"G",
  "Spain":"H","Cape Verde":"H","Saudi Arabia":"H","Uruguay":"H",
  "France":"I","Senegal":"I","Norway":"I","Iraq":"I",
  "Argentina":"J","Algeria":"J","Austria":"J","Jordan":"J",
  "Portugal":"K","Colombia":"K","Uzbekistan":"K","DR Congo":"K",
  "England":"L","Croatia":"L","Ghana":"L","Panama":"L"
};

function getGroup(teamA, teamB) {
  const g = TEAM_GROUP[teamA] || TEAM_GROUP[teamB];
  return g ? `${g}组` : '';
}

function currentUserLabel() {
  const user = getCurrentUser();
  if (!user) return '未登录';
  const points = Number.isFinite(Number(user.points)) ? ` · ${user.points} 分` : '';
  return `${user.username || 'player'}${points}`;
}

function toPercent(val) {
  if (val === null || val === undefined) return 0;
  const n = Number(val);
  if (!Number.isFinite(n)) return 0;
  return Math.round(n * 100);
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

function renderUpsetTag(winA, winB) {
  const risk = typeof calcUpsetRisk === 'function' ? calcUpsetRisk(winA / 100, winB / 100) : null;
  if (risk) {
    return `<span class="upset-tag ${risk.level}">${risk.text}</span>`;
  }
  // fallback
  const underdog = Math.min(winA, winB);
  if (underdog > 35) return `<span class="upset-tag high">🔥 爆冷 ${underdog}%</span>`;
  if (underdog > 20) return `<span class="upset-tag mid">⚡ 爆冷 ${underdog}%</span>`;
  return `<span class="upset-tag low">稳定</span>`;
}

function renderMatch(match) {
  const a = toPercent(match.aiPredictA);
  const b = toPercent(match.aiPredictB);
  const draw = Math.max(0, 100 - a - b);
  const disabled = Number(match.status) !== 0;
  const group = getGroup(match.teamA, match.teamB);
  const cnA = typeof TEAM_CN !== 'undefined' ? (TEAM_CN[match.teamA] || match.teamA) : match.teamA;
  const cnB = typeof TEAM_CN !== 'undefined' ? (TEAM_CN[match.teamB] || match.teamB) : match.teamB;
  const matchDate = match.startTime ? formatDate(match.startTime) : 'TBD';
  const confidence = Number(match.confidence || 0);
  // 使用 SVG 图片渲染国旗（Windows 兼容）
  const flagImgA = typeof flagImageUrl === 'function'
    ? `<img class="team-display-flag" src="${flagImageUrl(match.teamA)}" alt="${typeof FLAGS !== 'undefined' ? FLAGS[match.teamA] || '🏳' : '🏳'}" style="width:32px;height:32px" loading="lazy" decoding="async" onerror="this.replaceWith(document.createTextNode(this.alt))">`
    : (typeof FLAGS !== 'undefined' ? FLAGS[match.teamA] : '🏳');
  const flagImgB = typeof flagImageUrl === 'function'
    ? `<img class="team-display-flag" src="${flagImageUrl(match.teamB)}" alt="${typeof FLAGS !== 'undefined' ? FLAGS[match.teamB] || '🏳' : '🏳'}" style="width:32px;height:32px" loading="lazy" decoding="async" onerror="this.replaceWith(document.createTextNode(this.alt))">`
    : (typeof FLAGS !== 'undefined' ? FLAGS[match.teamB] : '🏳');

  return `
    <article class="match-card" data-match-id="${match.id}">

      <!-- 顶部：组别信息 + 爆冷标签 -->
      <div class="match-card-header">
        <span class="group-tag">${escapeHtml(group || statusLabel(match.status))}</span>
        ${renderUpsetTag(a, b)}
      </div>

      <!-- 中部：队伍对阵 -->
      <div class="match-teams">
        <div class="team-side">
          <span class="team-flag">${flagImgA}</span>
          <span class="team-name">${escapeHtml(cnA)}</span>
          <span class="team-sub">主场</span>
        </div>
        <div class="match-center">
          <span class="vs-text">VS</span>
          <span class="match-time">${escapeHtml(matchDate)}</span>
        </div>
        <div class="team-side right">
          <span class="team-flag">${flagImgB}</span>
          <span class="team-name">${escapeHtml(cnB)}</span>
          <span class="team-sub">客场</span>
        </div>
      </div>

      <!-- 胜率条（动画入场）-->
      <div class="odds-bar-container">
        <div class="odds-segment win-a" style="width:0%" data-target="${a}%">
          ${a >= 12 ? `<span class="odds-label">${a}%</span>` : ''}
        </div>
        <div class="odds-segment draw" style="width:0%" data-target="${draw}%">
          ${draw >= 12 ? `<span class="odds-label">${draw}%</span>` : ''}
        </div>
        <div class="odds-segment win-b" style="width:0%" data-target="${b}%">
          ${b >= 12 ? `<span class="odds-label">${b}%</span>` : ''}
        </div>
      </div>
      <div class="odds-labels-row">
        <span>主胜</span><span>平局</span><span>客胜</span>
      </div>

      <!-- 积分输入 -->
      <div class="bet-amount-row">
        <label>积分</label>
        <input type="number" min="1" step="1" value="10" data-amount="${match.id}" ${disabled ? 'disabled' : ''}>
      </div>

      <!-- 底部：置信度 + 下注按钮 -->
      <div class="match-card-footer">
        <span class="confidence">置信度 ${confidence}% · ${match.upsetRisk || 'low'}</span>
        <div class="bet-buttons">
          <button class="bet-btn" data-bet-a="${match.id}" ${disabled ? 'disabled' : ''}>押主胜</button>
          <button class="bet-btn" data-bet-draw="${match.id}" ${disabled ? 'disabled' : ''}>押平局</button>
          <button class="bet-btn" data-bet-b="${match.id}" ${disabled ? 'disabled' : ''}>押客胜</button>
        </div>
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
    $(`[data-bet-draw="${match.id}"]`)?.addEventListener('click', async () => {
      await submitBet(match, 0, input);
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

  const teamMap = { 1: match.teamA, 0: '平局', 2: match.teamB };
  const team = teamMap[betOn] || match.teamB;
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

  // 胜率条动画入场
  if (typeof animateOddsBars === 'function') {
    requestAnimationFrame(() => animateOddsBars());
  }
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
      const betOn = Number(record.betOn);
      let side;
      if (betOn === 0) {
        side = '平局';
      } else if (betOn === 1) {
        side = match?.teamA || 'A 队';
      } else {
        side = match?.teamB || 'B 队';
      }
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
