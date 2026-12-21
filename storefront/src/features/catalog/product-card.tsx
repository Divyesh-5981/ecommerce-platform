import Link from 'next/link';
import { ViewTransition } from 'react';

import type { ProductResponse } from '@/shared/api/generated/catalog';
import { PriceTag } from '@/shared/ui/price-tag';

import { productAddress } from './addresses';
import { Photo, photoTransitionName } from './photo';

type Product = Pick<ProductResponse, 'id' | 'sku' | 'name' | 'price' | 'category'>;

/** Two, three or four columns, as in ProductGrid. */
const CARD_SIZES = '(min-width: 1024px) 25vw, (min-width: 640px) 33vw, 50vw';

/**
 * The whole card can be clicked, but a screen reader hears only the name as the link. The heading
 * level follows the page, so screen reader users can jump through the outline.
 */
export function ProductCard({
  product,
  level,
  preload = false,
}: {
  product: Product;
  level: 2 | 3;
  /** For the first cards, which are on screen at once. */
  preload?: boolean;
}) {
  const Heading = level === 2 ? 'h2' : 'h3';
  return (
    <article className="group relative flex flex-col gap-2">
      {/* The same name on the product page: the browser grows this photo into the large one. */}
      <ViewTransition name={photoTransitionName(product.id)}>
        <Photo
          product={product}
          alt=""
          sizes={CARD_SIZES}
          importance={preload ? 'first' : 'normal'}
          className="transition-transform duration-(--duration-small) group-hover:scale-[1.02] motion-reduce:group-hover:scale-100"
        />
      </ViewTransition>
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
