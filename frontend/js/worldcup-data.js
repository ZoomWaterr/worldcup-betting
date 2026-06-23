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

function text(value, fallback = '--') {
  return value === null || value === undefined || value === '' ? fallback : String(value);
}

function riskLabel(value) {
  if (value >= 42) return '高爆冷';
  if (value >= 34) return '有悬念';
  return '稳定';
}

function renderOverview(data) {
  el('wc-overview').innerHTML = `
    <strong>${text(data.groups)} 组 / ${text(data.teams)} 队 / ${text(data.fixtures)} 场小组赛</strong>
    <br>数据已落入 match_db 的 wc_* 资源表；历史特征来源 ${text(data.source)}。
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
      <strong>${team.nameZh}</strong>
      <span>Elo ${team.eloRating} · 状态 ${team.adjustedFormScore}</span>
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
      ${group.standings.map((row, index) => `
        <div class="standing-row">
          <strong>${index + 1}</strong>
          <strong>${row.team.nameZh}</strong>
          <span>${row.points}分</span>
          <span>${row.played}赛</span>
          <span class="optional-stat">${row.wins}/${row.draws}/${row.losses}</span>
          <span class="optional-stat">${row.goalDifference}</span>
          <span>${row.team.eloRating}</span>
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
    return `
      <div class="fixture-card">
        <span>${fixture.matchDate} · ${fixture.city} · ${fixture.kickoffStatus}</span>
        <div class="fixture-teams">
          <strong>${fixture.homeTeam.nameZh}</strong>
          <span>vs</span>
          <strong>${fixture.awayTeam.nameZh}</strong>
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
      <strong class="detail-name">${detail.team.nameZh}</strong>
      <span>最近 ${detail.feature.recentMatchesUsed} 场：${detail.feature.recentWins}胜 ${detail.feature.recentDraws}平 ${detail.feature.recentLosses}负</span>
    </div>
    <div class="detail-grid">
      <div class="metric"><span>Elo</span><strong>${detail.team.eloRating}</strong></div>
      <div class="metric"><span>状态</span><strong>${detail.team.adjustedFormScore}</strong></div>
      <div class="metric"><span>进攻</span><strong>${detail.team.attackScore}</strong></div>
      <div class="metric"><span>防守</span><strong>${detail.team.defenseScore}</strong></div>
    </div>
    <div class="fixture-list">
      ${detail.fixtures.slice(0, 3).map((fixture) => `
        <div class="fixture-card">
          <span>${fixture.matchDate} · ${fixture.groupCode}组</span>
          <div class="fixture-teams"><strong>${fixture.homeTeam.nameZh}</strong><span>vs</span><strong>${fixture.awayTeam.nameZh}</strong></div>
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
    el('wc-overview').textContent = '世界杯数据服务暂不可用，请确认 Gateway 和 match-service 已启动。';
    el('wc-group-board').textContent = error.message || '加载失败';
  }
}

initWorldCupData();
