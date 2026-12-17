/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const itemPriceAmountExclusiveMin = 0;

export const itemPriceCurrencyRegExp = new RegExp('^[A-Z]{3}$');
export const itemTotalAmountExclusiveMin = 0;

export const itemTotalCurrencyRegExp = new RegExp('^[A-Z]{3}$');

export const Item = zod.object({
  "name": zod.string(),
  "price": zod.object({
  "amount": zod.number().gt(itemPriceAmountExclusiveMin),
  "currency": zod.string().regex(itemPriceCurrencyRegExp)
}),
  "productId": zod.uuid(),
  "quantity": zod.int(),
  "total": zod.object({
  "amount": zod.number().gt(itemTotalAmountExclusiveMin),
  "currency": zod.string().regex(itemTotalCurrencyRegExp)
})
})

export type Item = zod.input<typeof Item>;
export type ItemOutput = zod.output<typeof Item>;
