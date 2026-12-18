import Link from 'next/link';

import type { ProductResponse } from '@/shared/api/generated/catalog';
import { PriceTag } from '@/shared/ui/price-tag';

import { productAddress } from './addresses';
import { Photo } from './photo';

type Product = Pick<ProductResponse, 'id' | 'name' | 'price' | 'category'>;

/** The whole card can be clicked, but a screen reader hears only the name as the link. */
/** The heading level follows the page, so screen reader users can jump through the outline. */
export function ProductCard({ product, level }: { product: Product; level: 2 | 3 }) {
  const Heading = level === 2 ? 'h2' : 'h3';
  return (
    <article className="group relative flex flex-col gap-2">
      <Photo
        category={product.category.slug}
        className="transition-transform duration-(--duration-small) group-hover:scale-[1.02] motion-reduce:group-hover:scale-100"
      />
      <Heading className="line-clamp-2 font-sans text-base font-medium break-words">
        <Link
          href={productAddress(product.id)}
          className="after:absolute after:inset-0 after:rounded-md hover:underline"
        >
          {product.name}
        </Link>
      </Heading>
      <PriceTag price={product.price} className="self-start" />
    </article>
  );
}
