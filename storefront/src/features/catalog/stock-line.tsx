import { Check, CircleSlash, Hourglass } from 'lucide-react';

import type { AvailabilityResponse } from '@/shared/api/generated/inventory';

export type Stock = AvailabilityResponse['availability'];

const LINES = {
  IN_STOCK: { text: 'In stock', Icon: Check, tone: 'text-good' },
  LOW: { text: 'Only a few left', Icon: Hourglass, tone: 'text-ink' },
  OUT: { text: 'Sold out', Icon: CircleSlash, tone: 'text-muted' },
} as const;

/** Without an answer from Inventory the page says so, instead of guessing. */
export function StockLine({ stock }: { stock: Stock | undefined }) {
  if (stock === undefined) {
    return <p className="text-muted">The stock cannot be checked right now.</p>;
  }
  const { text, Icon, tone } = LINES[stock];
  return (
    <p className={`flex items-center gap-2 font-medium ${tone}`}>
      <Icon aria-hidden className="size-5" />
      {text}
    </p>
  );
}
