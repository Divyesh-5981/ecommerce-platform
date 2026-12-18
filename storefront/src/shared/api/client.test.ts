import { describe, expect, type Mock, test, vi } from 'vitest';
import { z } from 'zod';

import { createClient, type Send } from './client';

const answer = z.object({ name: z.string() });
const mug = () => Response.json({ name: 'Mug' });
const problem = (status: number, code: string, headers: HeadersInit = {}) =>
  Response.json({ status, code, traceId: 'abc', detail: 'Told by Java' }, { status, headers });
const lostConnection = () => Promise.reject(new TypeError('fetch failed'));
const tooSlow = () => Promise.reject(new DOMException('Too slow', 'TimeoutError'));

/** Gives one answer after the other, and the last one for ever. */
function backend(...answers: (() => Response | Promise<Response>)[]) {
  const send = vi.fn<Send>(async () => {
    const next = answers.length > 1 ? answers.shift() : answers[0];
    return next ? next() : mug();
  });
  const wait = vi.fn<(milliseconds: number) => Promise<void>>(async () => undefined);
  const call = createClient({ send, wait, url: 'http://shop.test', gatewayKey: 'the-key' });
  return { send, wait, call };
}

function sentBy(send: Mock<Send>): Request {
  const request = send.mock.lastCall?.[0];
  if (!request) {
    throw new Error('Nothing was sent');
  }
  return request;
}

describe('the request', () => {
  test('leaves out what is missing and repeats a name for a list', async () => {
    const { call, send } = backend(mug);
    await call({
      path: '/products',
      query: { q: 'a&b', sort: undefined, ids: ['1', '2'] },
      answer,
    });

    expect(sentBy(send).url).toBe('http://shop.test/api/v1/products?q=a%26b&ids=1&ids=2');
  });

  test('names the guest and proves who we are', async () => {
    const { call, send } = backend(mug);
    await call({ path: '/products', answer, guestAddress: '203.0.113.7' });

    expect(sentBy(send).headers.get('x-customer-address')).toBe('203.0.113.7');
    expect(sentBy(send).headers.get('x-storefront-key')).toBe('the-key');
  });

  test('keeps the key to itself if there is no guest', async () => {
    const { call, send } = backend(mug);
    await call({ path: '/cart', answer, token: 'a-token' });

    expect(sentBy(send).headers.get('authorization')).toBe('Bearer a-token');
    expect(sentBy(send).headers.has('x-storefront-key')).toBe(false);
  });
});

describe('failures', () => {
  test('carries everything that Java told us', async () => {
    const { call } = backend(() => problem(404, 'PRODUCT_NOT_FOUND'));

    await expect(call({ path: '/x', answer })).rejects.toMatchObject({
      name: 'ApiFailure',
      code: 'PRODUCT_NOT_FOUND',
      status: 404,
      traceId: 'abc',
      message: 'Told by Java',
    });
  });

  test.each([
    ['a code from a newer backend', () => problem(409, 'SOMETHING_NEW')],
    ['a page from a proxy', () => new Response('<h1>No</h1>', { status: 403 })],
    ['an answer without the name', () => Response.json({ title: 'Mug' })],
    ['an answer that is not JSON', () => new Response('Hello')],
    ['no content', () => new Response(null, { status: 204 })],
  ])('reports %s as unexpected', async (_, respond) => {
    const { call, send } = backend(respond);

    await expect(call({ path: '/x', answer })).rejects.toMatchObject({ code: 'UNEXPECTED_ANSWER' });
    expect(send).toHaveBeenCalledOnce();
  });

  test('notices an answer that stops halfway', async () => {
    const body = () =>
      new ReadableStream({ start: (stream) => stream.error(new TypeError('terminated')) });
    const { call } = backend(() => new Response(body()));

    await expect(call({ path: '/x', answer })).rejects.toMatchObject({ code: 'UNREACHABLE' });
  });

  test('stops waiting for a backend that never answers', async () => {
    // Like fetch, hold the request until it settles. Node links its signal to ours only weakly,
    // so a request that nobody holds can be collected and then never hears the timeout.
    const waiting: Request[] = [];
    const send: Send = (request) => {
      waiting.push(request);
      return new Promise((_, reject) => {
        request.signal.addEventListener('abort', () => reject(request.signal.reason));
      });
    };
    const call = createClient({ send, url: 'http://shop.test', gatewayKey: '' });

    await expect(call({ path: '/x', answer, timeoutMs: 20 })).rejects.toMatchObject({
      code: 'TIMED_OUT',
    });
    expect(waiting).toHaveLength(1);
  });

  test('does not hide our own mistakes', async () => {
    const { call } = backend(() => Promise.reject(new RangeError('a bug')));

    await expect(call({ path: '/x', answer })).rejects.toThrow(RangeError);
  });
});

describe('trying again', () => {
  test.each([
    ['no connection', lostConnection],
    ['503', () => problem(503, 'TEMPORARILY_UNAVAILABLE')],
    ['502 from a proxy', () => new Response('', { status: 502 })],
  ])('reads again after %s', async (_, failing) => {
    const { call, send, wait } = backend(failing, failing, mug);

    await expect(call({ path: '/x', answer })).resolves.toEqual({ name: 'Mug' });
    expect(send).toHaveBeenCalledTimes(3);
    const [first = 0, second = 0] = wait.mock.calls.map(([milliseconds]) => milliseconds);
    expect(first).toBeGreaterThanOrEqual(100);
    expect(first).toBeLessThanOrEqual(200);
    expect(second).toBeGreaterThanOrEqual(200);
    expect(second).toBeLessThanOrEqual(400);
  });

  test('gives up after three tries', async () => {
    const { call, send } = backend(lostConnection);

    await expect(call({ path: '/x', answer })).rejects.toMatchObject({ code: 'UNREACHABLE' });
    expect(send).toHaveBeenCalledTimes(3);
  });

  test.each([
    ['500', () => problem(500, 'INTERNAL_ERROR'), 'INTERNAL_ERROR'],
    ['404', () => problem(404, 'PRODUCT_NOT_FOUND'), 'PRODUCT_NOT_FOUND'],
    ['a slow answer', tooSlow, 'TIMED_OUT'],
  ])('does not read again after %s', async (_, failing, code) => {
    const { call, send } = backend(failing);

    await expect(call({ path: '/x', answer })).rejects.toMatchObject({ code });
    expect(send).toHaveBeenCalledOnce();
  });

  test('waits exactly as long as the backend says', async () => {
    const limited = () => problem(429, 'TOO_MANY_REQUESTS', { 'retry-after': '1' });
    const { call, wait } = backend(limited, mug);
    await call({ path: '/x', answer });

    expect(wait).toHaveBeenCalledExactlyOnceWith(1_000);
  });

  test('does not let a customer wait for long', async () => {
    const { call, send } = backend(() => problem(429, 'TOO_MANY_REQUESTS', { 'retry-after': '6' }));

    await expect(call({ path: '/x', answer })).rejects.toMatchObject({ retryAfterSeconds: 6 });
    expect(send).toHaveBeenCalledOnce();
  });

  test('never repeats a change', async () => {
    const { call, send } = backend(lostConnection);

    await expect(call({ method: 'PUT', path: '/x', body: {}, answer })).rejects.toMatchObject({
      code: 'UNREACHABLE',
    });
    expect(send).toHaveBeenCalledOnce();
  });

  test.each([
    ['no connection', lostConnection],
    ['a slow answer', tooSlow],
  ])('sends an order again after %s, with the same key and body', async (_, failing) => {
    const { call, send } = backend(failing, mug);
    const order = { method: 'POST', path: '/orders', body: { total: 5 }, answer } as const;
    await call({ ...order, idempotencyKey: 'one-purchase' });

    const requests = send.mock.calls.map(([request]) => request);
    expect(requests.map(({ headers }) => headers.get('idempotency-key'))).toEqual([
      'one-purchase',
      'one-purchase',
    ]);
    await expect(Promise.all(requests.map((request) => request.json()))).resolves.toEqual([
      { total: 5 },
      { total: 5 },
    ]);
  });
});
