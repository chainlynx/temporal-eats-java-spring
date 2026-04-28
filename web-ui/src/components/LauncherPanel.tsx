import { useState } from 'react';
import clsx from 'clsx';
import { ChefHat, Flame, Layers, Loader2, Play, Square } from 'lucide-react';
import { api } from '../lib/api';

interface Props {
  onOrderStarted: (orderId: string) => void;
  onBulkStarted: (orderIds: string[]) => void;
  onClear: () => void;
  hasOrders: boolean;
}

export function LauncherPanel({ onOrderStarted, onBulkStarted, onClear, hasOrders }: Props) {
  const [busy, setBusy] = useState<false | 'single' | 'bulk' | 'auto'>(false);
  const [bulkCount, setBulkCount] = useState(10);
  const [autoFiring, setAutoFiring] = useState<number | null>(null);

  const placeOne = async () => {
    setBusy('single');
    try {
      const r = await api.placeRandomOrder();
      onOrderStarted(r.orderId);
    } finally {
      setBusy(false);
    }
  };

  const placeBulk = async () => {
    setBusy('bulk');
    try {
      const r = await api.placeBulk(bulkCount);
      onBulkStarted(r.orderIds);
    } finally {
      setBusy(false);
    }
  };

  // Auto-fire mode — starts an order every 800ms until stopped
  const toggleAutoFire = () => {
    if (autoFiring != null) {
      window.clearInterval(autoFiring);
      setAutoFiring(null);
      return;
    }
    const id = window.setInterval(async () => {
      try {
        const r = await api.placeRandomOrder();
        onOrderStarted(r.orderId);
      } catch {
        // Swallow transient errors during demo auto-fire
      }
    }, 800);
    setAutoFiring(id);
  };

  return (
    <div className="surface overflow-hidden">
      <div className="relative border-b border-white/5 bg-gradient-to-r from-ink-900 via-ink-800/50 to-ink-900 px-5 py-4">
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2.5">
            <div className="grid h-7 w-7 place-items-center rounded-lg bg-ember-500/15 text-ember-400">
              <ChefHat className="h-3.5 w-3.5" />
            </div>
            <div>
              <h2 className="text-sm font-semibold">Order Launcher</h2>
              <p className="font-mono text-[10px] uppercase tracking-wider text-ink-400">
                Kick off workflows
              </p>
            </div>
          </div>
          {hasOrders && (
            <button onClick={onClear} className="btn-ghost">
              Clear board
            </button>
          )}
        </div>
      </div>

      <div className="grid gap-4 p-5 md:grid-cols-3">
        {/* Single order */}
        <div className="space-y-3 rounded-xl border border-white/5 bg-ink-800/40 p-4">
          <div className="flex items-center gap-2 text-ink-300">
            <Play className="h-3.5 w-3.5 text-ember-400" />
            <span className="text-xs font-medium uppercase tracking-wider">
              Single order
            </span>
          </div>
          <p className="text-xs leading-relaxed text-ink-400">
            Starts one OrderWorkflow with randomized demo data. Returns
            immediately; the card will update live.
          </p>
          <button
            onClick={placeOne}
            disabled={busy !== false}
            className="btn-primary w-full"
          >
            {busy === 'single' ? (
              <Loader2 className="h-4 w-4 animate-spin" />
            ) : (
              <Play className="h-4 w-4" />
            )}
            Place an order
          </button>
        </div>

        {/* Bulk */}
        <div className="space-y-3 rounded-xl border border-white/5 bg-ink-800/40 p-4">
          <div className="flex items-center gap-2 text-ink-300">
            <Layers className="h-3.5 w-3.5 text-nexus-400" />
            <span className="text-xs font-medium uppercase tracking-wider">
              Bulk fire
            </span>
          </div>
          <div className="flex items-center gap-3">
            <input
              type="range"
              min={5}
              max={50}
              step={5}
              value={bulkCount}
              onChange={(e) => setBulkCount(Number(e.target.value))}
              className="flex-1 accent-ember-500"
            />
            <span className="chip min-w-[2.5rem] justify-center">{bulkCount}</span>
          </div>
          <button
            onClick={placeBulk}
            disabled={busy !== false}
            className="btn-secondary w-full"
          >
            {busy === 'bulk' ? (
              <Loader2 className="h-4 w-4 animate-spin" />
            ) : (
              <Layers className="h-4 w-4" />
            )}
            Fire {bulkCount} in parallel
          </button>
        </div>

        {/* Auto-fire mode */}
        <div
          className={clsx(
            'space-y-3 rounded-xl border p-4 transition',
            autoFiring != null
              ? 'border-ember-500/40 bg-ember-500/5 shadow-glow-ember'
              : 'border-white/5 bg-ink-800/40',
          )}
        >
          <div className="flex items-center gap-2 text-ink-300">
            <Flame
              className={clsx(
                'h-3.5 w-3.5',
                autoFiring != null ? 'text-ember-400 animate-pulse' : 'text-ink-400',
              )}
            />
            <span className="text-xs font-medium uppercase tracking-wider">
              Auto-fire mode
            </span>
          </div>
          <p className="text-xs leading-relaxed text-ink-400">
            Starts an order every 800ms. Great for showing Temporal handling
            continuous load without the workers falling over.
          </p>
          <button
            onClick={toggleAutoFire}
            className={clsx('w-full', autoFiring != null ? 'btn-primary' : 'btn-secondary')}
          >
            {autoFiring != null ? (
              <>
                <Square className="h-4 w-4" /> Stop firing
              </>
            ) : (
              <>
                <Flame className="h-4 w-4" /> Start firing
              </>
            )}
          </button>
        </div>
      </div>
    </div>
  );
}
