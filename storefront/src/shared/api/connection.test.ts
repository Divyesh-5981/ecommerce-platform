import { afterEach, expect, test, vi } from 'vitest';
import { z } from 'zod';

import { connect } from './connection';

// A plain number, because Vitest resets its own counters before each test.
const pretendApi = vi.hoisted(() => ({ loaded: 0 }));

vi.mock('@/shared/mocks/pretend-api', () => {
  pretendApi.loaded += 1;
  return { createPretendApi: () => async () => Response.json('pretend') };
});

afterEach(() => vi.unstubAllGlobals());

test('never loads the pretend API when the real one is used', async () => {
  vi.stubGlobal('fetch', async () => Response.json('real'));
  const call = connect({
    API: 'real',
    API_URL: 'http://shop.test',
    STOREFRONT_GATEWAY_KEY: 'a-key',
    SITE_URL: 'http://localhost:3000',
  });

  await expect(call({ path: '/x', answer: z.string() })).resolves.toBe('real');
  expect(pretendApi.loaded).toBe(0);
});

test('needs no network for the pretend API', async () => {
  vi.stubGlobal('fetch', () => expect.fail('Somebody used the network'));
  const call = connect({ API: 'pretend', SITE_URL: 'http://localhost:3000' });

  await expect(call({ path: '/x', answer: z.string() })).resolves.toBe('pretend');
  expect(pretendApi.loaded).toBe(1);
});
