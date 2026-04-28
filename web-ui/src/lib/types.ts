// -------------------------------------------------------------------------
// Types mirroring the Java records in `common`. Keep field names in sync.
// -------------------------------------------------------------------------

export type OrderStage =
  | 'RECEIVED'
  | 'VALIDATING'
  | 'CHARGING_PAYMENT'
  | 'AWAITING_RESTAURANT'
  | 'RESTAURANT_REJECTED'
  | 'PREPARING'
  | 'DISPATCHING_DRIVER'
  | 'OUT_FOR_DELIVERY'
  | 'DELIVERED'
  | 'FAILED'
  | 'REFUNDED'
  | 'CANCELLED';

export interface StageEvent {
  stage: OrderStage;
  epochMillis: number;
  detail: string;
}

export interface OrderStatus {
  orderId: string;
  stage: OrderStage;
  restaurantName: string | null;
  customerName: string | null;
  timeline: StageEvent[];
  paymentConfirmation: string | null;
  driverName: string | null;
  failureReason: string | null;
}

export interface OrderAcceptedResponse {
  orderId: string;
  stage: string;
  message: string;
}

export interface BulkOrderResponse {
  started: number;
  orderIds: string[];
}

// ------------------------------------------------------------------------
// Derived UI helpers
// ------------------------------------------------------------------------

export const TERMINAL_STAGES: readonly OrderStage[] = [
  'DELIVERED',
  'FAILED',
  'REFUNDED',
  'CANCELLED',
  'RESTAURANT_REJECTED',
] as const;

export function isTerminal(stage: OrderStage): boolean {
  return (TERMINAL_STAGES as readonly OrderStage[]).includes(stage);
}

export function isFailureStage(stage: OrderStage): boolean {
  return stage === 'FAILED' || stage === 'REFUNDED' || stage === 'CANCELLED' || stage === 'RESTAURANT_REJECTED';
}

/**
 * The canonical happy-path ordering. Used to render the progress pipeline
 * so every card shows the same shape even when data arrives out of order.
 */
export const PIPELINE: readonly OrderStage[] = [
  'VALIDATING',
  'CHARGING_PAYMENT',
  'AWAITING_RESTAURANT',
  'PREPARING',
  'OUT_FOR_DELIVERY',
  'DELIVERED',
] as const;

export function stageLabel(stage: OrderStage): string {
  switch (stage) {
    case 'RECEIVED':            return 'Received';
    case 'VALIDATING':          return 'Validating';
    case 'CHARGING_PAYMENT':    return 'Charging';
    case 'AWAITING_RESTAURANT': return 'Awaiting restaurant';
    case 'RESTAURANT_REJECTED': return 'Rejected';
    case 'PREPARING':           return 'Preparing';
    case 'DISPATCHING_DRIVER':  return 'Dispatching';
    case 'OUT_FOR_DELIVERY':    return 'Out for delivery';
    case 'DELIVERED':           return 'Delivered';
    case 'FAILED':              return 'Failed';
    case 'REFUNDED':            return 'Refunded';
    case 'CANCELLED':           return 'Cancelled';
  }
}
