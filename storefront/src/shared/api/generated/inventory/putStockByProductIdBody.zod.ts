/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const putStockByProductIdBodyOnHandMin = 0;
export const putStockByProductIdBodyOnHandMax = 1000000;


export const PutStockByProductIdBody = zod.object({
  "onHand": zod.int().min(putStockByProductIdBodyOnHandMin).max(putStockByProductIdBodyOnHandMax)
})

export type PutStockByProductIdBody = zod.input<typeof PutStockByProductIdBody>;
export type PutStockByProductIdBodyOutput = zod.output<typeof PutStockByProductIdBody>;
