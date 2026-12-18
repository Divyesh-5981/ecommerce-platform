import type { ProductResponse } from '@/shared/api/generated/catalog';

import { ProductCard } from './product-card';

export function ProductGrid({
  products,
  level,
}: {
  products: readonly ProductResponse[];
  level: 2 | 3;
}) {
  return (
    <ul className="grid grid-cols-2 gap-x-4 gap-y-8 sm:grid-cols-3 lg:grid-cols-4">
      {products.map((product) => (
        <li key={product.id}>
          <ProductCard product={product} level={level} />
        </li>
      ))}
    </ul>
  );
}
