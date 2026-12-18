import { getResponse } from 'msw';

import { problem } from './answers';
import { cart } from './cart';
import { catalog } from './catalog';
import { createCustomers } from './customers';
import { orders } from './orders';

/**
 * A test chooses one with the cookie "pretend-situation", to see how the shop behaves. Each one
 * names the paths of one backend service that then answers 503.
 */
const SITUATIONS: Readonly<Record<string, { service: string; paths: RegExp }>> = {
  'catalog-down': { service: 'Catalog', paths: /^\/api\/v1\/(products|categories)(\/|$)/ },
  'inventory-down': { service: 'Inventory', paths: /^\/api\/v1\/availability(\/|$)/ },
};

/** Answers like the Java backend, but without it. Tests and the public demo use it. */
export function createPretendApi(now: () => number = Date.now) {
  const customerOf = createCustomers();
  const handlers = [...catalog, ...cart(customerOf, now), ...orders(customerOf, now)];

  /** Anything else in the cookie is ignored. */
  return async (request: Request, situation?: string): Promise<Response> => {
    // Only our own keys: a cookie such as "constructor" must not find something of Object.
    const down =
      situation !== undefined && Object.hasOwn(SITUATIONS, situation)
        ? SITUATIONS[situation]
        : undefined;
    if (down?.paths.test(new URL(request.url).pathname)) {
      return problem(503, 'TEMPORARILY_UNAVAILABLE', `${down.service} is down, as the test asked`);
    }
    return (await getResponse(handlers, request)) ?? problem(404, 'NOT_FOUND', 'No such address');
  };
}
