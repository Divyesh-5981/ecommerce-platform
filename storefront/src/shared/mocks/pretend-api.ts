import { getResponse } from 'msw';

import { problem } from './answers';
import { cart } from './cart';
import { catalog } from './catalog';
import { createCustomers } from './customers';
import { orders } from './orders';

/** A test chooses one with the cookie "pretend-situation", to see how the shop behaves. */
const SITUATIONS = ['catalog-down'] as const;

const CATALOG_PATHS = /^\/api\/v1\/(products|categories)(\/|$)/;

/** Answers like the Java backend, but without it. Tests and the public demo use it. */
export function createPretendApi(now: () => number = Date.now) {
  const customerOf = createCustomers();
  const handlers = [...catalog, ...cart(customerOf, now), ...orders(customerOf, now)];

  /** Anything else in the cookie is ignored. */
  return async (request: Request, situation?: string): Promise<Response> => {
    if (situation === SITUATIONS[0] && CATALOG_PATHS.test(new URL(request.url).pathname)) {
      return problem(503, 'TEMPORARILY_UNAVAILABLE', 'Catalog is down, as the test asked');
    }
    return (await getResponse(handlers, request)) ?? problem(404, 'NOT_FOUND', 'No such address');
  };
}
