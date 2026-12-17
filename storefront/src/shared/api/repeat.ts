import { setTimeout as pause } from 'node:timers/promises';

import { ApiFailure } from './failure';

const FIRST_PAUSE_MS = 200;
/** A customer is waiting. After that long, an honest message is better than silence. */
const LONGEST_PAUSE_MS = 2_000;
const PASSES_BY_ITSELF = new Set([429, 502, 503, 504]);

export interface Repeats {
  readonly times: number;
  /** A slow backend gets slower with more questions, so only an order is worth it. */
  readonly evenAfterTimeout?: boolean;
}

/** Tries again if the failure will probably pass, and if the backend lets us. */
export async function repeat<T>(
  attempt: () => Promise<T>,
  repeats: Repeats,
  wait: (milliseconds: number) => Promise<unknown> = pause,
  done = 0,
): Promise<T> {
  try {
    return await attempt();
  } catch (error) {
    const pauseMs = error instanceof ApiFailure ? pauseAfter(error, done) : Infinity;
    if (done >= repeats.times || pauseMs > LONGEST_PAUSE_MS || !mayPass(error, repeats)) {
      throw error;
    }
    await wait(pauseMs);
    return repeat(attempt, repeats, wait, done + 1);
  }
}

function mayPass(error: unknown, { evenAfterTimeout = false }: Repeats): boolean {
  if (!(error instanceof ApiFailure)) {
    return false;
  }
  return error.status === undefined
    ? error.code !== 'TIMED_OUT' || evenAfterTimeout
    : PASSES_BY_ITSELF.has(error.status);
}

/** The random part keeps many storefronts from coming back at the same moment. */
function pauseAfter({ retryAfterSeconds }: ApiFailure, done: number): number {
  return retryAfterSeconds === undefined
    ? FIRST_PAUSE_MS * 2 ** done * (0.5 + Math.random() / 2)
    : retryAfterSeconds * 1_000;
}
