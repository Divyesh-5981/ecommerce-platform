import type { Route } from 'next';

// Next.js checks links against the routes, but only literal ones. For an address with a value
// inside, its documentation says to cast. Here is the only place where we do that.

export function productAddress(id: string): Route {
  // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- matches app/(shop)/products/[id]
  return `/products/${encodeURIComponent(id)}` as Route;
}

export function categoryAddress(slug: string): Route {
  // oxlint-disable-next-line typescript/no-unsafe-type-assertion -- matches app/(shop)/c/[slug]
  return `/c/${encodeURIComponent(slug)}` as Route;
}
