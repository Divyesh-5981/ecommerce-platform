import { getResponse } from 'msw';

import { problem } from './answers';
import { cart } from './cart';
import { catalog } from './catalog';
import { createCustomers } from './customers';
import { orders } from './orders';

/** Answers like the Java backend, but without it. Tests and the public demo use it. */
export function createPretendApi(now: () => number = Date.now) {
  const customerOf = createCustomers();
  const handlers = [...catalog, ...cart(customerOf, now), ...orders(customerOf, now)];

  return async (request: Request): Promise<Response> =>
    (await getResponse(handlers, request)) ?? problem(404, 'NOT_FOUND', 'No such address');
}
