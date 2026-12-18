import { expect, test } from 'vitest';

import { categoryAddress, productAddress } from './addresses';

test('a value cannot leave its part of the address', () => {
  expect(productAddress('a/../b?c')).toBe('/products/a%2F..%2Fb%3Fc');
  expect(categoryAddress('books')).toBe('/c/books');
});
