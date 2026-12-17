/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const orderResponseDeliveryAddressOneCityMin = 0;
export const orderResponseDeliveryAddressOneCityMax = 100;

export const orderResponseDeliveryAddressOneCountryRegExp = new RegExp('^[A-Z]{2}$');
export const orderResponseDeliveryAddressOneLine1Min = 0;
export const orderResponseDeliveryAddressOneLine1Max = 200;

export const orderResponseDeliveryAddressOneLine2Min = 0;
export const orderResponseDeliveryAddressOneLine2Max = 200;

export const orderResponseDeliveryAddressOnePostalCodeMin = 0;
export const orderResponseDeliveryAddressOnePostalCodeMax = 20;

export const orderResponseDeliveryAddressOneRecipientMin = 0;
export const orderResponseDeliveryAddressOneRecipientMax = 100;

export const orderResponseDeliveryAddressOneRegionMin = 0;
export const orderResponseDeliveryAddressOneRegionMax = 100;

export const orderResponseItemsItemPriceAmountExclusiveMin = 0;

export const orderResponseItemsItemPriceCurrencyRegExp = new RegExp('^[A-Z]{3}$');
export const orderResponseItemsItemTotalAmountExclusiveMin = 0;

export const orderResponseItemsItemTotalCurrencyRegExp = new RegExp('^[A-Z]{3}$');
export const orderResponseTotalAmountExclusiveMin = 0;

export const orderResponseTotalCurrencyRegExp = new RegExp('^[A-Z]{3}$');

export const OrderResponse = zod.object({
  "cancelReason": zod.union([zod.literal('OUT_OF_STOCK'),zod.literal('PAYMENT_REFUSED'),zod.literal(null)]).nullish(),
  "createdAt": zod.iso.datetime({"offset":true}),
  "deliveryAddress": zod.union([zod.object({
  "city": zod.string().min(orderResponseDeliveryAddressOneCityMin).max(orderResponseDeliveryAddressOneCityMax),
  "country": zod.string().regex(orderResponseDeliveryAddressOneCountryRegExp),
  "line1": zod.string().min(orderResponseDeliveryAddressOneLine1Min).max(orderResponseDeliveryAddressOneLine1Max),
  "line2": zod.string().min(orderResponseDeliveryAddressOneLine2Min).max(orderResponseDeliveryAddressOneLine2Max).nullish(),
  "postalCode": zod.string().min(orderResponseDeliveryAddressOnePostalCodeMin).max(orderResponseDeliveryAddressOnePostalCodeMax).nullish(),
  "recipient": zod.string().min(orderResponseDeliveryAddressOneRecipientMin).max(orderResponseDeliveryAddressOneRecipientMax),
  "region": zod.string().min(orderResponseDeliveryAddressOneRegionMin).max(orderResponseDeliveryAddressOneRegionMax).nullish()
}),zod.null()]).optional(),
  "id": zod.uuid(),
  "items": zod.array(zod.object({
  "name": zod.string(),
  "price": zod.object({
  "amount": zod.number().gt(orderResponseItemsItemPriceAmountExclusiveMin),
  "currency": zod.string().regex(orderResponseItemsItemPriceCurrencyRegExp)
}),
  "productId": zod.uuid(),
  "quantity": zod.int(),
  "total": zod.object({
  "amount": zod.number().gt(orderResponseItemsItemTotalAmountExclusiveMin),
  "currency": zod.string().regex(orderResponseItemsItemTotalCurrencyRegExp)
})
})),
  "status": zod.enum(['PENDING', 'STOCK_RESERVED', 'CONFIRMED', 'CANCELLING', 'CANCELLED']),
  "total": zod.object({
  "amount": zod.number().gt(orderResponseTotalAmountExclusiveMin),
  "currency": zod.string().regex(orderResponseTotalCurrencyRegExp)
})
})

export type OrderResponse = zod.input<typeof OrderResponse>;
export type OrderResponseOutput = zod.output<typeof OrderResponse>;
