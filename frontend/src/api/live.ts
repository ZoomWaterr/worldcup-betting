import { resolveApiBase } from './client';

type LiveCallback = (event: { type: string; payload: unknown }) => void;

let es: EventSource | null = null;
const callbacks = new Set<LiveCallback>();

export function subscribeLive(cb: LiveCallback): () => void {
  callbacks.add(cb);

  if (!es || es.readyState === EventSource.CLOSED) {
    const base = resolveApiBase();
    es = new EventSource(`${base}/sse/live`);

    es.addEventListener('connected', () => {
      console.debug('[sse] connected');
    });

    // Generic handler for all named event types
    const handleGeneric = (e: Event) => {
      const me = e as MessageEvent;
      try {
        const payload = JSON.parse(me.data);
        callbacks.forEach(fn => fn({ type: me.type, payload }));
      } catch {
        callbacks.forEach(fn => fn({ type: me.type, payload: me.data }));
      }
    };

    // Specific events
    es.addEventListener('MATCH_UPDATED', handleGeneric);
    es.addEventListener('ODDS_CHANGED', handleGeneric);
    es.addEventListener('BET_PLACED', handleGeneric);

    es.onerror = () => {
      console.warn('[sse] connection error — browser will auto-reconnect');
    };
  }

  return () => {
    callbacks.delete(cb);
    if (callbacks.size === 0 && es) {
      es.close();
      es = null;
    }
  };
}
