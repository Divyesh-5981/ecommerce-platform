/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const AvailabilityResponse = zod.object({
  "availability": zod.enum(['IN_STOCK', 'LOW', 'OUT']),
  "productId": zod.uuid()
})

export type AvailabilityResponse = zod.input<typeof AvailabilityResponse>;
export type AvailabilityResponseOutput = zod.output<typeof AvailabilityResponse>;
