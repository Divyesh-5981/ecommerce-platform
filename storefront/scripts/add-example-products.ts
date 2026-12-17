/**
 * Fills an empty shop with products, through the same API that an admin would use. You can run it
 * again at any time: it only adds what is missing.
 *
 * pnpm example-products
 */
import { readFile } from 'node:fs/promises';
import { setTimeout as pause } from 'node:timers/promises';

import { z } from 'zod';

const PAGE_SIZE = 100;
const SECOND = 1000;

const settings = z
  .object({
    SMOKE_ADMIN_SECRET: z.string().min(1),
    SHOP_URL: z.url().default('http://127.0.0.1:8000'),
    LOGIN_URL: z.url().default('http://localhost:8180/realms/shop'),
  })
  .parse(process.env);

const exampleProducts = z
  .array(z.object({ sku: z.string(), stock: z.int() }).loose())
  .parse(JSON.parse(await readFile('example-data/products.json', 'utf8')));

async function logIn(): Promise<string> {
  const answer = await fetch(`${settings.LOGIN_URL}/protocol/openid-connect/token`, {
    method: 'POST',
    body: new URLSearchParams({
      grant_type: 'client_credentials',
      client_id: 'smoke-admin',
      client_secret: settings.SMOKE_ADMIN_SECRET,
    }),
  });
  return z.object({ access_token: z.string() }).parse(await answer.json()).access_token;
}

const token = await logIn();

/** Waits as long as the shop says, because so many requests are more than one person may send. */
async function call(method: string, path: string, body?: unknown): Promise<unknown> {
  const answer = await fetch(`${settings.SHOP_URL}/api/v1${path}`, {
    method,
    headers: { authorization: `Bearer ${token}`, 'content-type': 'application/json' },
    ...(body === undefined ? {} : { body: JSON.stringify(body) }),
  });
  if (answer.status === 429) {
    await pause(Number(answer.headers.get('retry-after') ?? 1) * SECOND);
    return call(method, path, body);
  }
  if (!answer.ok) {
    throw new Error(`${method} ${path} answered ${answer.status}: ${await answer.text()}`);
  }
  return answer.json();
}

async function skusInTheShop(page = 0): Promise<string[]> {
  const { items, totalPages } = z
    .object({ items: z.array(z.object({ sku: z.string() })), totalPages: z.int() })
    .parse(await call('GET', `/products?size=${PAGE_SIZE}&page=${page}`));
  const skus = items.map(({ sku }) => sku);
  return page + 1 < totalPages ? [...skus, ...(await skusInTheShop(page + 1))] : skus;
}

const known = new Set(await skusInTheShop());
const missing = exampleProducts.filter(({ sku }) => !known.has(sku));

for (const { stock, ...product } of missing) {
  // One after the other, so that "newest first" keeps the order of the file.
  // oxlint-disable-next-line no-await-in-loop
  const { id } = z.object({ id: z.uuid() }).parse(await call('POST', '/products', product));
  // oxlint-disable-next-line no-await-in-loop
  await call('PUT', `/stock/${id}`, { onHand: stock });
}

process.stdout.write(
  `Added ${missing.length} products. ${known.size} were there before, and stay as they are.\n`,
);
