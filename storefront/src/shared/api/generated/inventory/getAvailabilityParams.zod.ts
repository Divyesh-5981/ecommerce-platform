/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const getAvailabilityParamsIdsMin = 1;
export const getAvailabilityParamsIdsMax = 50;


export const GetAvailabilityParams = zod.object({
  "ids": zod.array(zod.uuid()).min(getAvailabilityParamsIdsMin).max(getAvailabilityParamsIdsMax)
})

export type GetAvailabilityParams = zod.input<typeof GetAvailabilityParams>;
export type GetAvailabilityParamsOutput = zod.output<typeof GetAvailabilityParams>;
