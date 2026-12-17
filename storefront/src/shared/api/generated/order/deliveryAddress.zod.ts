/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const deliveryAddressCityMin = 0;
export const deliveryAddressCityMax = 100;

export const deliveryAddressCountryRegExp = new RegExp('^[A-Z]{2}$');
export const deliveryAddressLine1Min = 0;
export const deliveryAddressLine1Max = 200;

export const deliveryAddressLine2Min = 0;
export const deliveryAddressLine2Max = 200;

export const deliveryAddressPostalCodeMin = 0;
export const deliveryAddressPostalCodeMax = 20;

export const deliveryAddressRecipientMin = 0;
export const deliveryAddressRecipientMax = 100;

export const deliveryAddressRegionMin = 0;
export const deliveryAddressRegionMax = 100;


export const DeliveryAddress = zod.object({
  "city": zod.string().min(deliveryAddressCityMin).max(deliveryAddressCityMax),
  "country": zod.string().regex(deliveryAddressCountryRegExp),
  "line1": zod.string().min(deliveryAddressLine1Min).max(deliveryAddressLine1Max),
  "line2": zod.string().min(deliveryAddressLine2Min).max(deliveryAddressLine2Max).nullish(),
  "postalCode": zod.string().min(deliveryAddressPostalCodeMin).max(deliveryAddressPostalCodeMax).nullish(),
  "recipient": zod.string().min(deliveryAddressRecipientMin).max(deliveryAddressRecipientMax),
  "region": zod.string().min(deliveryAddressRegionMin).max(deliveryAddressRegionMax).nullish()
})

export type DeliveryAddress = zod.input<typeof DeliveryAddress>;
export type DeliveryAddressOutput = zod.output<typeof DeliveryAddress>;
