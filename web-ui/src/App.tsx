import { useCallback, useState } from 'react';
import { Header } from './components/Header';
import { LauncherPanel } from './components/LauncherPanel';
import { OrderGrid } from './components/OrderGrid';
import { StatsBar } from './components/StatsBar';
import type { OrderStatus } from './lib/types';

export default function App() {
  // The list of workflow IDs we've launched in this session. Newest last.
  const [orderIds, setOrderIds] = useState<string[]>([]);

  // Aggregate statuses keyed by order ID. Each OrderCard reports up here so
  // the StatsBar can show fleet-wide counts without re-fetching.
  const [statuses, setStatuses] = useState<Record<string, OrderStatus | null>>({});

  const handleOrderStarted = useCallback((orderId: string) => {
    setOrderIds((prev) => [...prev, orderId]);
  }, []);

  const handleBulkStarted = useCallback((ids: string[]) => {
    setOrderIds((prev) => [...prev, ...ids]);
  }, []);

  const handleRemove = useCallback((orderId: string) => {
    setOrderIds((prev) => prev.filter((id) => id !== orderId));
    setStatuses((prev) => {
      const next = { ...prev };
      delete next[orderId];
      return next;
    });
  }, []);

  const handleClear = useCallback(() => {
    setOrderIds([]);
    setStatuses({});
  }, []);

  const handleStatusChange = useCallback(
    (orderId: string, status: OrderStatus | null) => {
      setStatuses((prev) => {
        // Avoid needless re-renders: compare stage only, which is what the
        // StatsBar actually cares about.
        if (prev[orderId]?.stage === status?.stage) return prev;
        return { ...prev, [orderId]: status };
      });
    },
    [],
  );

  const statusArray = orderIds.map((id) => statuses[id] ?? null);

  return (
    <div className="min-h-full bg-grid-faint bg-grid-24">
      <Header />
      <main className="mx-auto flex max-w-7xl flex-col gap-6 px-6 py-8">
        {/* Hero intro */}
        <section className="animate-fade-in">
          <div className="flex flex-col gap-2">
            <span className="chip w-fit text-ember-400">
              <span className="h-1.5 w-1.5 animate-pulse rounded-full bg-ember-500" />
              Spring Boot · Java 21 · Temporal SDK 1.34
            </span>
            <h2 className="max-w-3xl text-2xl font-semibold leading-tight tracking-tight sm:text-3xl">
              Durable, observable order orchestration —
              <span className="text-ink-400"> powered by Temporal workflows, </span>
              <span className="text-nexus-400">Nexus-bridged</span>
              <span className="text-ink-400"> payments, and child workflows for kitchen &amp; delivery.</span>
            </h2>
          </div>
        </section>

        <StatsBar statuses={statusArray} />

        <LauncherPanel
          onOrderStarted={handleOrderStarted}
          onBulkStarted={handleBulkStarted}
          onClear={handleClear}
          hasOrders={orderIds.length > 0}
        />

        <section className="flex flex-col gap-4">
          <div className="flex items-center justify-between">
            <h3 className="text-sm font-semibold uppercase tracking-wider text-ink-300">
              Live workflows
            </h3>
            {orderIds.length > 0 && (
              <span className="font-mono text-[11px] text-ink-400">
                {orderIds.length} total · polling every 1s
              </span>
            )}
          </div>
          <OrderGrid
            orderIds={orderIds}
            onRemove={handleRemove}
            onStatusChange={handleStatusChange}
          />
        </section>

        {/* Footer */}
        <footer className="mt-8 flex flex-wrap items-center justify-between gap-3 border-t border-white/5 pt-6 text-[11px] text-ink-500">
          <div className="flex items-center gap-3">
            <LegendDot color="bg-ember-500" label="Active step" />
            <LegendDot color="bg-nexus-500" label="Nexus call" />
            <LegendDot color="bg-success" label="Complete" />
            <LegendDot color="bg-danger" label="Failed / refunded" />
          </div>
          <span className="font-mono">
            Open the Temporal UI to see the full execution history for any workflow ID.
          </span>
        </footer>
      </main>
    </div>
  );
}

function LegendDot({ color, label }: { color: string; label: string }) {
  return (
    <span className="inline-flex items-center gap-1.5">
      <span className={`h-2 w-2 rounded-full ${color}`} />
      {label}
    </span>
  );
}
