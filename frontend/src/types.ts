export interface UserInfo {
  id?: number | string;
  userId?: number | string;
  username: string;
  points?: number;
}

export interface SessionPayload {
  token?: string;
  userInfo?: UserInfo;
  user?: UserInfo;
}

export interface Credentials {
  username: string;
  password: string;
}

export interface ApiEnvelope<T> {
  code?: number;
  message?: string;
  data?: T;
}

export interface MatchItem {
  id: number | string;
  teamA: string;
  teamB: string;
  venue?: string;
  status?: number | string;
  aiPredictA?: number;
  aiPredictB?: number;
  scoreA?: number | null;
  scoreB?: number | null;
  eloA?: number;
  eloB?: number;
  matchTime?: string;
}

export interface BetRecord {
  matchId: number | string;
  betOn: number;
  amount: number;
  status?: number;
  reward?: number;
}

export interface RankItem {
  rank: number;
  userId?: number | string;
  username: string;
  points: number;
  correctCount?: number;
  totalCount?: number;
}

export interface LeaderboardItem {
  rank: number;
  username: string;
  score: number;
  userId?: number | string;
}

export interface UserStats {
  username?: string;
  rank?: number;
  points?: number;
  accuracy?: number;
  correctCount?: number;
  totalCount?: number;
}

export interface WorldCupOverview {
  groups?: number;
  teams?: number;
  fixtures?: number;
  groupCount?: number;
  teamCount?: number;
  fixtureCount?: number;
}

export interface WorldCupTeam {
  id?: number | string;
  teamId?: string;
  sourceName?: string;
  nameEn?: string;
  nameZh?: string;
  groupCode?: string;
  points?: number;
  played?: number;
  wins?: number;
  draws?: number;
  losses?: number;
  goalsFor?: number;
  goalsAgainst?: number;
  eloRating?: number;
  attackScore?: number;
  defenseScore?: number;
  adjustedFormScore?: number;
  formScore?: number;
  pressingScore?: number;
  setPieceScore?: number;
}

export interface WorldCupFixture {
  id?: number | string;
  groupCode?: string;
  matchDate?: string;
  city?: string;
  homeTeam?: WorldCupTeam;
  awayTeam?: WorldCupTeam;
  homeScore?: number | null;
  awayScore?: number | null;
  status?: number | string;
}

export interface WorldCupGroup {
  groupCode: string;
  strength?: number;
  closeness?: number;
  summary?: string;
  city?: string;
  isDeathGroup?: boolean;
  favorite?: WorldCupTeam;
  darkHorse?: WorldCupTeam;
  teams?: WorldCupTeam[];
  standings?: WorldCupStanding[];
  fixtures?: WorldCupFixture[];
}

export interface WorldCupStanding {
  groupCode?: string;
  team?: WorldCupTeam;
  played?: number;
  wins?: number;
  draws?: number;
  losses?: number;
  goalsFor?: number;
  goalsAgainst?: number;
  goalDifference?: number;
  points?: number;
}

export interface MatchGroupTeam {
  team?: string;
  teamName?: string;
  name?: string;
  nameZh?: string;
  points?: number;
  played?: number;
  wins?: number;
  draws?: number;
  losses?: number;
  goalsFor?: number;
  goalsAgainst?: number;
  elo?: number;
  eloRating?: number;
  attack?: number;
  defense?: number;
  form?: number;
}

export interface MatchGroup {
  group?: string;
  groupCode?: string;
  city?: string;
  isDeathGroup?: boolean;
  teams?: MatchGroupTeam[];
}

export interface TeamView {
  key: string;
  cn: string;
  group: string;
  points: number;
  played: number;
  wins: number;
  draws: number;
  losses: number;
  goalsFor: number;
  goalsAgainst: number;
  elo: number;
  attack: number;
  defense: number;
  form: number;
}
