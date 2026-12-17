import { isDeepStrictEqual } from 'node:util';

import { http, HttpResponse } from 'msw';

import {
  GetOrdersParams,
  type OrderResponse,
  PlaceOrderRequest,
} from '@/shared/api/generated/order';

import { page, problem, readBody, readQuery, requireId } from './answers';
import { itemsOf } from './cart';
import type { FindCustomer, PretendCustomer, PretendOrder } from './customers';
import { add } from './money';
import { statusOf, takeOutConfirmedOrders } from './order-progress';
import { findProduct } from './products';

/** The test card that a bank always refuses. */
const REFUSED_CARD = 'pm_card_visa_chargeDeclined';

const KEY = /^[\w-]{16,100}$/;

// Java wants a real text here, but the description of the API only says how long it may be.
const StrictOrder = PlaceOrderRequest.superRefine(({ deliveryAddress }, context) => {
  for (const name of ['recipient', 'line1', 'city'] as const) {
    if (deliveryAddress?.[name].trim() === '') {
      const path = ['deliveryAddress', name];
      context.addIssue({ code: 'custom', path, message: 'must not be blank' });
    }
  }
});

export function orders(customerOf: FindCustomer, now: () => number) {
  return [
    http.post('*/api/v1/orders', async ({ request }) => {
      const customer = customerOf(request);
      takeOutConfirmedOrders(customer, now());
      const key = request.headers.get('idempotency-key') ?? '';
      if (!KEY.test(key)) {
        throw problem(400, 'VALIDATION_FAILED', 'Request validation failed', [
          { field: 'key', message: 'must be 16 to 100 letters, digits, hyphens or underscores' },
        ]);
      }
      const order = place(customer, key, await readBody(request, StrictOrder), now());
      return HttpResponse.json(asAnswer(order, now()), { status: 202 });
    }),

    http.get('*/api/v1/orders', ({ request }) => {
      const newestFirst = customerOf(request).orders.toReversed();
      const summaries = newestFirst.map((order) => {
        const { id, status, total, createdAt } = asAnswer(order, now());
        return { id, status, total, createdAt };
      });
      return HttpResponse.json(page(summaries, readQuery(request, GetOrdersParams)));
    }),

    http.get('*/api/v1/orders/:id', ({ request, params }) => {
      const id = requireId(params['id']);
      const order = customerOf(request).orders.find((other) => other.id === id);
      if (!order) {
        throw problem(404, 'ORDER_NOT_FOUND', 'The order does not exist');
      }
      return HttpResponse.json(asAnswer(order, now()));
    }),
  ];
}

function place(
  customer: PretendCustomer,
  key: string,
  request: PlaceOrderRequest,
  placedAt: number,
): PretendOrder {
  const earlier = customer.orders.find((order) => order.key === key);
  if (earlier) {
    if (!isDeepStrictEqual(earlier.request, request)) {
      throw problem(409, 'IDEMPOTENCY_KEY_REUSED', 'This key belongs to a different order');
    }
    return earlier;
  }
  const items = itemsOf(customer);
  if (items.length === 0) {
    throw problem(409, 'CART_EMPTY', 'There is nothing in your cart');
  }
  const total = add(items.map((item) => item.total));
  if (!isDeepStrictEqual(total, request.expectedTotal)) {
    throw problem(409, 'PRICE_CHANGED', `The total is now ${total.currency} ${total.amount}`);
  }
  const order: PretendOrder = {
    id: crypto.randomUUID(),
    key,
    request,
    items,
    total,
    placedAt,
    outcome: outcomeOf(items, request),
    leftTheCart: false,
  };
  customer.orders.push(order);
  return order;
}

function outcomeOf(
  items: OrderResponse['items'],
  { paymentMethod }: PlaceOrderRequest,
): PretendOrder['outcome'] {
  if (items.some(({ productId, quantity }) => quantity > (findProduct(productId)?.stock ?? 0))) {
    return 'OUT_OF_STOCK';
  }
  return paymentMethod === REFUSED_CARD ? 'PAYMENT_REFUSED' : 'CONFIRMED';
}

function asAnswer(order: PretendOrder, now: number): OrderResponse {
  return {
    id: order.id,
    ...statusOf(order, now),
    items: order.items,
    total: order.total,
    deliveryAddress: order.request.deliveryAddress ?? null,
    createdAt: new Date(order.placedAt).toISOString(),
  };
}
