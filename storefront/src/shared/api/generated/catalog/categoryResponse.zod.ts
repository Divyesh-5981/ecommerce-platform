/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const CategoryResponse = zod.object({
  "name": zod.string(),
  "slug": zod.string()
})

export type CategoryResponse = zod.input<typeof CategoryResponse>;
export type CategoryResponseOutput = zod.output<typeof CategoryResponse>;
