/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const postOrdersHeadersIdempotencyKeyRegExp = new RegExp('^[A-Za-z0-9_-]{16,100}$');

export const PostOrdersHeaders = zod.object({
  "Idempotency-Key": zod.string().regex(postOrdersHeadersIdempotencyKeyRegExp)
})

export type PostOrdersHeaders = zod.input<typeof PostOrdersHeaders>;
export type PostOrdersHeadersOutput = zod.output<typeof PostOrdersHeaders>;
