import { useEffect, useRef, useState } from 'react';
import { api } from '../lib/api';
import { isTerminal, type OrderStatus } from '../lib/types';

interface Options {
  /** Polling interval in ms. Defaults to 1000. */
  intervalMs?: number;
  /** Pause polling (e.g. when tab is hidden). */
  enabled?: boolean;
}

interface Result {
  status: OrderStatus | null;
  error: string | null;
  isTerminal: boolean;
}

/**
 * Polls GET /api/orders/{id} on an interval. Stops automatically once the
 * workflow reaches a terminal stage. Tolerates transient 404/5xx errors
 * early on (workflow may not be fully registered yet).
 */
export function useOrderStatus(orderId: string, opts: Options = {}): Result {
  const { intervalMs = 1000, enabled = true } = opts;
  const [status, setStatus] = useState<OrderStatus | null>(null);
  const [error, setError] = useState<string | null>(null);
  const stoppedRef = useRef(false);

  useEffect(() => {
    stoppedRef.current = false;
    if (!enabled || !orderId) return;

    let timer: number | null = null;
    let consecutiveErrors = 0;

    const tick = async () => {
      if (stoppedRef.current) return;
      try {
        const s = await api.getStatus(orderId);
        consecutiveErrors = 0;
        setStatus(s);
        setError(null);
        if (isTerminal(s.stage)) {
          stoppedRef.current = true;
          return;
        }
      } catch (e) {
        consecutiveErrors++;
        // Tolerate a few early misses — the workflow may not have registered
        // its query handler yet on the very first poll.
        if (consecutiveErrors >= 5) {
          setError(e instanceof Error ? e.message : String(e));
        }
      }
      if (!stoppedRef.current) {
        timer = window.setTimeout(tick, intervalMs);
      }
    };

    // First poll immediately so the card populates without a 1s gap
    tick();

    return () => {
      stoppedRef.current = true;
      if (timer != null) window.clearTimeout(timer);
    };
  }, [orderId, intervalMs, enabled]);

  return {
    status,
    error,
    isTerminal: status ? isTerminal(status.stage) : false,
  };
}
