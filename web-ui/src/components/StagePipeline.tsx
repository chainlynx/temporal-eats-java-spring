import clsx from 'clsx';
import { Check, X } from 'lucide-react';
import {
  PIPELINE,
  isFailureStage,
  isTerminal,
  stageLabel,
  type OrderStage,
} from '../lib/types';

interface Props {
  currentStage: OrderStage;
  reachedStages: Set<OrderStage>;
}

/**
 * Animated progress pipeline. 6 dots connected by lines. The current stage
 * glows; passed stages are filled; future stages are muted. Failure paints
 * everything remaining red.
 *
 * The CHARGING_PAYMENT dot is drawn in magenta because that's the Nexus
 * step — gives you a visible "this one crossed the namespace boundary" cue.
 */
export function StagePipeline({ currentStage, reachedStages }: Props) {
  const failed = isFailureStage(currentStage);
  const currentIdx = PIPELINE.indexOf(currentStage);

  return (
    <div className="flex items-center gap-1.5 px-1 py-2">
      {PIPELINE.map((stage, i) => {
        const isNexusStep = stage === 'CHARGING_PAYMENT';
        const isActive    = stage === currentStage && !isTerminal(currentStage);
        const isReached   = reachedStages.has(stage) || (currentIdx >= 0 && i < currentIdx);
        const isComplete  = isReached || (currentStage === 'DELIVERED' && i < PIPELINE.length);

        return (
          <div key={stage} className="flex flex-1 items-center gap-1.5">
            <Dot
              label={stageLabel(stage)}
              active={isActive}
              complete={isComplete}
              failed={failed && !isComplete}
              nexus={isNexusStep}
            />
            {i < PIPELINE.length - 1 && (
              <div
                className={clsx(
                  'relative h-0.5 flex-1 overflow-hidden rounded-full',
                  isComplete && !failed && 'bg-ember-500/60',
                  !isComplete && !failed && 'bg-white/5',
                  failed && i < currentIdx && 'bg-danger/40',
                  failed && i >= currentIdx && 'bg-white/5',
                )}
              >
                {isActive && !failed && (
                  <div
                    className={clsx(
                      'absolute inset-0',
                      isNexusStep ? 'shimmer-bar-nexus' : 'shimmer-bar',
                    )}
                  />
                )}
              </div>
            )}
          </div>
        );
      })}
    </div>
  );
}

interface DotProps {
  label: string;
  active: boolean;
  complete: boolean;
  failed: boolean;
  nexus: boolean;
}

function Dot({ label, active, complete, failed, nexus }: DotProps) {
  return (
    <div className="group relative flex flex-col items-center">
      <div
        className={clsx(
          'grid h-5 w-5 place-items-center rounded-full border-2 transition-all',
          // Active — glowing dot
          active && !nexus &&
            'border-ember-500 bg-ember-500/20 shadow-glow-ember',
          active && nexus &&
            'border-nexus-500 bg-nexus-500/20 shadow-glow-nexus',
          // Complete — filled checkmark
          complete && !active &&
            'border-success bg-success/20 shadow-glow-success',
          // Failed or abandoned
          failed && !complete && 'border-danger/40 bg-danger/10',
          // Future
          !active && !complete && !failed && 'border-white/10 bg-ink-800',
        )}
      >
        {complete && !active && <Check className="h-2.5 w-2.5 text-success" strokeWidth={3} />}
        {failed && !complete && <X className="h-2.5 w-2.5 text-danger/80" strokeWidth={3} />}
        {active && (
          <span
            className={clsx(
              'h-1.5 w-1.5 animate-pulse-slow rounded-full',
              nexus ? 'bg-nexus-400' : 'bg-ember-400',
            )}
          />
        )}
      </div>

      {/* Tooltip on hover */}
      <div className="pointer-events-none absolute -top-8 whitespace-nowrap rounded-md border border-white/10 bg-ink-800 px-2 py-1 text-[10px] font-medium text-ink-100 opacity-0 shadow-card transition group-hover:opacity-100">
        {label}
        {nexus && (
          <span className="ml-1.5 font-mono text-[9px] text-nexus-400">NEXUS</span>
        )}
      </div>
    </div>
  );
}
