/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const Item = zod.object({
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
})

export type Item = zod.input<typeof Item>;
export type ItemOutput = zod.output<typeof Item>;
