import { PriceTag } from '@/shared/ui/price-tag';

import { Section } from './section';

const PRICES = [
  { amount: 24, currency: 'USD' },
  { amount: 1111.11, currency: 'USD' },
  { amount: 4800, currency: 'JPY' },
  { amount: 12.345, currency: 'KWD' },
];

export function Type() {
  return (
    <Section title="Type">
      <div className="bg-surface flex flex-col gap-3 rounded-md p-5">
        <p className="font-heading text-4xl font-bold">Well-made odds and ends</p>
        <p className="font-heading text-2xl font-semibold">Bricolage Grotesque for headings</p>
        <p className="max-w-prose">
          Hanken Grotesk for text. It stays easy to read in long descriptions, and its digits all
          have the same width, so prices in a list line up.
        </p>
        <p className="text-muted text-sm">Second text, such as a hint under a field.</p>
      </div>
      <h3 className="text-lg font-semibold">Price tags</h3>
      <ul className="flex flex-col items-start gap-2" aria-label="Price tags">
        {PRICES.map((price) => (
          <li key={`${price.amount}${price.currency}`}>
            <PriceTag price={price} />
          </li>
        ))}
        <li>
          <PriceTag price={{ amount: 149, currency: 'USD' }} size="large" />
        </li>
      </ul>
    </Section>
  );
}
