/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const ErrorCode = zod.enum(['BAD_REQUEST', 'CART_FULL', 'CATALOG_UNAVAILABLE', 'CONCURRENT_UPDATE', 'INTERNAL_ERROR', 'METHOD_NOT_ALLOWED', 'NOT_ACCEPTABLE', 'NOT_ALLOWED', 'NOT_FOUND', 'NOT_LOGGED_IN', 'PRODUCT_NOT_FOUND', 'TEMPORARILY_UNAVAILABLE', 'TOO_MANY_REQUESTS', 'UNSUPPORTED_MEDIA_TYPE', 'VALIDATION_FAILED'])

export type ErrorCode = zod.input<typeof ErrorCode>;
export type ErrorCodeOutput = zod.output<typeof ErrorCode>;
