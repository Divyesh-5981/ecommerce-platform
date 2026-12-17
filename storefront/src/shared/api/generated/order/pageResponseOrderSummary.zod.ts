/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const pageResponseOrderSummaryItemsItemTotalAmountExclusiveMin = 0;

export const pageResponseOrderSummaryItemsItemTotalCurrencyRegExp = new RegExp('^[A-Z]{3}$');

export const PageResponseOrderSummary = zod.object({
  "items": zod.array(zod.object({
  "createdAt": zod.iso.datetime({"offset":true}),
  "id": zod.uuid(),
  "status": zod.enum(['PENDING', 'STOCK_RESERVED', 'CONFIRMED', 'CANCELLING', 'CANCELLED']),
  "total": zod.object({
  "amount": zod.number().gt(pageResponseOrderSummaryItemsItemTotalAmountExclusiveMin),
  "currency": zod.string().regex(pageResponseOrderSummaryItemsItemTotalCurrencyRegExp)
})
})),
  "page": zod.int(),
  "size": zod.int(),
  "totalItems": zod.int(),
  "totalPages": zod.int()
})

export type PageResponseOrderSummary = zod.input<typeof PageResponseOrderSummary>;
export type PageResponseOrderSummaryOutput = zod.output<typeof PageResponseOrderSummary>;
