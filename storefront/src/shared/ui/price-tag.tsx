import { cva, type VariantProps } from 'class-variance-authority';

import { cn } from './cn';
import { formatMoney, type Money } from './money';

/** The one loud thing on a page. Digits of equal width, so prices in a list line up. */
const tag = cva(
  'inline-flex items-center bg-tag font-semibold text-on-tag tabular-nums [clip-path:polygon(0_0,calc(100%-0.6em)_0,100%_0.6em,100%_100%,0_100%)]',
  {
    variants: {
      size: { small: 'px-2 py-0.5 text-sm', large: 'px-3 py-1 text-2xl' },
    },
    defaultVariants: { size: 'small' },
  },
);

export function PriceTag({
  price,
  size,
  className,
}: { price: Money; className?: string } & VariantProps<typeof tag>) {
  return <span className={cn(tag({ size }), className)}>{formatMoney(price)}</span>;
}
