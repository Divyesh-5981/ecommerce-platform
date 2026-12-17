/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const PriceResponse = zod.object({
  "amount": zod.number(),
  "currency": zod.string()
})

export type PriceResponse = zod.input<typeof PriceResponse>;
export type PriceResponseOutput = zod.output<typeof PriceResponse>;
