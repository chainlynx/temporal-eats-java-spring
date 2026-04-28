import { ExternalLink, UtensilsCrossed } from 'lucide-react';

const TEMPORAL_UI_URL =
  (import.meta as unknown as { env: Record<string, string> }).env
    .VITE_TEMPORAL_UI || 'http://localhost:8233';

export function Header() {
  return (
    <header className="sticky top-0 z-20 border-b border-white/5 bg-ink-950/80 backdrop-blur-md">
      <div className="mx-auto flex max-w-7xl items-center justify-between px-6 py-4">
        <div className="flex items-center gap-3">
          {/* Logo mark */}
          <div className="relative grid h-9 w-9 place-items-center rounded-xl bg-gradient-to-br from-ember-500 to-ember-600 shadow-glow-ember">
            <UtensilsCrossed className="h-4 w-4 text-ink-950" strokeWidth={2.5} />
          </div>
          <div>
            <h1 className="text-lg font-semibold tracking-tight">
              Temporal<span className="text-ember-500">Eats</span>
            </h1>
            <p className="font-mono text-[10px] uppercase tracking-[0.18em] text-ink-400">
              Durable order orchestration demo
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2">
          <a
            href={TEMPORAL_UI_URL}
            target="_blank"
            rel="noreferrer"
            className="btn-secondary"
          >
            Temporal UI
            <ExternalLink className="h-3.5 w-3.5" />
          </a>
        </div>
      </div>
    </header>
  );
}
