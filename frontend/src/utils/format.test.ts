import { describe, expect, it } from 'vitest';
import { clampPercent, formatDateTime, formatPercent, formatSigned, normalizeTeamName } from './format';

describe('format helpers', () => {
  it('formats probability ratios as one-decimal percentages', () => {
    expect(formatPercent(0.527)).toBe('52.7%');
    expect(formatPercent(52.7)).toBe('52.7%');
  });

  it('clamps percentages to display-safe values', () => {
    expect(clampPercent(-4)).toBe(0);
    expect(clampPercent(104)).toBe(100);
    expect(clampPercent(47.26)).toBe(47.3);
  });

  it('formats signed goal differences', () => {
    expect(formatSigned(4)).toBe('+4');
    expect(formatSigned(-2)).toBe('-2');
    expect(formatSigned(0)).toBe('0');
  });

  it('normalizes empty team names and date strings', () => {
    expect(normalizeTeamName('')).toBe('Unknown Team');
    expect(normalizeTeamName(' Mexico ')).toBe('Mexico');
    expect(formatDateTime('2026-06-24T16:00:00')).toContain('06/24');
  });
});
