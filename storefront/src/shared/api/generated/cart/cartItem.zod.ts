/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const CartItem = zod.object({
  "productId": zod.uuid(),
  "quantity": zod.int()
})

export type CartItem = zod.input<typeof CartItem>;
export type CartItemOutput = zod.output<typeof CartItem>;
