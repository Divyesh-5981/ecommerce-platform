/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const PageResponseProductResponse = zod.object({
  "items": zod.array(zod.object({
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
})),
  "page": zod.int(),
  "size": zod.int(),
  "totalItems": zod.int(),
  "totalPages": zod.int()
})

export type PageResponseProductResponse = zod.input<typeof PageResponseProductResponse>;
export type PageResponseProductResponseOutput = zod.output<typeof PageResponseProductResponse>;
