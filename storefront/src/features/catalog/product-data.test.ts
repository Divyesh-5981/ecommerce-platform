import { describe, expect, it } from 'vitest';

import type { ProductResponse } from '@/shared/api/generated/catalog';

import { asScriptText, productData } from './product-data';

const exampleProduct: ProductResponse = {
  id: '01a28415-e877-755e-bcc0-44eb95a16234',
  sku: 'HOME-001',
  name: 'Stoneware Mug',
  description: 'Holds a big coffee.',
  price: { amount: 18.5, currency: 'USD' },
  category: { name: 'Home', slug: 'home' },
  updatedAt: '2026-12-01T10:00:00Z',
  version: 1,
};

const facts = {
  product: exampleProduct,
  images: ['https://shop.example/photos/a-960.webp'],
  url: 'https://shop.example/products/1',
};

describe('productData', () => {
  it('has everything that Google requires for a merchant listing', () => {
    const data = productData({ ...facts, stock: 'IN_STOCK' });

    expect(data).toMatchObject({
      '@type': 'Product',
      name: exampleProduct.name,
      image: facts.images,
      offers: {
        price: exampleProduct.price.amount,
        priceCurrency: exampleProduct.price.currency,
        availability: 'https://schema.org/InStock',
      },
    });
  });

  it.each([
    ['LOW', 'https://schema.org/LimitedAvailability'],
    ['OUT', 'https://schema.org/OutOfStock'],
  ] as const)('writes %s as %s', (stock, expected) => {
    expect(productData({ ...facts, stock }).offers.availability).toBe(expected);
  });

  it('leaves out the stock when Inventory did not answer', () => {
    expect(productData({ ...facts, stock: undefined }).offers).not.toHaveProperty('availability');
  });
});

describe('asScriptText', () => {
  it('cannot end the script tag early', () => {
    const text = asScriptText({ name: '</script><script>alert(1)</script>' });

    expect(text).not.toContain('<');
    expect(JSON.parse(text)).toEqual({ name: '</script><script>alert(1)</script>' });
  });
});
