/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const orderSummaryTotalAmountExclusiveMin = 0;

export const orderSummaryTotalCurrencyRegExp = new RegExp('^[A-Z]{3}$');

export const OrderSummary = zod.object({
  "createdAt": zod.iso.datetime({"offset":true}),
  "id": zod.uuid(),
  "status": zod.enum(['PENDING', 'STOCK_RESERVED', 'CONFIRMED', 'CANCELLING', 'CANCELLED']),
  "total": zod.object({
  "amount": zod.number().gt(orderSummaryTotalAmountExclusiveMin),
  "currency": zod.string().regex(orderSummaryTotalCurrencyRegExp)
})
})

export type OrderSummary = zod.input<typeof OrderSummary>;
export type OrderSummaryOutput = zod.output<typeof OrderSummary>;
