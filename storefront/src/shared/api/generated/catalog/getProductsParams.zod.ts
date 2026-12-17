/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const getProductsParamsQMin = 0;
export const getProductsParamsQMax = 100;

export const getProductsParamsMinPriceMin = 0;

export const getProductsParamsMaxPriceMin = 0;

export const getProductsParamsPageDefault = 0;
export const getProductsParamsPageMin = 0;
export const getProductsParamsPageMax = 1000;

export const getProductsParamsSizeDefault = 20;
export const getProductsParamsSizeMin = 1;
export const getProductsParamsSizeMax = 100;


export const GetProductsParams = zod.object({
  "q": zod.string().min(getProductsParamsQMin).max(getProductsParamsQMax).optional(),
  "category": zod.string().optional(),
  "minPrice": zod.number().min(getProductsParamsMinPriceMin).optional(),
  "maxPrice": zod.number().min(getProductsParamsMaxPriceMin).optional(),
  "sort": zod.enum(['NAME', 'PRICE_LOW_FIRST', 'PRICE_HIGH_FIRST', 'NEWEST']).optional(),
  "page": zod.int().min(getProductsParamsPageMin).max(getProductsParamsPageMax).default(getProductsParamsPageDefault),
  "size": zod.int().min(getProductsParamsSizeMin).max(getProductsParamsSizeMax).default(getProductsParamsSizeDefault)
})

export type GetProductsParams = zod.input<typeof GetProductsParams>;
export type GetProductsParamsOutput = zod.output<typeof GetProductsParams>;
