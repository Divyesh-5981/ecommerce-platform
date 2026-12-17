/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const priceRequestAmountExclusiveMin = 0;

export const priceRequestCurrencyRegExp = new RegExp('^[A-Z]{3}$');

export const PriceRequest = zod.object({
  "amount": zod.number().gt(priceRequestAmountExclusiveMin),
  "currency": zod.string().regex(priceRequestCurrencyRegExp)
})

export type PriceRequest = zod.input<typeof PriceRequest>;
export type PriceRequestOutput = zod.output<typeof PriceRequest>;
