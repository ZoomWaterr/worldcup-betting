export function clampPercent(value: number): number {
  if (!Number.isFinite(value)) return 0;
  return Math.min(100, Math.max(0, Math.round(value * 10) / 10));
}

export function formatPercent(value: number | null | undefined): string {
  const raw = Number(value ?? 0);
  const asPercent = raw <= 1 ? raw * 100 : raw;
  return `${clampPercent(asPercent).toFixed(1)}%`;
}

export function formatSigned(value: number | null | undefined): string {
  const n = Number(value ?? 0);
  if (n > 0) return `+${n}`;
  return String(n);
}

export function normalizeTeamName(name: string | null | undefined): string {
  const trimmed = String(name || '').trim();
  return trimmed || 'Unknown Team';
}

export function formatDateTime(value: string | null | undefined): string {
  if (!value) return '--';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  return new Intl.DateTimeFormat('en-US', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    hour12: false
  }).format(date);
}

export function toNumber(value: unknown, fallback = 0): number {
  const n = Number(value);
  return Number.isFinite(n) ? n : fallback;
}
