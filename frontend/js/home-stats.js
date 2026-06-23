import { getCurrentUser, getRank, getUserHistory, listMatches } from '../api/index.js';
import { setText } from './ui.js';

async function loadHomeStats() {
  try {
    const matches = await listMatches();
    setText('card-total-matches', `${Array.isArray(matches) ? matches.length : 0} 场赛事`);
  } catch {
    setText('card-total-matches', 'Elo 在线');
  }

  try {
    const ranks = await getRank();
    setText('card-total-users', `${Array.isArray(ranks) ? ranks.length : 0} 位上榜`);
  } catch {
    setText('card-total-users', '实时榜单');
  }

  if (!getCurrentUser()) {
    setText('card-total-bets', '登录后统计');
    return;
  }

  try {
    const records = await getUserHistory();
    setText('card-total-bets', `${Array.isArray(records) ? records.length : 0} 笔记录`);
  } catch {
    setText('card-total-bets', '下注链路');
  }
}

loadHomeStats();
