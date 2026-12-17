/**
 * Made by "pnpm api:update". Do not edit.
 */
import * as zod from 'zod';

export const StockResponse = zod.object({
  "free": zod.int(),
  "onHand": zod.int(),
  "productId": zod.uuid(),
  "reserved": zod.int()
})

export type StockResponse = zod.input<typeof StockResponse>;
export type StockResponseOutput = zod.output<typeof StockResponse>;
