import { z } from 'zod';

import type { Client } from './client';
import { CartResponse } from './generated/cart';
import {
  CategoryResponse,
  type GetProductsParams,
  PageResponseProductResponse,
  ProductResponse,
} from './generated/catalog';
import { AvailabilityResponse } from './generated/inventory';
import { OrderResponse, PageResponseOrderSummary, type PlaceOrderRequest } from './generated/order';
import { keepFor } from './keep';

const PRODUCT_SECONDS = 60;
const AVAILABILITY_SECONDS = 10;
/** The gateway gives up after 5 seconds. Its answer is better than our own "too slow". */
const ORDER_TIMEOUT_MS = 6_000;
/** A product page waits for the stock. Without a stock line it is still useful, slow it is not. */
const AVAILABILITY_TIMEOUT_MS = 1_500;

const nothing = z.undefined();

export type Shop = ReturnType<typeof createShop>;

/** Everything that the storefront asks the backend. */
export function createShop(call: Client) {
  return {
    products: keepFor(PRODUCT_SECONDS, (filter: GetProductsParams, guestAddress) =>
      call({
        path: '/products',
        query: filter,
        answer: PageResponseProductResponse,
        guestAddress,
      }),
    ),

    product: keepFor(PRODUCT_SECONDS, (id: string, guestAddress) =>
      call({ path: `/products/${encodeURIComponent(id)}`, answer: ProductResponse, guestAddress }),
    ),

    categories: keepFor(PRODUCT_SECONDS, (_: 'all', guestAddress) =>
      call({ path: '/categories', answer: z.array(CategoryResponse), guestAddress }),
    ),

    availability: keepFor(AVAILABILITY_SECONDS, (ids: readonly string[], guestAddress) =>
      call({
        path: '/availability',
        query: { ids },
        answer: z.array(AvailabilityResponse),
        guestAddress,
        timeoutMs: AVAILABILITY_TIMEOUT_MS,
      }),
    ),

    /** Always fresh, because a cart shows these prices. Products that are gone are left out. */
    productsForCart: (ids: readonly string[], guestAddress?: string) =>
      call({
        path: '/products/lookup',
        query: { ids },
        answer: z.array(ProductResponse),
        guestAddress,
      }),

    cart: (token: string) => call({ path: '/cart', answer: CartResponse, token }),

    setQuantity: (token: string, productId: string, quantity: number) =>
      call({
        method: 'PUT',
        path: `/cart/items/${encodeURIComponent(productId)}`,
        body: { quantity },
        answer: nothing,
        token,
      }),

    removeFromCart: (token: string, productId: string) =>
      call({
        method: 'DELETE',
        path: `/cart/items/${encodeURIComponent(productId)}`,
        answer: nothing,
        token,
      }),

    emptyCart: (token: string) => call({ method: 'DELETE', path: '/cart', answer: nothing, token }),

    /** Send the same key again for the same purchase, and it stays one order. */
    placeOrder: (token: string, idempotencyKey: string, order: PlaceOrderRequest) =>
      call({
        method: 'POST',
        path: '/orders',
        body: order,
        answer: OrderResponse,
        token,
        idempotencyKey,
        timeoutMs: ORDER_TIMEOUT_MS,
      }),

    orders: (token: string, page: number) =>
      call({ path: '/orders', query: { page }, answer: PageResponseOrderSummary, token }),

    order: (token: string, id: string) =>
      call({ path: `/orders/${encodeURIComponent(id)}`, answer: OrderResponse, token }),
  };
}
