/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const ErrorCode = zod.enum(['BAD_REQUEST', 'CONCURRENT_UPDATE', 'DUPLICATE_SKU', 'INTERNAL_ERROR', 'METHOD_NOT_ALLOWED', 'NOT_ACCEPTABLE', 'NOT_ALLOWED', 'NOT_FOUND', 'NOT_LOGGED_IN', 'PRODUCT_NOT_FOUND', 'TEMPORARILY_UNAVAILABLE', 'TOO_MANY_REQUESTS', 'UNKNOWN_CATEGORY', 'UNSUPPORTED_MEDIA_TYPE', 'VALIDATION_FAILED'])

export type ErrorCode = zod.input<typeof ErrorCode>;
export type ErrorCodeOutput = zod.output<typeof ErrorCode>;
