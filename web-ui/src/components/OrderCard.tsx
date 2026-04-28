import { useMemo, useState } from 'react';
import clsx from 'clsx';
import {
  AlertTriangle,
  Ban,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  CircleDot,
  Clock,
  CreditCard,
  Hash,
  MapPin,
  ThumbsDown,
  ThumbsUp,
  User,
  Utensils,
} from 'lucide-react';
import { useOrderStatus } from '../hooks/useOrderStatus';
import { api } from '../lib/api';
import { isFailureStage, isTerminal, stageLabel, type OrderStage } from '../lib/types';
import { StagePipeline } from './StagePipeline';

interface Props {
  orderId: string;
  onRemove: (orderId: string) => void;
  onStatusChange?: (orderId: string, status: ReturnType<typeof useOrderStatus>['status']) => void;
}

export function OrderCard({ orderId, onStatusChange }: Props) {
  const { status, error } = useOrderStatus(orderId);
  const [expanded, setExpanded] = useState(false);

  // Keep parent in sync so StatsBar counts update without duplicate fetches
  useMemo(() => onStatusChange?.(orderId, status), [status, orderId, onStatusChange]);

  const reachedStages = useMemo(() => {
    const set = new Set<OrderStage>();
    status?.timeline.forEach((e) => set.add(e.stage));
    return set;
  }, [status]);

  const stage = status?.stage ?? 'RECEIVED';
  const terminal = isTerminal(stage);
  const failure = isFailureStage(stage);

  return (
    <div
      className={clsx(
        'surface animate-slide-up relative overflow-hidden transition',
        failure && 'border-danger/30',
        stage === 'DELIVERED' && 'border-success/30',
      )}
    >
      {/* Colored glow strip along the top edge */}
      <div
        className={clsx(
          'absolute inset-x-0 top-0 h-[2px]',
          !terminal && 'bg-gradient-to-r from-ember-500 via-ember-400 to-ember-500',
          stage === 'DELIVERED' && 'bg-success',
          failure && 'bg-danger',
        )}
      />

      {/* Header */}
      <div className="px-4 pt-4">
        <div className="flex items-start justify-between gap-3">
          <div className="min-w-0 flex-1">
            <div className="flex items-center gap-2">
              <Utensils className="h-3.5 w-3.5 shrink-0 text-ember-400" />
              <span className="truncate text-sm font-semibold">
                {status?.restaurantName ?? 'Starting…'}
              </span>
            </div>
            <div className="mt-0.5 flex items-center gap-1.5 text-xs text-ink-400">
              <User className="h-3 w-3" />
              <span className="truncate">{status?.customerName ?? '—'}</span>
            </div>
          </div>
          <StageBadge stage={stage} />
        </div>

        <div className="mt-2 flex items-center gap-1.5">
          <Hash className="h-3 w-3 text-ink-400" />
          <span className="truncate font-mono text-[10px] text-ink-400">{orderId}</span>
        </div>
      </div>

      {/* Pipeline */}
      <div className="px-4">
        <StagePipeline currentStage={stage} reachedStages={reachedStages} />
      </div>

      {/* Live detail line - what the workflow is currently doing */}
      <div className="mx-4 mb-3 rounded-lg border border-white/5 bg-ink-950/60 px-3 py-2">
        <div className="flex items-start gap-2">
          <CircleDot
            className={clsx(
              'mt-0.5 h-3 w-3 shrink-0',
              !terminal && 'animate-pulse text-ember-400',
              stage === 'DELIVERED' && 'text-success',
              failure && 'text-danger',
            )}
          />
          <p className="text-xs leading-relaxed text-ink-200">
            {status?.timeline[status.timeline.length - 1]?.detail ?? 'Workflow starting…'}
          </p>
        </div>
        {error && (
          <div className="mt-2 flex items-center gap-1.5 text-[10px] text-warn">
            <AlertTriangle className="h-3 w-3" />
            {error}
          </div>
        )}
      </div>

      {/* Details — payment confirmation + driver */}
      {(status?.paymentConfirmation || status?.driverName) && (
        <div className="mx-4 mb-3 grid grid-cols-2 gap-2">
          {status?.paymentConfirmation && (
            <MiniStat
              icon={<CreditCard className="h-3 w-3" />}
              label="Payment (via Nexus)"
              value={status.paymentConfirmation}
              accent="nexus"
            />
          )}
          {status?.driverName && (
            <MiniStat
              icon={<MapPin className="h-3 w-3" />}
              label="Driver"
              value={status.driverName}
              accent="ember"
            />
          )}
        </div>
      )}

      {/* Action buttons for interactive signals while waiting on restaurant */}
      {stage === 'AWAITING_RESTAURANT' && (
        <div className="mx-4 mb-3 grid grid-cols-2 gap-2">
          <button
            onClick={() => api.accept(orderId)}
            className="inline-flex items-center justify-center gap-1.5 rounded-lg border border-success/40 bg-success/10 px-3 py-1.5 text-xs font-medium text-success transition hover:bg-success/20"
          >
            <ThumbsUp className="h-3 w-3" /> Accept
          </button>
          <button
            onClick={() => api.reject(orderId, 'Kitchen overloaded')}
            className="inline-flex items-center justify-center gap-1.5 rounded-lg border border-danger/40 bg-danger/10 px-3 py-1.5 text-xs font-medium text-danger transition hover:bg-danger/20"
          >
            <ThumbsDown className="h-3 w-3" /> Reject
          </button>
        </div>
      )}

      {!terminal && stage !== 'AWAITING_RESTAURANT' && (
        <div className="mx-4 mb-3">
          <button
            onClick={() => api.cancel(orderId, 'Customer requested cancel')}
            className="inline-flex w-full items-center justify-center gap-1.5 rounded-lg border border-white/5 bg-white/5 px-3 py-1.5 text-xs text-ink-300 transition hover:border-danger/30 hover:bg-danger/10 hover:text-danger"
          >
            <Ban className="h-3 w-3" /> Cancel order (signal)
          </button>
        </div>
      )}

      {/* Expandable timeline */}
      <div className="border-t border-white/5">
        <button
          onClick={() => setExpanded((e) => !e)}
          className="flex w-full items-center justify-between px-4 py-2 text-xs text-ink-400 transition hover:bg-white/5 hover:text-ink-200"
        >
          <span className="font-medium">Timeline · {status?.timeline.length ?? 0} events</span>
          {expanded ? <ChevronUp className="h-3.5 w-3.5" /> : <ChevronDown className="h-3.5 w-3.5" />}
        </button>
        {expanded && (
          <ol className="space-y-2 border-t border-white/5 bg-ink-950/40 px-4 py-3">
            {status?.timeline.map((e, i) => (
              <li key={i} className="flex items-start gap-2 text-[11px]">
                <Clock className="mt-0.5 h-3 w-3 shrink-0 text-ink-500" />
                <div className="flex-1">
                  <div className="flex items-center gap-2">
                    <span className="font-mono text-ink-300">{stageLabel(e.stage)}</span>
                    <span className="font-mono text-[10px] text-ink-500">
                      {new Date(e.epochMillis).toLocaleTimeString()}
                    </span>
                  </div>
                  <p className="mt-0.5 text-ink-400">{e.detail}</p>
                </div>
              </li>
            ))}
          </ol>
        )}
      </div>
    </div>
  );
}

function StageBadge({ stage }: { stage: OrderStage }) {
  const terminal = isTerminal(stage);
  const failure = isFailureStage(stage);

  return (
    <div
      className={clsx(
        'inline-flex shrink-0 items-center gap-1 rounded-md border px-2 py-1 font-mono text-[10px] uppercase tracking-wider',
        !terminal && 'border-ember-500/30 bg-ember-500/10 text-ember-400',
        stage === 'DELIVERED' && 'border-success/30 bg-success/10 text-success',
        failure && 'border-danger/30 bg-danger/10 text-danger',
      )}
    >
      {stage === 'DELIVERED' && <CheckCircle2 className="h-3 w-3" />}
      {failure && <AlertTriangle className="h-3 w-3" />}
      {!terminal && <span className="inline-block h-1 w-1 animate-pulse rounded-full bg-current" />}
      {stageLabel(stage)}
    </div>
  );
}

function MiniStat({
  icon,
  label,
  value,
  accent,
}: {
  icon: React.ReactNode;
  label: string;
  value: string;
  accent: 'ember' | 'nexus';
}) {
  return (
    <div
      className={clsx(
        'rounded-lg border px-2.5 py-1.5',
        accent === 'ember' && 'border-ember-500/20 bg-ember-500/5',
        accent === 'nexus' && 'border-nexus-500/20 bg-nexus-500/5',
      )}
    >
      <div
        className={clsx(
          'flex items-center gap-1 text-[9px] uppercase tracking-wider',
          accent === 'ember' && 'text-ember-400',
          accent === 'nexus' && 'text-nexus-400',
        )}
      >
        {icon}
        {label}
      </div>
      <div className="mt-0.5 truncate font-mono text-[11px] text-ink-100">{value}</div>
    </div>
  );
}
