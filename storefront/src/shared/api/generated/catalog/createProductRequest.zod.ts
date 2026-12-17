/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const createProductRequestCategoryMin = 1;

export const createProductRequestDescriptionMin = 0;
export const createProductRequestDescriptionMax = 5000;


export const createProductRequestDescriptionRegExp = new RegExp('^[^\\x00]*$');
export const createProductRequestNameMin = 0;
export const createProductRequestNameMax = 200;


export const createProductRequestNameRegExp = new RegExp('^[^\\x00]*$');
export const createProductRequestPriceAmountExclusiveMin = 0;

export const createProductRequestPriceCurrencyRegExp = new RegExp('^[A-Z]{3}$');
export const createProductRequestSkuRegExp = new RegExp('^[A-Z0-9-]{3,40}$');

export const CreateProductRequest = zod.object({
  "category": zod.string().min(createProductRequestCategoryMin),
  "description": zod.string().min(createProductRequestDescriptionMin).max(createProductRequestDescriptionMax).regex(createProductRequestDescriptionRegExp),
  "name": zod.string().min(createProductRequestNameMin).max(createProductRequestNameMax).regex(createProductRequestNameRegExp),
  "price": zod.object({
  "amount": zod.number().gt(createProductRequestPriceAmountExclusiveMin),
  "currency": zod.string().regex(createProductRequestPriceCurrencyRegExp)
}),
  "sku": zod.string().regex(createProductRequestSkuRegExp)
})

export type CreateProductRequest = zod.input<typeof CreateProductRequest>;
export type CreateProductRequestOutput = zod.output<typeof CreateProductRequest>;
