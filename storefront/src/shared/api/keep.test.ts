import { expect, test, vi } from 'vitest';

import { keepFor } from './keep';

type Load = (question: string, guestAddress?: string) => Promise<string>;

function setUp() {
  let now = 0;
  const load = vi.fn<Load>(async (question) => `answer to ${question}`);
  const ask = keepFor(60, load, () => now);
  return { load, ask, pass: (seconds: number) => (now += seconds * 1_000) };
}

test('shares one answer with all guests, and the first one pays', async () => {
  const { ask, load } = setUp();
  await ask('mugs', '203.0.113.1');

  await expect(ask('mugs', '203.0.113.2')).resolves.toBe('answer to mugs');
  expect(load).toHaveBeenCalledExactlyOnceWith('mugs', '203.0.113.1');
});

test('asks again when the time is over', async () => {
  const { ask, load, pass } = setUp();
  await ask('mugs');
  pass(59);
  await ask('mugs');
  expect(load).toHaveBeenCalledTimes(1);
  pass(1);
  await ask('mugs');
  expect(load).toHaveBeenCalledTimes(2);
});

test('does not keep a failure', async () => {
  const { ask, load } = setUp();
  load.mockRejectedValueOnce(new Error('down'));

  await expect(ask('mugs')).rejects.toThrow('down');
  await expect(ask('mugs')).resolves.toBe('answer to mugs');
});

test('forgets the oldest, so nobody can fill the memory', async () => {
  const { ask, load } = setUp();
  await Promise.all(Array.from({ length: 501 }, (_, number) => ask(`search ${number}`)));
  load.mockClear();

  await ask('search 500');
  expect(load).not.toHaveBeenCalled();
  await ask('search 0');
  expect(load).toHaveBeenCalledOnce();
});
