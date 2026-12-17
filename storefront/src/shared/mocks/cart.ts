import { http, HttpResponse } from 'msw';

import type { CartResponse } from '@/shared/api/generated/cart';
import { SetQuantityRequest } from '@/shared/api/generated/cart';

import { problem, readBody, requireId } from './answers';
import type { FindCustomer, PretendCustomer } from './customers';
import { add, times } from './money';
import { takeOutConfirmedOrders } from './order-progress';
import { findProduct } from './products';

const MOST_PRODUCTS = 50;

export function cart(customerOf: FindCustomer, now: () => number) {
  const current = (request: Request): PretendCustomer => {
    const customer = customerOf(request);
    takeOutConfirmedOrders(customer, now());
    return customer;
  };

  return [
    http.get('*/api/v1/cart', ({ request }) => HttpResponse.json(view(current(request)))),

    http.delete('*/api/v1/cart', ({ request }) => {
      current(request).cart.clear();
      return new HttpResponse(null, { status: 204 });
    }),

    http.put('*/api/v1/cart/items/:id', async ({ request, params }) => {
      const customer = current(request);
      const id = requireId(params['id']);
      const { quantity } = await readBody(request, SetQuantityRequest);
      if (!findProduct(id)) {
        throw problem(404, 'PRODUCT_NOT_FOUND', 'The product does not exist');
      }
      if (!customer.cart.has(id) && customer.cart.size >= MOST_PRODUCTS) {
        throw problem(409, 'CART_FULL', `A cart has room for ${MOST_PRODUCTS} products`);
      }
      customer.cart.set(id, quantity);
      return new HttpResponse(null, { status: 204 });
    }),

    http.delete('*/api/v1/cart/items/:id', ({ request, params }) => {
      current(request).cart.delete(requireId(params['id']));
      return new HttpResponse(null, { status: 204 });
    }),
  ];
}

function view(customer: PretendCustomer): CartResponse {
  const items = itemsOf(customer).map((item) => ({ ...item, availability: 'FOR_SALE' as const }));
  return {
    items,
    totals: items.length === 0 ? [] : [add(items.map(({ total }) => total))],
    pricesAvailable: true,
  };
}

export function itemsOf({ cart: quantities }: PretendCustomer) {
  return [...quantities]
    .toSorted(([a], [b]) => (a < b ? -1 : 1))
    .flatMap(([productId, quantity]) => {
      const product = findProduct(productId);
      return product
        ? {
            productId,
            quantity,
            name: product.name,
            price: product.price,
            total: times(product.price, quantity),
          }
        : [];
    });
}
