/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const getOrdersParamsPageDefault = 0;
export const getOrdersParamsPageMin = 0;
export const getOrdersParamsPageMax = 1000;

export const getOrdersParamsSizeDefault = 20;
export const getOrdersParamsSizeMin = 1;
export const getOrdersParamsSizeMax = 100;


export const GetOrdersParams = zod.object({
  "page": zod.int().min(getOrdersParamsPageMin).max(getOrdersParamsPageMax).default(getOrdersParamsPageDefault),
  "size": zod.int().min(getOrdersParamsSizeMin).max(getOrdersParamsSizeMax).default(getOrdersParamsSizeDefault)
})

export type GetOrdersParams = zod.input<typeof GetOrdersParams>;
export type GetOrdersParamsOutput = zod.output<typeof GetOrdersParams>;
