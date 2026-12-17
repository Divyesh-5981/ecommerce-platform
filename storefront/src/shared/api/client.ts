import type { z } from 'zod';

import { ApiFailure, failureFrom } from './failure';
import { repeat, type Repeats } from './repeat';

/** Takes a request to the backend. It is `fetch`, or the pretend API. */
export type Send = (request: Request) => Promise<Response>;

type QueryValue = string | number | readonly string[] | undefined;

interface Call<Answer> {
  readonly method?: 'GET' | 'POST' | 'PUT' | 'DELETE';
  readonly path: string;
  readonly query?: Readonly<Record<string, QueryValue>>;
  readonly body?: unknown;
  readonly answer: z.ZodType<Answer>;
  readonly token?: string;
  /** Guests have no token, so the gateway counts their requests by address. */
  readonly guestAddress?: string | undefined;
  readonly idempotencyKey?: string;
  readonly timeoutMs?: number;
}

export type Client = <Answer>(call: Call<Answer>) => Promise<Answer>;

interface Connection {
  readonly send: Send;
  readonly url: string;
  readonly gatewayKey: string;
  readonly wait?: (milliseconds: number) => Promise<unknown>;
}

const TIMEOUT_MS = 3_000;

export function createClient({ send, url, gatewayKey, wait }: Connection): Client {
  return (call) =>
    repeat(
      async () => {
        const response = await answerOf(call, () => send(requestFor(call, url, gatewayKey)));
        if (!response.ok) {
          throw await answerOf(call, () => failureFrom(response));
        }
        return read(response, call);
      },
      repeatsOf(call),
      wait,
    );
}

/** Repeats only what cannot happen twice. An old "two pieces" must not replace a newer "three". */
function repeatsOf({ method = 'GET', idempotencyKey }: Call<unknown>): Repeats {
  if (method === 'GET') {
    return { times: 2 };
  }
  return idempotencyKey === undefined ? { times: 0 } : { times: 1, evenAfterTimeout: true };
}

function requestFor(call: Call<unknown>, url: string, gatewayKey: string): Request {
  const address = new URL(`/api/v1${call.path}`, url);
  for (const [name, value] of Object.entries(call.query ?? {})) {
    for (const part of Array.isArray(value) ? value : [value]) {
      if (part !== undefined) {
        address.searchParams.append(name, String(part));
      }
    }
  }
  const headers = new Headers({ accept: 'application/json, application/problem+json' });
  if (call.token !== undefined) {
    headers.set('authorization', `Bearer ${call.token}`);
  }
  if (call.guestAddress !== undefined) {
    headers.set('x-customer-address', call.guestAddress);
    headers.set('x-storefront-key', gatewayKey);
  }
  if (call.idempotencyKey !== undefined) {
    headers.set('idempotency-key', call.idempotencyKey);
  }
  if (call.body !== undefined) {
    headers.set('content-type', 'application/json');
  }
  return new Request(address, {
    method: call.method ?? 'GET',
    headers,
    body: call.body === undefined ? null : JSON.stringify(call.body),
    signal: AbortSignal.timeout(call.timeoutMs ?? TIMEOUT_MS),
    cache: 'no-store',
  });
}

async function read<Answer>(response: Response, call: Call<Answer>): Promise<Answer> {
  const text = await answerOf(call, () => response.text());
  const answer = call.answer.safeParse(parse(text));
  if (!answer.success) {
    throw new ApiFailure('UNEXPECTED_ANSWER', `${nameOf(call)} does not fit its description`, {
      status: response.status,
      cause: answer.error,
    });
  }
  return answer.data;
}

function parse(text: string): unknown {
  try {
    return text === '' ? undefined : JSON.parse(text);
  } catch {
    return text;
  }
}

/** The connection can also break or hang while the answer is on its way. */
async function answerOf<T>(call: Call<unknown>, step: () => Promise<T>): Promise<T> {
  try {
    return await step();
  } catch (error) {
    if (error instanceof DOMException && error.name === 'TimeoutError') {
      throw new ApiFailure('TIMED_OUT', `${nameOf(call)} took too long`, { cause: error });
    }
    // The standard says that fetch reports every network problem like this.
    if (error instanceof TypeError) {
      throw new ApiFailure('UNREACHABLE', `${nameOf(call)} got no answer`, { cause: error });
    }
    throw error;
  }
}

/** Without the query, because a search can contain something private. */
function nameOf({ method = 'GET', path }: Call<unknown>): string {
  return `${method} ${path}`;
}
