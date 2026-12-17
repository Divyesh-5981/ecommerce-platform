/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const Problem = zod.object({
  "code": zod.enum(['BAD_REQUEST', 'CONCURRENT_UPDATE', 'DUPLICATE_SKU', 'INTERNAL_ERROR', 'METHOD_NOT_ALLOWED', 'NOT_ACCEPTABLE', 'NOT_ALLOWED', 'NOT_FOUND', 'NOT_LOGGED_IN', 'PRODUCT_NOT_FOUND', 'TEMPORARILY_UNAVAILABLE', 'TOO_MANY_REQUESTS', 'UNKNOWN_CATEGORY', 'UNSUPPORTED_MEDIA_TYPE', 'VALIDATION_FAILED']),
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
