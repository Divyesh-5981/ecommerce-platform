/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const postProductsBodyCategoryMin = 1;

export const postProductsBodyDescriptionMin = 0;
export const postProductsBodyDescriptionMax = 5000;


export const postProductsBodyDescriptionRegExp = new RegExp('^[^\\x00]*$');
export const postProductsBodyNameMin = 0;
export const postProductsBodyNameMax = 200;


export const postProductsBodyNameRegExp = new RegExp('^[^\\x00]*$');
export const postProductsBodyPriceAmountExclusiveMin = 0;

export const postProductsBodyPriceCurrencyRegExp = new RegExp('^[A-Z]{3}$');
export const postProductsBodySkuRegExp = new RegExp('^[A-Z0-9-]{3,40}$');

export const PostProductsBody = zod.object({
  "category": zod.string().min(postProductsBodyCategoryMin),
  "description": zod.string().min(postProductsBodyDescriptionMin).max(postProductsBodyDescriptionMax).regex(postProductsBodyDescriptionRegExp),
  "name": zod.string().min(postProductsBodyNameMin).max(postProductsBodyNameMax).regex(postProductsBodyNameRegExp),
  "price": zod.object({
  "amount": zod.number().gt(postProductsBodyPriceAmountExclusiveMin),
  "currency": zod.string().regex(postProductsBodyPriceCurrencyRegExp)
}),
  "sku": zod.string().regex(postProductsBodySkuRegExp)
})

export type PostProductsBody = zod.input<typeof PostProductsBody>;
export type PostProductsBodyOutput = zod.output<typeof PostProductsBody>;
