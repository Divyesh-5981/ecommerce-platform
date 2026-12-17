/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const Problem = zod.object({
  "code": zod.enum(['BAD_REQUEST', 'CART_EMPTY', 'CART_UNAVAILABLE', 'CATALOG_UNAVAILABLE', 'CONCURRENT_UPDATE', 'EMAIL_NOT_VERIFIED', 'IDEMPOTENCY_KEY_REUSED', 'INTERNAL_ERROR', 'METHOD_NOT_ALLOWED', 'MIXED_CURRENCIES', 'NOT_ACCEPTABLE', 'NOT_ALLOWED', 'NOT_FOUND', 'NOT_LOGGED_IN', 'ORDER_NOT_FOUND', 'PRICE_CHANGED', 'PRODUCT_NOT_FOR_SALE', 'TEMPORARILY_UNAVAILABLE', 'TOO_MANY_REQUESTS', 'UNSUPPORTED_MEDIA_TYPE', 'VALIDATION_FAILED']),
  "detail": zod.string().optional(),
  "errors": zod.array(zod.object({
  "field": zod.string(),
  "message": zod.string()
})).optional().describe('Only with VALIDATION_FAILED'),
  "instance": zod.string().optional(),
  "status": zod.int(),
  "title": zod.string().optional(),
  "traceId": zod.string().optional().describe('Only for failures on our side')
}).describe('RFC 9457, with a code that does not change')

export type Problem = zod.input<typeof Problem>;
export type ProblemOutput = zod.output<typeof Problem>;
