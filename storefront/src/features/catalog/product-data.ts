import type { ProductResponse } from '@/shared/api/generated/catalog';

import type { Stock } from './stock-line';

const SCHEMA_STOCK: Record<Stock, string> = {
  IN_STOCK: 'https://schema.org/InStock',
  LOW: 'https://schema.org/LimitedAvailability',
  OUT: 'https://schema.org/OutOfStock',
};

interface Facts {
  product: ProductResponse;
  stock: Stock | undefined;
  /** Absolute addresses: search engines read them without our page around them. */
  images: readonly string[];
  url: string;
}

/**
 * schema.org data for Google's merchant listings: name, image and an offer with price and currency
 * are required. We have no brand, ratings or shipping rules, so we say nothing about them.
 */
export function productData({ product, stock, images, url }: Facts) {
  return {
    '@context': 'https://schema.org',
    '@type': 'Product',
    name: product.name,
    description: product.description,
    sku: product.sku,
    category: product.category.name,
    image: images,
    offers: {
      '@type': 'Offer',
      url,
      price: product.price.amount,
      priceCurrency: product.price.currency,
      itemCondition: 'https://schema.org/NewCondition',
      ...(stock && { availability: SCHEMA_STOCK[stock] }),
    },
  };
}

/** JSON inside a script tag ends at the first "</script>", even inside a string. "<" is written as \u003c. */
export function asScriptText(data: unknown): string {
  return JSON.stringify(data).replaceAll('<', String.raw`\u003c`);
}
