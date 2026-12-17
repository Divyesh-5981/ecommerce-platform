import { defineConfig } from 'orval';

/** The names in the description depend on the order in which Spring finds the controllers. */
function nameFromRoute(route: string, method: string): string {
  const words = route
    .replace('/api/v1/', '')
    .split('/')
    .map((part) => (/^\W/.test(part) ? `by-${part}` : part))
    .flatMap((part) => part.split(/\W+/))
    .filter(Boolean);
  return method + words.map((word) => word.charAt(0).toUpperCase() + word.slice(1)).join('');
}

const service = (name: string) => ({
  input: `./openapi/${name}.json`,
  output: {
    client: 'zod' as const,
    // Orval insists on one file with all endpoints. We only use the schemas.
    target: `./node_modules/.cache/orval/${name}.ts`,
    schemas: { path: `./src/shared/api/generated/${name}`, type: 'zod' as const },
    clean: true,
    override: {
      header: () => ['Made by "pnpm api:update". Do not edit.'],
      operationName: (_: unknown, route: string, method: string) => nameFromRoute(route, method),
    },
  },
});

export default defineConfig({
  catalog: service('catalog'),
  cart: service('cart'),
  order: service('order'),
  inventory: service('inventory'),
});
