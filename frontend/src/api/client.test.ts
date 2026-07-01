import { beforeEach, describe, expect, it, vi } from 'vitest';
import { clearSession, getCurrentUser, getToken, resolveApiBase, saveSession } from './client';

describe('api client session helpers', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.unstubAllGlobals();
  });

  it('uses same-origin requests by default so Vite proxy can route them', () => {
    expect(resolveApiBase()).toBe('');
  });

  it('lets localStorage override the gateway base url', () => {
    localStorage.setItem('wc_api_base', 'http://127.0.0.1:9100');
    expect(resolveApiBase()).toBe('http://127.0.0.1:9100');
  });

  it('saves and clears jwt session values using existing keys', () => {
    const user = saveSession({ token: 'token-123', userInfo: { id: 7, username: 'codexu1' } });

    expect(user).toEqual({ id: 7, username: 'codexu1' });
    expect(getToken()).toBe('token-123');
    expect(getCurrentUser()).toEqual({ id: 7, username: 'codexu1' });

    clearSession();
    expect(getToken()).toBe('');
    expect(getCurrentUser()).toBeNull();
  });

  it('rejects login responses without a token', () => {
    expect(() => saveSession({ userInfo: { id: 1, username: 'broken' } })).toThrow('token');
  });
});
