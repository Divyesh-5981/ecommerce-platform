import Link from 'next/link';

import type { ProductResponse } from '@/shared/api/generated/catalog';
import { PriceTag } from '@/shared/ui/price-tag';

import { categoryAddress } from './addresses';
import { Gallery } from './gallery';
import { photoOf } from './photos';
import { asScriptText, productData } from './product-data';
import { type Stock, StockLine } from './stock-line';

interface Props {
  product: ProductResponse;
  stock: Stock | undefined;
  /** This page's own address, for search engines. */
  url: string;
}

/** Milestone 8 adds "Add to cart". */
export function ProductDetails({ product, stock, url }: Props) {
  const photo = photoOf(product.sku, 'main');
  const data = productData({
    product,
    stock,
    images: photo === undefined ? [] : [new URL(`${photo}-960.webp`, url).href],
    url,
  });

  return (
    <main className="mx-auto grid max-w-5xl gap-8 px-4 py-8 sm:px-8 md:grid-cols-2">
      <Gallery product={product} />
      <div className="flex flex-col items-start gap-4">
        <Link href={categoryAddress(product.category.slug)} className="text-action hover:underline">
          {product.category.name}
        </Link>
        <h1 className="text-3xl font-bold break-words">{product.name}</h1>
        <PriceTag price={product.price} size="large" />
        <StockLine stock={stock} />
        <p className="max-w-prose">{product.description}</p>
      </div>
      {/* Data, not code: the browser never runs it, so the security policy does not apply. */}
      <script
        type="application/ld+json"
        // oxlint-disable-next-line react/no-danger -- JSON text, made safe by asScriptText
        dangerouslySetInnerHTML={{ __html: asScriptText(data) }}
      />
    </main>
  );
}
