/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const amountAmountExclusiveMin = 0;

export const amountCurrencyRegExp = new RegExp('^[A-Z]{3}$');

export const Amount = zod.object({
  "amount": zod.number().gt(amountAmountExclusiveMin),
  "currency": zod.string().regex(amountCurrencyRegExp)
})

export type Amount = zod.input<typeof Amount>;
export type AmountOutput = zod.output<typeof Amount>;
