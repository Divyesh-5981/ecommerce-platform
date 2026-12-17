import { z } from 'zod';

import type { ProductResponse } from '@/shared/api/generated/catalog';

import exampleProducts from '../../../example-data/products.json';

export interface PretendProduct extends ProductResponse {
  readonly stock: number;
}

const CATEGORY_NAMES = { books: 'Books', electronics: 'Electronics', home: 'Home', toys: 'Toys' };
const slugs = z.enum(['books', 'electronics', 'home', 'toys']);

/** Like in Java, the ids grow with time. So the last product of the file is the newest. */
export const products: readonly PretendProduct[] = exampleProducts.map((product, index) => {
  const slug = slugs.parse(product.category);
  return {
    ...product,
    id: `0190a000-0000-7000-8000-${String(index + 1).padStart(12, '0')}`,
    category: { slug, name: CATEGORY_NAMES[slug] },
    version: 0,
    updatedAt: '2026-12-17T12:00:00Z',
  };
});

export const categories = slugs.options.map((slug) => ({ slug, name: CATEGORY_NAMES[slug] }));

const byId = new Map(products.map((product) => [product.id, product]));

export function findProduct(id: string): PretendProduct | undefined {
  return byId.get(id);
}

/** Leaves out the stock, because Catalog does not know it. */
export function asAnswer({ stock: _, ...product }: PretendProduct): ProductResponse {
  return product;
}
