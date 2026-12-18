import Link from 'next/link';

import type { ProductResponse } from '@/shared/api/generated/catalog';
import { PriceTag } from '@/shared/ui/price-tag';

import { categoryAddress } from './addresses';
import { Photo } from './photo';

/** A first version. Milestone 6 adds the gallery, availability and the cart. */
export function ProductDetails({ product }: { product: ProductResponse }) {
  return (
    <main className="mx-auto grid max-w-5xl gap-8 px-4 py-8 sm:px-8 md:grid-cols-2">
      <Photo category={product.category.slug} />
      <div className="flex flex-col items-start gap-4">
        <Link href={categoryAddress(product.category.slug)} className="text-action hover:underline">
          {product.category.name}
        </Link>
        <h1 className="text-3xl font-bold break-words">{product.name}</h1>
        <PriceTag price={product.price} size="large" />
        <p className="max-w-prose">{product.description}</p>
      </div>
    </main>
  );
}
