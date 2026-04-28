# web-ui

React + Vite + TypeScript + Tailwind dashboard for TemporalEats. Polls the order-api and renders live workflow progress.

## Stack

| Layer | Choice | Why |
|---|---|---|
| Framework | React 18 | Concurrent rendering, mature ecosystem |
| Build tool | Vite 5 | Near-instant HMR, ES modules native |
| Language | TypeScript (strict) | Shared types with the Java records |
| Styling | Tailwind 3 + custom tokens | Design consistency without a UI kit |
| Icons | lucide-react | Clean, consistent, huge set |

## Design language

The palette is intentional. It's not Temporal's corporate palette and it's not generic AI purple:

- **`ink` navy scale** — surfaces and text. Deep, almost-black background with a subtle radial glow gradient for depth.
- **`ember` orange** — anything live or in-progress. The active pipeline dot, the shimmer bar, the primary CTA, the "live" counter.
- **`nexus` magenta** — *reserved exclusively for Nexus cross-namespace calls*. The payment step in every progress pipeline is magenta — that's the visual payoff showing that one step is crossing a namespace boundary.
- **`success` green / `danger` red** — terminal states.
- **Inter** for UI text, **JetBrains Mono** for workflow IDs, confirmation codes, and technical bits.

## Component map

```
App.tsx
├── Header.tsx          — branded nav with Temporal UI link
├── StatsBar.tsx        — total / live / delivered / failed counters
├── LauncherPanel.tsx   — single, bulk slider, auto-fire toggle
└── OrderGrid.tsx
    └── OrderCard.tsx
        └── StagePipeline.tsx  — the 6-dot animated progress viz
```

## Data flow

1. User clicks **Place an order** in `LauncherPanel`.
2. The launcher calls `api.placeRandomOrder()`, gets back an order ID, and reports it up to `App`.
3. `App` adds the ID to its `orderIds` state. `OrderGrid` renders an `OrderCard` for it.
4. `OrderCard` uses the `useOrderStatus` hook, which polls `GET /api/orders/{id}` every second.
5. The hook stops polling automatically once the workflow reaches a terminal stage — no wasted requests.
6. Each card reports its status up to `App` via `onStatusChange` so `StatsBar` can aggregate across all cards without re-fetching.

## Running in dev

```bash
cd web-ui
npm install
npm run dev
# → http://localhost:5173
```

Vite proxies `/api/*` to `http://localhost:8080` (or whatever `VITE_API_BASE` is set to). Start `order-api` separately and you'll have sub-100ms HMR while iterating.

## Building for production

```bash
npm run build
# → dist/
```

The `infra/docker/Dockerfile.web` copies `dist/` into nginx and applies `infra/docker/nginx.conf`, which proxies `/api/*` to the `order-api` container over the compose network.

## Environment variables

Read at build time (Vite) and baked into the bundle:

| Var | Purpose | Default |
|---|---|---|
| `VITE_API_BASE` | Where dev-mode requests get proxied to | `http://localhost:8080` |
| `VITE_TEMPORAL_UI` | Where the header's "Temporal UI" button points | `http://localhost:8233` |

For runtime env (e.g. different API hosts per deploy), use an `env.js` pattern loaded from nginx — not covered in this demo.
