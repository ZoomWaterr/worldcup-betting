import type { LeaderboardItem, MatchGroup, MatchItem, RankItem, WorldCupGroup } from '../types';

export const fallbackGroups: WorldCupGroup[] = [
  {
    groupCode: 'A',
    city: 'Mexico City / Monterrey',
    teams: [
      { sourceName: 'Mexico', nameZh: '墨西哥', points: 6, played: 2, wins: 2, draws: 0, losses: 0, goalsFor: 3, goalsAgainst: 0, eloRating: 1832, attackScore: 82, defenseScore: 76, adjustedFormScore: 78 },
      { sourceName: 'South Korea', nameZh: '韩国', points: 3, played: 2, wins: 1, draws: 0, losses: 1, goalsFor: 2, goalsAgainst: 2, eloRating: 1793, attackScore: 75, defenseScore: 72, adjustedFormScore: 70 },
      { sourceName: 'Czech Republic', nameZh: '捷克', points: 1, played: 2, wins: 0, draws: 1, losses: 1, goalsFor: 1, goalsAgainst: 2, eloRating: 1699, attackScore: 68, defenseScore: 70, adjustedFormScore: 61 },
      { sourceName: 'South Africa', nameZh: '南非', points: 1, played: 2, wins: 0, draws: 1, losses: 1, goalsFor: 1, goalsAgainst: 3, eloRating: 1610, attackScore: 62, defenseScore: 63, adjustedFormScore: 58 }
    ],
    fixtures: [
      { id: 'a1', matchDate: '2026-06-24T16:00:00', city: 'Mexico City', homeTeam: { sourceName: 'Mexico' }, awayTeam: { sourceName: 'South Africa' }, status: 0 },
      { id: 'a2', matchDate: '2026-06-24T19:00:00', city: 'Monterrey', homeTeam: { sourceName: 'South Korea' }, awayTeam: { sourceName: 'Czech Republic' }, status: 0 }
    ]
  },
  {
    groupCode: 'I',
    city: 'New York / Boston',
    isDeathGroup: true,
    teams: [
      { sourceName: 'France', nameZh: '法国', points: 3, played: 1, wins: 1, draws: 0, losses: 0, goalsFor: 2, goalsAgainst: 0, eloRating: 2120, attackScore: 92, defenseScore: 88, adjustedFormScore: 84 },
      { sourceName: 'Norway', nameZh: '挪威', points: 3, played: 1, wins: 1, draws: 0, losses: 0, goalsFor: 3, goalsAgainst: 1, eloRating: 1920, attackScore: 86, defenseScore: 74, adjustedFormScore: 82 },
      { sourceName: 'Senegal', nameZh: '塞内加尔', points: 0, played: 1, wins: 0, draws: 0, losses: 1, goalsFor: 1, goalsAgainst: 3, eloRating: 1830, attackScore: 78, defenseScore: 76, adjustedFormScore: 68 },
      { sourceName: 'Iraq', nameZh: '伊拉克', points: 0, played: 1, wins: 0, draws: 0, losses: 1, goalsFor: 0, goalsAgainst: 2, eloRating: 1590, attackScore: 58, defenseScore: 61, adjustedFormScore: 54 }
    ],
    fixtures: [
      { id: 'i1', matchDate: '2026-06-25T19:00:00', city: 'New York', homeTeam: { sourceName: 'France' }, awayTeam: { sourceName: 'Iraq' }, status: 0 },
      { id: 'i2', matchDate: '2026-06-25T22:00:00', city: 'Boston', homeTeam: { sourceName: 'Norway' }, awayTeam: { sourceName: 'Senegal' }, status: 0 }
    ]
  },
  {
    groupCode: 'K',
    city: 'Los Angeles / San Jose',
    teams: [
      { sourceName: 'Portugal', nameZh: '葡萄牙', points: 3, played: 1, wins: 1, draws: 0, losses: 0, goalsFor: 4, goalsAgainst: 0, eloRating: 2050, attackScore: 89, defenseScore: 82, adjustedFormScore: 87 },
      { sourceName: 'Colombia', nameZh: '哥伦比亚', points: 3, played: 1, wins: 1, draws: 0, losses: 0, goalsFor: 2, goalsAgainst: 0, eloRating: 1840, attackScore: 79, defenseScore: 78, adjustedFormScore: 76 },
      { sourceName: 'Uzbekistan', nameZh: '乌兹别克斯坦', points: 0, played: 1, wins: 0, draws: 0, losses: 1, goalsFor: 0, goalsAgainst: 2, eloRating: 1640, attackScore: 64, defenseScore: 66, adjustedFormScore: 59 },
      { sourceName: 'DR Congo', nameZh: '刚果民主共和国', points: 0, played: 1, wins: 0, draws: 0, losses: 1, goalsFor: 0, goalsAgainst: 4, eloRating: 1580, attackScore: 60, defenseScore: 57, adjustedFormScore: 55 }
    ],
    fixtures: [
      { id: 'k1', matchDate: '2026-06-26T16:00:00', city: 'Los Angeles', homeTeam: { sourceName: 'Portugal' }, awayTeam: { sourceName: 'DR Congo' }, status: 0 },
      { id: 'k2', matchDate: '2026-06-26T19:00:00', city: 'San Jose', homeTeam: { sourceName: 'Colombia' }, awayTeam: { sourceName: 'Uzbekistan' }, status: 0 }
    ]
  }
];

export const fallbackMatchGroups: MatchGroup[] = fallbackGroups.map((group) => ({
  groupCode: group.groupCode,
  city: group.city,
  isDeathGroup: group.isDeathGroup,
  teams: (group.teams || []).map((team) => ({
    team: team.sourceName,
    nameZh: team.nameZh,
    points: team.points,
    played: team.played,
    wins: team.wins,
    draws: team.draws,
    losses: team.losses,
    goalsFor: team.goalsFor,
    goalsAgainst: team.goalsAgainst,
    elo: team.eloRating,
    attack: team.attackScore,
    defense: team.defenseScore,
    form: team.adjustedFormScore
  }))
}));

export const fallbackMatches: MatchItem[] = [
  { id: 'a1', teamA: 'Mexico', teamB: 'South Africa', venue: 'GROUP A / 06-24 16:00', status: 1, scoreA: 2, scoreB: 0, aiPredictA: 0.52, aiPredictB: 0.26, eloA: 1832, eloB: 1610 },
  { id: 'i1', teamA: 'France', teamB: 'Iraq', venue: 'GROUP I / 06-25 19:00', status: 1, scoreA: 3, scoreB: 0, aiPredictA: 0.64, aiPredictB: 0.18, eloA: 2120, eloB: 1590 },
  { id: 'k1', teamA: 'Portugal', teamB: 'DR Congo', venue: 'GROUP K / 06-26 16:00', status: 0, aiPredictA: 0.58, aiPredictB: 0.22, eloA: 2050, eloB: 1580 }
];

export const fallbackLeaderboard: LeaderboardItem[] = [
  { rank: 1, username: 'aurum_madrid', score: 1520 },
  { rank: 2, username: 'rio_press', score: 1458 },
  { rank: 3, username: 'lisbon_no9', score: 1396 },
  { rank: 4, username: 'tokyo_line', score: 1284 },
  { rank: 5, username: 'atlas_elo', score: 1192 },
  { rank: 6, username: 'seoul_halfspace', score: 1136 },
  { rank: 7, username: 'lagos_scout', score: 1088 },
  { rank: 8, username: 'zurich_grid', score: 1042 },
  { rank: 9, username: 'user_france', score: 996 },
  { rank: 10, username: 'porto_delta', score: 952 }
];

export const fallbackRank: RankItem[] = fallbackLeaderboard.map((item) => ({
  rank: item.rank,
  username: item.username,
  points: item.score,
  correctCount: Math.max(1, Math.round(item.score / 180)),
  totalCount: 12
}));
