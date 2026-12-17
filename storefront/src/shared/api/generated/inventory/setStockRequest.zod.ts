/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const setStockRequestOnHandMin = 0;
export const setStockRequestOnHandMax = 1000000;


export const SetStockRequest = zod.object({
  "onHand": zod.int().min(setStockRequestOnHandMin).max(setStockRequestOnHandMax)
})

export type SetStockRequest = zod.input<typeof SetStockRequest>;
export type SetStockRequestOutput = zod.output<typeof SetStockRequest>;
