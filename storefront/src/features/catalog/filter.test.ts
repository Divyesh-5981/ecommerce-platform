import { describe, expect, test } from 'vitest';

import { addressOf, PAGE_SIZE, questionFor, readFilter } from './filter';

describe('reading the address', () => {
  test('takes what fits', () => {
    expect(
      readFilter({ q: ' lamp ', sort: 'price-low', min: '10', max: '50.5', page: '3' }),
    ).toEqual({ q: 'lamp', sort: 'price-low', min: 10, max: 50.5, page: 3 });
  });

  test('with nothing, it is the first page of everything', () => {
    expect(readFilter({})).toEqual({ page: 1 });
  });

  test.each([
    ['an unknown sort', { sort: 'cheapest' }],
    ['a negative price', { min: '-5' }],
    ['a word as price', { max: 'lots' }],
    ['an empty price', { min: '' }],
    ['page zero', { page: '0' }],
    ['a page with a comma', { page: '2.5' }],
    ['a page too far', { page: '1001' }],
    ['only spaces', { q: '   ' }],
    ['a search that is too long', { q: 'a'.repeat(101) }],
  ])('leaves out %s', (_, address) => {
    expect(readFilter(address)).toEqual({ page: 1 });
  });

  test('takes the first value if one appears twice', () => {
    expect(readFilter({ q: ['mug', 'lamp'] }).q).toBe('mug');
  });

  test('turns a range around if it was typed the wrong way', () => {
    expect(readFilter({ min: '80', max: '20' })).toMatchObject({ min: 20, max: 80 });
  });
});

describe('writing the address', () => {
  test('leaves out the first page and empty values', () => {
    expect(addressOf('/search', { q: 'lamp', page: 1 })).toBe('/search?q=lamp');
    expect(addressOf('/c/books', {})).toBe('/c/books');
  });

  test('can be read back to the same filter', () => {
    const filter = { q: 'tea & cake', sort: 'newest', min: 0, max: 12.5, page: 2 } as const;
    const address = new URL(addressOf('/search', filter), 'http://shop.test');

    expect(readFilter(Object.fromEntries(address.searchParams))).toEqual(filter);
  });
});

describe('the question for the backend', () => {
  test('counts pages from 0, as Java does', () => {
    expect(questionFor({ page: 3 })).toMatchObject({ page: 2, size: PAGE_SIZE });
  });

  test('sorts by name, unless somebody searches', () => {
    expect(questionFor({ page: 1 }).sort).toBe('NAME');
    expect(questionFor({ q: 'lamp', page: 1 }).sort).toBeUndefined();
    expect(questionFor({ q: 'lamp', sort: 'price-high', page: 1 }).sort).toBe('PRICE_HIGH_FIRST');
  });
});
