import axios, { AxiosError } from 'axios';
import type {
  ApiEnvelope,
  BetRecord,
  Credentials,
  LeaderboardItem,
  MatchGroup,
  MatchItem,
  RankItem,
  SessionPayload,
  UserInfo,
  UserStats,
  WorldCupFixture,
  WorldCupGroup,
  WorldCupOverview,
  WorldCupTeam
} from '../types';
import { fallbackMatches, fallbackLeaderboard, fallbackRank } from '../data/fallback';

const DEFAULT_BASE = '';

function readStorage(key: string): string {
  if (typeof localStorage === 'undefined') return '';
  return localStorage.getItem(key) || '';
}

export function resolveApiBase(): string {
  if (typeof window !== 'undefined') {
    const configured = (window as typeof window & { WC_API_BASE?: string }).WC_API_BASE;
    if (configured) return configured;
  }
  return readStorage('wc_api_base') || DEFAULT_BASE;
}

export function getToken(): string {
  return readStorage('wc_token');
}

export function clearSession(): void {
  if (typeof localStorage === 'undefined') return;
  localStorage.removeItem('wc_token');
  localStorage.removeItem('wc_user');
}

function normalizeUser(user: UserInfo | null | undefined): UserInfo | null {
  if (!user) return null;
  const normalized: UserInfo = {
    id: user.id ?? user.userId,
    username: user.username || 'player'
  };
  if (typeof user.points === 'number') {
    normalized.points = user.points;
  }
  return normalized;
}

export function getCurrentUser(): UserInfo | null {
  const stored = readStorage('wc_user');
  if (stored) {
    try {
      return normalizeUser(JSON.parse(stored));
    } catch {
      clearSession();
      return null;
    }
  }

  const token = getToken();
  if (!token) return null;

  try {
    const payload = JSON.parse(atob(token.split('.')[1] || ''));
    return normalizeUser({
      id: payload.userId || payload.id,
      userId: payload.userId || payload.id,
      username: payload.username || payload.sub || 'player'
    });
  } catch {
    return null;
  }
}

export function saveSession(payload: SessionPayload): UserInfo | null {
  if (!payload.token) {
    throw new Error('login response missing token');
  }
  const user = normalizeUser(payload.userInfo || payload.user);
  localStorage.setItem('wc_token', payload.token);
  if (user) {
    localStorage.setItem('wc_user', JSON.stringify(user));
  }
  return user;
}

export const http = axios.create({
  baseURL: '',
  timeout: 10000
});

http.interceptors.request.use((config) => {
  // baseURL empty — same origin, Vite proxy handles routing
  config.baseURL = resolveApiBase();
  const token = getToken();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

function normalizeResponse<T>(payload: ApiEnvelope<T> | T): T {
  if (payload && typeof payload === 'object' && 'code' in payload) {
    const envelope = payload as ApiEnvelope<T>;
    if (typeof envelope.code === 'number' && envelope.code !== 200) {
      throw new Error(envelope.message || 'request failed');
    }
    return envelope.data as T;
  }
  return payload as T;
}

function normalizeError(error: unknown): Error {
  if (axios.isAxiosError(error)) {
    const ax = error as AxiosError<ApiEnvelope<unknown>>;
    if (ax.response?.status === 401) {
      clearSession();
      return new Error(ax.response.data?.message || '请先登录');
    }
    if (ax.response?.status === 429) {
      return new Error(ax.response.data?.message || '服务繁忙，请稍后再试');
    }
    return new Error(ax.response?.data?.message || `无法连接 Gateway：${resolveApiBase()}`);
  }
  return error instanceof Error ? error : new Error('request failed');
}

async function request<T>(path: string, options?: { method?: 'GET' | 'POST'; data?: unknown }): Promise<T> {
  const response = await http.request<ApiEnvelope<T> | T>({
    url: path,
    method: options?.method || 'GET',
    data: options?.data
  });
  return normalizeResponse<T>(response.data);
}

// ===================== 真实 API（失败时降级到 fallback） =====================

export function register(credentials: Credentials): Promise<unknown> {
  return request('/user/register', { method: 'POST', data: credentials });
}

export async function login(credentials: Credentials): Promise<UserInfo | null> {
  const payload = await request<SessionPayload>('/user/login', { method: 'POST', data: credentials });
  return saveSession(payload);
}

export async function listMatches(): Promise<MatchItem[]> {
  try {
    return await request<MatchItem[]>('/match/list');
  } catch {
    return fallbackMatches;
  }
}

export async function placeBet(matchId: number | string, betOn: number, amount: number): Promise<unknown> {
  return request('/bet/place', { method: 'POST', data: { matchId, betOn, amount } });
}

export async function getBetRecords(userId: number | string): Promise<BetRecord[]> {
  try { return await request<BetRecord[]>(`/bet/records/${userId}`); } catch { return []; }
}

export async function getUserHistory(): Promise<BetRecord[]> {
  try { return await request<BetRecord[]>('/user/history'); } catch { return []; }
}

export async function getRank(): Promise<RankItem[]> {
  try { return await request<RankItem[]>('/user/rank'); } catch { return fallbackRank; }
}

export async function getLeaderboard(): Promise<LeaderboardItem[]> {
  try {
    const items = await getRank();
    if (!items || !items.length) return fallbackLeaderboard;
    return items.map(item => ({
      rank: item.rank,
      username: item.username,
      score: item.points,
      userId: item.userId
    }));
  } catch {
    return fallbackLeaderboard;
  }
}

export async function getUserStats(): Promise<UserStats> {
  try { return await request<UserStats>('/user/stats'); } catch {
    return { username: getCurrentUser()?.username || 'player', points: 100, rank: 1, accuracy: 60, correctCount: 3, totalCount: 0 };
  }
}

export function getWorldCupOverview(): Promise<WorldCupOverview> {
  return request('/worldcup/overview');
}

export function getWorldCupGroups(): Promise<WorldCupGroup[]> {
  return request('/worldcup/groups');
}

export function getMatchGroups(): Promise<WorldCupGroup[]> {
  return request('/worldcup/groups');
}

export function getWorldCupFixtures(params: { group?: string; date?: string } = {}): Promise<WorldCupFixture[]> {
  const query = new URLSearchParams();
  if (params.group) query.set('group', params.group);
  if (params.date) query.set('date', params.date);
  const suffix = query.toString() ? `?${query}` : '';
  return request(`/worldcup/fixtures${suffix}`);
}

export function getWorldCupTeams(params: { group?: string } = {}): Promise<WorldCupTeam[]> {
  const query = new URLSearchParams();
  if (params.group) query.set('group', params.group);
  const suffix = query.toString() ? `?${query}` : '';
  return request(`/worldcup/teams${suffix}`);
}

export function getWorldCupTeam(teamId: number | string): Promise<WorldCupTeam> {
  return request(`/worldcup/teams/${teamId}`);
}

export function predictWorldCupMatch(payload: unknown): Promise<unknown> {
  return request('/worldcup/predict', { method: 'POST', data: payload });
}

export function updateFixtureScore(fixtureId: string, homeScore: number, awayScore: number): Promise<unknown> {
  return request('/worldcup/update-score', { method: 'POST', data: { fixtureId, homeScore, awayScore } });
}
