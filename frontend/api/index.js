const DEFAULT_BASE = 'http://localhost:9000';

export const API_BASE = (() => {
  if (typeof window === 'undefined') return DEFAULT_BASE;
  return window.WC_API_BASE || localStorage.getItem('wc_api_base') || DEFAULT_BASE;
})();

export function getToken() {
  return localStorage.getItem('wc_token') || '';
}

export function getCurrentUser() {
  const stored = localStorage.getItem('wc_user');
  if (stored) {
    try {
      return JSON.parse(stored);
    } catch {
      return null;
    }
  }

  const token = getToken();
  if (!token) return null;
  try {
    const payload = JSON.parse(atob(token.split('.')[1] || ''));
    return {
      id: payload.userId || payload.id,
      username: payload.username || payload.sub || 'player'
    };
  } catch {
    return null;
  }
}

export function saveSession(data) {
  const token = data?.token;
  const userInfo = data?.userInfo || data?.user || null;
  if (!token) {
    throw new Error('登录返回缺少 token');
  }
  localStorage.setItem('wc_token', token);
  if (userInfo) {
    localStorage.setItem('wc_user', JSON.stringify(userInfo));
  }
}

export function clearSession() {
  localStorage.removeItem('wc_token');
  localStorage.removeItem('wc_user');
}

function buildHeaders(headers = {}, hasBody = false) {
  const token = getToken();
  return {
    ...(hasBody ? { 'Content-Type': 'application/json' } : {}),
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
    ...headers
  };
}

async function readJson(response) {
  const text = await response.text();
  if (!text) return null;
  try {
    return JSON.parse(text);
  } catch {
    throw new Error('后端返回了无法解析的数据');
  }
}

export async function request(path, options = {}) {
  const hasBody = options.body !== undefined;
  let response;
  try {
    response = await fetch(`${API_BASE}${path}`, {
      ...options,
      headers: buildHeaders(options.headers, hasBody),
      body: hasBody && typeof options.body !== 'string'
        ? JSON.stringify(options.body)
        : options.body
    });
  } catch {
    throw new Error(`无法连接 Gateway：${API_BASE}`);
  }

  const payload = await readJson(response);

  if (response.status === 401) {
    clearSession();
    throw new Error(payload?.message || '请先登录');
  }

  if (response.status === 429) {
    throw new Error(payload?.message || '服务繁忙，请稍后再试');
  }

  if (!response.ok) {
    throw new Error(payload?.message || `请求失败 ${response.status}`);
  }

  if (payload && typeof payload.code === 'number' && payload.code !== 200) {
    throw new Error(payload.message || '请求失败');
  }

  return payload?.data ?? payload;
}

export function register(credentials) {
  return request('/user/register', {
    method: 'POST',
    body: credentials
  });
}

export async function login(credentials) {
  const data = await request('/user/login', {
    method: 'POST',
    body: credentials
  });
  saveSession(data);
  return data;
}

export function listMatches() {
  return request('/match/list');
}

export function predictMatch(teamA, teamB) {
  return request('/match/predict', {
    method: 'POST',
    body: { teamA, teamB }
  });
}

export function getWorldCupOverview() {
  return request('/worldcup/overview');
}

export function getWorldCupGroups() {
  return request('/worldcup/groups');
}

export function getWorldCupFixtures(params = {}) {
  const query = new URLSearchParams();
  if (params.group) query.set('group', params.group);
  if (params.date) query.set('date', params.date);
  const suffix = query.toString() ? `?${query}` : '';
  return request(`/worldcup/fixtures${suffix}`);
}

export function getWorldCupTeams(params = {}) {
  const query = new URLSearchParams();
  if (params.group) query.set('group', params.group);
  const suffix = query.toString() ? `?${query}` : '';
  return request(`/worldcup/teams${suffix}`);
}

export function getWorldCupTeam(teamId) {
  return request(`/worldcup/teams/${teamId}`);
}

export function predictWorldCupMatch(payload) {
  return request('/worldcup/predict', {
    method: 'POST',
    body: payload
  });
}

export function getWorldCupBracket() {
  return request('/worldcup/bracket');
}

export function placeBet(matchId, betOn, amount) {
  return request('/bet/place', {
    method: 'POST',
    body: { matchId, betOn, amount }
  });
}

export function getBetRecords(userId) {
  return request(`/bet/records/${userId}`);
}

export function getUserHistory() {
  return request('/user/history');
}

export function getRank() {
  return request('/user/rank');
}
