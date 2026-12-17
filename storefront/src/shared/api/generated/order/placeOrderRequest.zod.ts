/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const placeOrderRequestDeliveryAddressOneCityMin = 0;
export const placeOrderRequestDeliveryAddressOneCityMax = 100;

export const placeOrderRequestDeliveryAddressOneCountryRegExp = new RegExp('^[A-Z]{2}$');
export const placeOrderRequestDeliveryAddressOneLine1Min = 0;
export const placeOrderRequestDeliveryAddressOneLine1Max = 200;

export const placeOrderRequestDeliveryAddressOneLine2Min = 0;
export const placeOrderRequestDeliveryAddressOneLine2Max = 200;

export const placeOrderRequestDeliveryAddressOnePostalCodeMin = 0;
export const placeOrderRequestDeliveryAddressOnePostalCodeMax = 20;

export const placeOrderRequestDeliveryAddressOneRecipientMin = 0;
export const placeOrderRequestDeliveryAddressOneRecipientMax = 100;

export const placeOrderRequestDeliveryAddressOneRegionMin = 0;
export const placeOrderRequestDeliveryAddressOneRegionMax = 100;

export const placeOrderRequestExpectedTotalAmountExclusiveMin = 0;

export const placeOrderRequestExpectedTotalCurrencyRegExp = new RegExp('^[A-Z]{3}$');
export const placeOrderRequestPaymentMethodRegExp = new RegExp('^pm_[A-Za-z0-9_]{1,97}$');

export const PlaceOrderRequest = zod.object({
  "deliveryAddress": zod.union([zod.object({
  "city": zod.string().min(placeOrderRequestDeliveryAddressOneCityMin).max(placeOrderRequestDeliveryAddressOneCityMax),
  "country": zod.string().regex(placeOrderRequestDeliveryAddressOneCountryRegExp),
  "line1": zod.string().min(placeOrderRequestDeliveryAddressOneLine1Min).max(placeOrderRequestDeliveryAddressOneLine1Max),
  "line2": zod.string().min(placeOrderRequestDeliveryAddressOneLine2Min).max(placeOrderRequestDeliveryAddressOneLine2Max).nullish(),
  "postalCode": zod.string().min(placeOrderRequestDeliveryAddressOnePostalCodeMin).max(placeOrderRequestDeliveryAddressOnePostalCodeMax).nullish(),
  "recipient": zod.string().min(placeOrderRequestDeliveryAddressOneRecipientMin).max(placeOrderRequestDeliveryAddressOneRecipientMax),
  "region": zod.string().min(placeOrderRequestDeliveryAddressOneRegionMin).max(placeOrderRequestDeliveryAddressOneRegionMax).nullish()
}),zod.null()]).optional(),
  "expectedTotal": zod.object({
  "amount": zod.number().gt(placeOrderRequestExpectedTotalAmountExclusiveMin),
  "currency": zod.string().regex(placeOrderRequestExpectedTotalCurrencyRegExp)
}),
  "paymentMethod": zod.string().regex(placeOrderRequestPaymentMethodRegExp)
})

export type PlaceOrderRequest = zod.input<typeof PlaceOrderRequest>;
export type PlaceOrderRequestOutput = zod.output<typeof PlaceOrderRequest>;
