/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const CartResponse = zod.object({
  "items": zod.array(zod.object({
  "availability": zod.enum(['FOR_SALE', 'NOT_FOR_SALE', 'UNKNOWN']),
  "name": zod.string().nullish(),
  "price": zod.union([zod.object({
  "amount": zod.number(),
  "currency": zod.string()
}),zod.null()]).optional(),
  "productId": zod.uuid(),
  "quantity": zod.int(),
  "total": zod.union([zod.object({
  "amount": zod.number(),
  "currency": zod.string()
}),zod.null()]).optional()
})),
  "pricesAvailable": zod.boolean(),
  "totals": zod.array(zod.object({
  "amount": zod.number(),
  "currency": zod.string()
}))
})

export type CartResponse = zod.input<typeof CartResponse>;
export type CartResponseOutput = zod.output<typeof CartResponse>;
