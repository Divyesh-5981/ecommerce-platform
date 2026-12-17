/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const putProductsByIdBodyCategoryMin = 1;

export const putProductsByIdBodyDescriptionMin = 0;
export const putProductsByIdBodyDescriptionMax = 5000;


export const putProductsByIdBodyDescriptionRegExp = new RegExp('^[^\\x00]*$');
export const putProductsByIdBodyNameMin = 0;
export const putProductsByIdBodyNameMax = 200;


export const putProductsByIdBodyNameRegExp = new RegExp('^[^\\x00]*$');
export const putProductsByIdBodyPriceAmountExclusiveMin = 0;

export const putProductsByIdBodyPriceCurrencyRegExp = new RegExp('^[A-Z]{3}$');

export const PutProductsByIdBody = zod.object({
  "category": zod.string().min(putProductsByIdBodyCategoryMin),
  "description": zod.string().min(putProductsByIdBodyDescriptionMin).max(putProductsByIdBodyDescriptionMax).regex(putProductsByIdBodyDescriptionRegExp),
  "name": zod.string().min(putProductsByIdBodyNameMin).max(putProductsByIdBodyNameMax).regex(putProductsByIdBodyNameRegExp),
  "price": zod.object({
  "amount": zod.number().gt(putProductsByIdBodyPriceAmountExclusiveMin),
  "currency": zod.string().regex(putProductsByIdBodyPriceCurrencyRegExp)
}),
  "version": zod.int()
})

export type PutProductsByIdBody = zod.input<typeof PutProductsByIdBody>;
export type PutProductsByIdBodyOutput = zod.output<typeof PutProductsByIdBody>;
