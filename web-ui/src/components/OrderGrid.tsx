import { ChefHat } from 'lucide-react';
import type { OrderStatus } from '../lib/types';
import { OrderCard } from './OrderCard';

interface Props {
  orderIds: string[];
  onRemove: (orderId: string) => void;
  onStatusChange: (orderId: string, status: OrderStatus | null) => void;
}

export function OrderGrid({ orderIds, onRemove, onStatusChange }: Props) {
  if (orderIds.length === 0) {
    return (
      <div className="surface grid place-items-center px-6 py-20 text-center">
        <div className="grid h-14 w-14 place-items-center rounded-2xl bg-ember-500/10 text-ember-400">
          <ChefHat className="h-6 w-6" />
        </div>
        <h3 className="mt-4 text-base font-semibold">No orders yet</h3>
        <p className="mt-1 max-w-md text-sm text-ink-400">
          Place one or fire a bulk batch to watch OrderWorkflows move through the
          pipeline — validation, Nexus-backed payment, restaurant signal, kitchen
          and delivery child workflows.
        </p>
      </div>
    );
  }

  return (
    <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-3">
      {/* Render newest first — reverse a copy, not the original */}
      {[...orderIds].reverse().map((orderId) => (
        <OrderCard
          key={orderId}
          orderId={orderId}
          onRemove={onRemove}
          onStatusChange={onStatusChange}
        />
      ))}
    </div>
  );
}
