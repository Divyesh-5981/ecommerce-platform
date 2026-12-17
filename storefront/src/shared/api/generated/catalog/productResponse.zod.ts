/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const ProductResponse = zod.object({
  "category": zod.object({
  "name": zod.string(),
  "slug": zod.string()
}),
  "description": zod.string(),
  "id": zod.uuid(),
  "name": zod.string(),
  "price": zod.object({
  "amount": zod.number(),
  "currency": zod.string()
}),
  "sku": zod.string(),
  "updatedAt": zod.iso.datetime({"offset":true}),
  "version": zod.int()
})

export type ProductResponse = zod.input<typeof ProductResponse>;
export type ProductResponseOutput = zod.output<typeof ProductResponse>;
