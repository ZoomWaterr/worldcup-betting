import {
  getWorldCupBracket,
  getWorldCupGroups,
  getWorldCupOverview,
  getWorldCupTeam,
  predictWorldCupMatch
} from '../api/index.js';

const state = {
  groups: [],
  activeGroup: null,
  predictions: new Map()
};

const el = (id) => document.getElementById(id);

const text = (value) => value ?? '--';

function flagKey(team) {
  if (!team) return '';
  if (team.sourceName && window.FLAGS?.[team.sourceName]) return team.sourceName;
  if (team.nameEn && window.FLAGS?.[team.nameEn]) return team.nameEn;
  if (team.name && window.FLAGS?.[team.name]) return team.name;
  return Object.entries(window.TEAM_CN || {}).find(([, cn]) => cn === team.nameZh)?.[0] || '';
}

function teamName(team, size = 'normal') {
  const key = flagKey(team);
  if (key && typeof window.teamDisplay === 'function') {
    return window.teamDisplay(key, size);
  }
  return `<span>${team?.nameZh || team?.name || key || '--'}</span>`;
}

function eloLabel(elo) {
  if (elo >= 2000) return '世界顶级';
  if (elo >= 1900) return '一流强队';
  if (elo >= 1800) return '劲旅';
  if (elo >= 1700) return '中游';
  if (elo >= 1600) return '中下游';
  return '弱队/黑马';
}

function riskLabel(value) {
  if (value >= 42) return '高爆冷';
  if (value >= 34) return '有悬念';
  return '稳定';
}

function renderOverview(data) {
  el('wc-overview').innerHTML = `
    <strong>${text(data.groups)} 个小组 · ${text(data.teams)} 支球队 · ${text(data.fixtures)} 场小组赛</strong>
    <br>Elo 评分基于国际比赛历史数据，积分与赛果实时更新。
  `;
}

function renderTabs() {
  el('wc-group-tabs').innerHTML = state.groups.map((group) => `
    <button class="group-tab ${group.groupCode === state.activeGroup ? 'is-active' : ''}" data-group="${group.groupCode}">
      ${group.groupCode}组
    </button>
  `).join('');

  el('wc-group-tabs').querySelectorAll('button').forEach((button) => {
    button.addEventListener('click', () => {
      state.activeGroup = button.dataset.group;
      renderActiveGroup();
      renderTabs();
    });
  });
}

function teamButton(team, darkHorseId) {
  const marker = team.teamId === darkHorseId ? 'is-darkhorse' : '';
  return `
    <button class="team-card ${marker}" data-team="${team.teamId}">
      <strong>${teamName(team, 'large')}</strong>
      <span title="Elo 实力评分：${eloLabel(team.eloRating)}">Elo ${team.eloRating} · 状态 ${team.adjustedFormScore}</span>
      <span>攻 ${team.attackScore} / 守 ${team.defenseScore}</span>
    </button>
  `;
}

function renderActiveGroup() {
  const group = state.groups.find((item) => item.groupCode === state.activeGroup);
  if (!group) return;

  el('wc-group-score').textContent = `强度 ${group.strength}`;
  el('wc-fixture-count').textContent = `${group.fixtures.length} 场`;
  el('wc-group-board').innerHTML = `
    <div class="group-summary">
      <div class="metric"><span>整体强度</span><strong>${group.strength}</strong></div>
      <div class="metric"><span>组内接近度</span><strong>${group.closeness}</strong></div>
      <div class="metric"><span>黑马观察</span><strong>${group.darkHorse.nameZh}</strong></div>
    </div>
    <div class="standing-table">
      <div class="standing-row standing-header">
        <span>#</span>
        <span>球队</span>
        <span>积分</span>
        <span>场次</span>
        <span class="optional-stat">胜/平/负</span>
        <span class="optional-stat">净胜球</span>
        <span>Elo</span>
      </div>
      ${group.standings.map((row, index) => `
        <div class="standing-row">
          <strong>${index + 1}</strong>
          <strong>${teamName(row.team)}</strong>
          <span>${row.points}分</span>
          <span>${row.played}赛</span>
          <span class="optional-stat">${row.wins}/${row.draws}/${row.losses}</span>
          <span class="optional-stat">${row.goalDifference}</span>
          <span title="Elo 实力评分：${eloLabel(row.team.eloRating)}">${row.team.eloRating}</span>
        </div>
      `).join('')}
    </div>
    <div class="team-strip">
      ${group.teams.map((team) => teamButton(team, group.darkHorse.teamId)).join('')}
    </div>
  `;

  el('wc-fixtures').innerHTML = group.fixtures.map((fixture) => {
    const prediction = state.predictions.get(fixture.fixtureId);
    const recommended = prediction?.scoreScenarios?.find((scenario) => scenario.recommended);
    const hasScore = fixture.status === 1 && fixture.homeScore !== null && fixture.awayScore !== null;
    return `
      <div class="fixture-card${hasScore ? ' fixture-done' : ''}">
        <span>${fixture.matchDate} · ${fixture.city} · ${fixture.kickoffStatus || 'TBD'}</span>
        <div class="fixture-teams">
          <strong>${teamName(fixture.homeTeam)}</strong>
          ${hasScore
            ? `<span class="fixture-score">${fixture.homeScore} - ${fixture.awayScore}</span>`
            : `<span>vs</span>`
          }
          <strong>${teamName(fixture.awayTeam)}</strong>
        </div>
        <div class="fixture-actions">
          <span>爆冷 ${fixture.upsetRisk}% · ${riskLabel(fixture.upsetRisk)}</span>
          <button class="predict-btn" data-fixture="${fixture.fixtureId}">推演</button>
        </div>
        ${prediction ? `<div class="prediction-chip">胜/平/负：${Math.round(prediction.winA * 100)}% · ${Math.round(prediction.draw * 100)}% · ${Math.round(prediction.winB * 100)}%，推荐比分 ${recommended?.homeGoals ?? '-'}:${recommended?.awayGoals ?? '-'}</div>` : ''}
      </div>
    `;
  }).join('');

  bindGroupActions();
}

function bindGroupActions() {
  el('wc-group-board').querySelectorAll('[data-team]').forEach((button) => {
    button.addEventListener('click', () => loadTeam(button.dataset.team));
  });

  el('wc-fixtures').querySelectorAll('[data-fixture]').forEach((button) => {
    button.addEventListener('click', async () => {
      button.disabled = true;
      button.textContent = '推演中';
      try {
        const prediction = await predictWorldCupMatch({ fixtureId: button.dataset.fixture });
        state.predictions.set(button.dataset.fixture, prediction);
        renderActiveGroup();
      } catch {
        button.textContent = '失败';
      }
    });
  });
}

async function loadTeam(teamId) {
  const detail = await getWorldCupTeam(teamId);
  el('wc-team-label').textContent = detail.team.groupCode + '组';
  el('wc-team-detail').innerHTML = `
    <div class="detail-hero">
      <span>${detail.team.sourceName}</span>
      <strong class="detail-name">${teamName(detail.team, 'large')}</strong>
      <span>最近 ${detail.feature.recentMatchesUsed} 场：${detail.feature.recentWins}胜 ${detail.feature.recentDraws}平 ${detail.feature.recentLosses}负</span>
    </div>
    <div class="detail-grid">
      <div class="metric"><span title="Elo 全球通用球队实力评分系统">Elo</span><strong title="${eloLabel(detail.team.eloRating)}">${detail.team.eloRating}</strong></div>
      <div class="metric"><span>状态</span><strong>${detail.team.adjustedFormScore}</strong></div>
      <div class="metric"><span>进攻</span><strong>${detail.team.attackScore}</strong></div>
      <div class="metric"><span>防守</span><strong>${detail.team.defenseScore}</strong></div>
    </div>
    <div class="fixture-list">
      ${detail.fixtures.slice(0, 3).map((fixture) => `
        <div class="fixture-card">
          <span>${fixture.matchDate} · ${fixture.groupCode}组</span>
          <div class="fixture-teams"><strong>${teamName(fixture.homeTeam)}</strong><span>vs</span><strong>${teamName(fixture.awayTeam)}</strong></div>
        </div>
      `).join('')}
    </div>
  `;
}

function renderBracket(data) {
  const slots = data.roundOf32 || [];
  el('wc-bracket').innerHTML = slots.slice(0, 8).map((slot) => `
    <div class="bracket-slot">
      <strong>${slot.seed}</strong>
      <span>${slot.team}</span>
    </div>
  `).join('');
}

async function initWorldCupData() {
  try {
    const [overview, groups, bracket] = await Promise.all([
      getWorldCupOverview(),
      getWorldCupGroups(),
      getWorldCupBracket()
    ]);
    state.groups = groups;
    state.activeGroup = groups[0]?.groupCode || null;
    renderOverview(overview);
    renderTabs();
    renderActiveGroup();
    renderBracket(bracket);
    if (groups[0]?.teams?.[0]) {
      await loadTeam(groups[0].teams[0].teamId);
    }
  } catch (error) {
    console.error('World Cup data load failed', error);
    el('wc-overview').textContent = '世界杯数据服务暂不可用，请确认 Gateway 和 match-service 已启动。';
    el('wc-group-board').textContent = error.message || '加载失败';
  }
}

initWorldCupData();
