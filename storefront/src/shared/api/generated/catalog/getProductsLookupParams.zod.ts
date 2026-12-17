/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const getProductsLookupParamsIdsMin = 1;
export const getProductsLookupParamsIdsMax = 50;


export const GetProductsLookupParams = zod.object({
  "ids": zod.array(zod.uuid()).min(getProductsLookupParamsIdsMin).max(getProductsLookupParamsIdsMax)
})

export type GetProductsLookupParams = zod.input<typeof GetProductsLookupParams>;
export type GetProductsLookupParamsOutput = zod.output<typeof GetProductsLookupParams>;
