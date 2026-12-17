/**
 * Copies what the running backend says about its API into openapi/. Our types are made from it.
 *
 * pnpm api:update
 */
import { writeFile } from 'node:fs/promises';

import { z } from 'zod';

const SERVICES = ['catalog', 'cart', 'order', 'inventory'];

const { SHOP_URL } = z
  .object({ SHOP_URL: z.url().default('http://127.0.0.1:8000') })
  .parse(process.env);

/** The backend lists its parts in any order. Sorted, a difference is always a real one. */
function sorted(value: unknown): unknown {
  if (Array.isArray(value)) {
    return value.map(sorted);
  }
  if (typeof value === 'object' && value !== null) {
    return Object.fromEntries(
      Object.entries(value)
        .toSorted(([a], [b]) => (a < b ? -1 : 1))
        .map(([key, part]) => [key, sorted(part)]),
    );
  }
  return value;
}

async function copy(service: string): Promise<void> {
  const answer = await fetch(`${SHOP_URL}/docs/${service}`);
  if (!answer.ok) {
    throw new Error(`The description of ${service} answered ${answer.status}`);
  }
  // The address of the server differs from place to place.
  const { servers: _, ...description } = z.looseObject({}).parse(await answer.json());
  await writeFile(`openapi/${service}.json`, `${JSON.stringify(sorted(description), null, 2)}\n`);
}

await Promise.all(SERVICES.map(copy));
