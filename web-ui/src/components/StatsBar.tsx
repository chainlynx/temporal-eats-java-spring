import { Activity, CheckCircle2, XCircle, Zap } from 'lucide-react';
import type { OrderStatus } from '../lib/types';
import { isFailureStage, isTerminal } from '../lib/types';

interface Props {
  statuses: (OrderStatus | null)[];
}

export function StatsBar({ statuses }: Props) {
  const known = statuses.filter((s): s is OrderStatus => s !== null);
  const live = known.filter((s) => !isTerminal(s.stage)).length;
  const delivered = known.filter((s) => s.stage === 'DELIVERED').length;
  const failed = known.filter((s) => isFailureStage(s.stage)).length;
  const total = statuses.length;

  return (
    <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
      <StatCard
        label="Total workflows"
        value={total}
        icon={<Zap className="h-3.5 w-3.5" />}
        tone="neutral"
      />
      <StatCard
        label="Live"
        value={live}
        icon={<Activity className="h-3.5 w-3.5" />}
        tone="ember"
        pulse={live > 0}
      />
      <StatCard
        label="Delivered"
        value={delivered}
        icon={<CheckCircle2 className="h-3.5 w-3.5" />}
        tone="success"
      />
      <StatCard
        label="Failed / refunded"
        value={failed}
        icon={<XCircle className="h-3.5 w-3.5" />}
        tone="danger"
      />
    </div>
  );
}

interface StatCardProps {
  label: string;
  value: number;
  icon: React.ReactNode;
  tone: 'neutral' | 'ember' | 'success' | 'danger';
  pulse?: boolean;
}

function StatCard({ label, value, icon, tone, pulse }: StatCardProps) {
  const toneClass = {
    neutral: 'text-ink-300',
    ember:   'text-ember-400',
    success: 'text-success',
    danger:  'text-danger',
  }[tone];

  return (
    <div className="surface px-4 py-3">
      <div className="flex items-center justify-between">
        <span className="text-[11px] uppercase tracking-wider text-ink-400">{label}</span>
        <span className={toneClass}>{icon}</span>
      </div>
      <div className={`mt-1 flex items-baseline gap-2`}>
        <span className={`font-mono text-2xl font-semibold ${toneClass}`}>{value}</span>
        {pulse && value > 0 && (
          <span className="inline-block h-1.5 w-1.5 animate-pulse rounded-full bg-ember-500 shadow-glow-ember" />
        )}
      </div>
    </div>
  );
}
