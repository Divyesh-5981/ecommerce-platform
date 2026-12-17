/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const Amount = zod.object({
  "amount": zod.number(),
  "currency": zod.string()
})

export type Amount = zod.input<typeof Amount>;
export type AmountOutput = zod.output<typeof Amount>;
