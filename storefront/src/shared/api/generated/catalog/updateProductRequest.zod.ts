/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const updateProductRequestCategoryMin = 1;

export const updateProductRequestDescriptionMin = 0;
export const updateProductRequestDescriptionMax = 5000;


export const updateProductRequestDescriptionRegExp = new RegExp('^[^\\x00]*$');
export const updateProductRequestNameMin = 0;
export const updateProductRequestNameMax = 200;


export const updateProductRequestNameRegExp = new RegExp('^[^\\x00]*$');
export const updateProductRequestPriceAmountExclusiveMin = 0;

export const updateProductRequestPriceCurrencyRegExp = new RegExp('^[A-Z]{3}$');

export const UpdateProductRequest = zod.object({
  "category": zod.string().min(updateProductRequestCategoryMin),
  "description": zod.string().min(updateProductRequestDescriptionMin).max(updateProductRequestDescriptionMax).regex(updateProductRequestDescriptionRegExp),
  "name": zod.string().min(updateProductRequestNameMin).max(updateProductRequestNameMax).regex(updateProductRequestNameRegExp),
  "price": zod.object({
  "amount": zod.number().gt(updateProductRequestPriceAmountExclusiveMin),
  "currency": zod.string().regex(updateProductRequestPriceCurrencyRegExp)
}),
  "version": zod.int()
})

export type UpdateProductRequest = zod.input<typeof UpdateProductRequest>;
export type UpdateProductRequestOutput = zod.output<typeof UpdateProductRequest>;
