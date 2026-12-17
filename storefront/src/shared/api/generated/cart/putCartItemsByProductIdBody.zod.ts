/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const putCartItemsByProductIdBodyQuantityMin = 1;
export const putCartItemsByProductIdBodyQuantityMax = 99;


export const PutCartItemsByProductIdBody = zod.object({
  "quantity": zod.int().min(putCartItemsByProductIdBodyQuantityMin).max(putCartItemsByProductIdBodyQuantityMax)
})

export type PutCartItemsByProductIdBody = zod.input<typeof PutCartItemsByProductIdBody>;
export type PutCartItemsByProductIdBodyOutput = zod.output<typeof PutCartItemsByProductIdBody>;
