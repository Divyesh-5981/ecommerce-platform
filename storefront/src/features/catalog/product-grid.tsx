import type { ProductResponse } from '@/shared/api/generated/catalog';

import { ProductCard } from './product-card';

/** A phone shows two cards before the first scroll. Loading their photos early helps LCP. */
const CARDS_ON_FIRST_SCREEN = 2;

export function ProductGrid({
  products,
  level,
  onFirstScreen = false,
}: {
  products: readonly ProductResponse[];
  level: 2 | 3;
  /** True when the grid starts near the top of the page. */
  onFirstScreen?: boolean;
}) {
  return (
    <ul className="grid grid-cols-2 gap-x-4 gap-y-8 sm:grid-cols-3 lg:grid-cols-4">
      {products.map((product, index) => (
        <li key={product.id}>
          <ProductCard
            product={product}
            level={level}
            preload={onFirstScreen && index < CARDS_ON_FIRST_SCREEN}
          />
        </li>
      ))}
    </ul>
  );
}
