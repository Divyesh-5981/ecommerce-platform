/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const ErrorCode = zod.enum(['BAD_REQUEST', 'CART_EMPTY', 'CART_UNAVAILABLE', 'CATALOG_UNAVAILABLE', 'CONCURRENT_UPDATE', 'EMAIL_NOT_VERIFIED', 'IDEMPOTENCY_KEY_REUSED', 'INTERNAL_ERROR', 'METHOD_NOT_ALLOWED', 'MIXED_CURRENCIES', 'NOT_ACCEPTABLE', 'NOT_ALLOWED', 'NOT_FOUND', 'NOT_LOGGED_IN', 'ORDER_NOT_FOUND', 'PRICE_CHANGED', 'PRODUCT_NOT_FOR_SALE', 'TEMPORARILY_UNAVAILABLE', 'TOO_MANY_REQUESTS', 'UNSUPPORTED_MEDIA_TYPE', 'VALIDATION_FAILED'])

export type ErrorCode = zod.input<typeof ErrorCode>;
export type ErrorCodeOutput = zod.output<typeof ErrorCode>;
