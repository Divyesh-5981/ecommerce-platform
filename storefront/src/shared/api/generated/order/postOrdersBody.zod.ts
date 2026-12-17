/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const postOrdersBodyDeliveryAddressOneCityMin = 0;
export const postOrdersBodyDeliveryAddressOneCityMax = 100;

export const postOrdersBodyDeliveryAddressOneCountryRegExp = new RegExp('^[A-Z]{2}$');
export const postOrdersBodyDeliveryAddressOneLine1Min = 0;
export const postOrdersBodyDeliveryAddressOneLine1Max = 200;

export const postOrdersBodyDeliveryAddressOneLine2Min = 0;
export const postOrdersBodyDeliveryAddressOneLine2Max = 200;

export const postOrdersBodyDeliveryAddressOnePostalCodeMin = 0;
export const postOrdersBodyDeliveryAddressOnePostalCodeMax = 20;

export const postOrdersBodyDeliveryAddressOneRecipientMin = 0;
export const postOrdersBodyDeliveryAddressOneRecipientMax = 100;

export const postOrdersBodyDeliveryAddressOneRegionMin = 0;
export const postOrdersBodyDeliveryAddressOneRegionMax = 100;

export const postOrdersBodyExpectedTotalAmountExclusiveMin = 0;

export const postOrdersBodyExpectedTotalCurrencyRegExp = new RegExp('^[A-Z]{3}$');
export const postOrdersBodyPaymentMethodRegExp = new RegExp('^pm_[A-Za-z0-9_]{1,97}$');

export const PostOrdersBody = zod.object({
  "deliveryAddress": zod.union([zod.object({
  "city": zod.string().min(postOrdersBodyDeliveryAddressOneCityMin).max(postOrdersBodyDeliveryAddressOneCityMax),
  "country": zod.string().regex(postOrdersBodyDeliveryAddressOneCountryRegExp),
  "line1": zod.string().min(postOrdersBodyDeliveryAddressOneLine1Min).max(postOrdersBodyDeliveryAddressOneLine1Max),
  "line2": zod.string().min(postOrdersBodyDeliveryAddressOneLine2Min).max(postOrdersBodyDeliveryAddressOneLine2Max).nullish(),
  "postalCode": zod.string().min(postOrdersBodyDeliveryAddressOnePostalCodeMin).max(postOrdersBodyDeliveryAddressOnePostalCodeMax).nullish(),
  "recipient": zod.string().min(postOrdersBodyDeliveryAddressOneRecipientMin).max(postOrdersBodyDeliveryAddressOneRecipientMax),
  "region": zod.string().min(postOrdersBodyDeliveryAddressOneRegionMin).max(postOrdersBodyDeliveryAddressOneRegionMax).nullish()
}),zod.null()]).optional(),
  "expectedTotal": zod.object({
  "amount": zod.number().gt(postOrdersBodyExpectedTotalAmountExclusiveMin),
  "currency": zod.string().regex(postOrdersBodyExpectedTotalCurrencyRegExp)
}),
  "paymentMethod": zod.string().regex(postOrdersBodyPaymentMethodRegExp)
})

export type PostOrdersBody = zod.input<typeof PostOrdersBody>;
export type PostOrdersBodyOutput = zod.output<typeof PostOrdersBody>;
