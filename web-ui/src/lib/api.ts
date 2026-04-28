import type {
  BulkOrderResponse,
  OrderAcceptedResponse,
  OrderStatus,
} from './types';

// Vite replaces this at build time. In dev mode the vite proxy forwards /api.
// In docker/nginx, the nginx.conf forwards /api to order-api.
const BASE = '/api';

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const res = await fetch(`${BASE}${path}`, {
    ...init,
    headers: { 'Content-Type': 'application/json', ...(init?.headers ?? {}) },
  });
  if (!res.ok) {
    let detail = '';
    try {
      const body = await res.json();
      detail = body.detail || body.error || JSON.stringify(body);
    } catch {
      detail = await res.text();
    }
    throw new Error(`${res.status} ${res.statusText}: ${detail}`);
  }
  // No-body responses (202 Accepted from signal endpoints)
  if (res.status === 202 && res.headers.get('Content-Length') === '0') {
    return undefined as unknown as T;
  }
  const contentType = res.headers.get('Content-Type') || '';
  if (!contentType.includes('application/json')) {
    return undefined as unknown as T;
  }
  return res.json() as Promise<T>;
}

export const api = {
  placeRandomOrder: () =>
    request<OrderAcceptedResponse>('/orders/random', { method: 'POST' }),

  placeBulk: (count: number) =>
    request<BulkOrderResponse>(`/orders/bulk?count=${count}`, { method: 'POST' }),

  getStatus: (orderId: string) =>
    request<OrderStatus>(`/orders/${encodeURIComponent(orderId)}`),

  accept: (orderId: string) =>
    request<void>(`/orders/${encodeURIComponent(orderId)}/signals/accept`, {
      method: 'POST',
      body: JSON.stringify({}),
    }),

  reject: (orderId: string, reason: string) =>
    request<void>(`/orders/${encodeURIComponent(orderId)}/signals/reject`, {
      method: 'POST',
      body: JSON.stringify({ reason }),
    }),

  cancel: (orderId: string, reason: string) =>
    request<void>(`/orders/${encodeURIComponent(orderId)}/signals/cancel`, {
      method: 'POST',
      body: JSON.stringify({ reason }),
    }),
};
