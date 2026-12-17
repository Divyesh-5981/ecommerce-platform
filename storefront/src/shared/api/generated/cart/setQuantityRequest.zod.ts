/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const setQuantityRequestQuantityMin = 1;
export const setQuantityRequestQuantityMax = 99;


export const SetQuantityRequest = zod.object({
  "quantity": zod.int().min(setQuantityRequestQuantityMin).max(setQuantityRequestQuantityMax)
})

export type SetQuantityRequest = zod.input<typeof SetQuantityRequest>;
export type SetQuantityRequestOutput = zod.output<typeof SetQuantityRequest>;
