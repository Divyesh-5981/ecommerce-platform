import type { OrderResponse } from '@/shared/api/generated/order';

import type { PretendCustomer, PretendOrder } from './customers';

const STOCK_DECIDED_MS = 800;
const PAYMENT_DECIDED_MS = 2_000;
const STOCK_RETURNED_MS = 2_600;

/** An order has no timer. Its age says how far it is, so it also goes on after a restart. */
export function statusOf(
  { outcome, placedAt }: PretendOrder,
  now: number,
): Pick<OrderResponse, 'status' | 'cancelReason'> {
  const age = now - placedAt;
  if (age < STOCK_DECIDED_MS) {
    return { status: 'PENDING', cancelReason: null };
  }
  if (outcome === 'OUT_OF_STOCK') {
    return { status: 'CANCELLED', cancelReason: outcome };
  }
  if (age < PAYMENT_DECIDED_MS) {
    return { status: 'STOCK_RESERVED', cancelReason: null };
  }
  if (outcome === 'CONFIRMED') {
    return { status: 'CONFIRMED', cancelReason: null };
  }
  return { status: age < STOCK_RETURNED_MS ? 'CANCELLING' : 'CANCELLED', cancelReason: outcome };
}

/** Takes out what was bought, once. What the customer added in the meantime stays. */
export function takeOutConfirmedOrders({ cart, orders }: PretendCustomer, now: number): void {
  for (const order of orders) {
    if (!order.leftTheCart && statusOf(order, now).status === 'CONFIRMED') {
      order.leftTheCart = true;
      for (const { productId, quantity } of order.items) {
        const rest = (cart.get(productId) ?? 0) - quantity;
        if (rest > 0) {
          cart.set(productId, rest);
        } else {
          cart.delete(productId);
        }
      }
    }
  }
}
