import { expect, test } from 'vitest';

import { addressFrom } from './guest';

test('takes the address that Vercel wrote', () => {
  expect(addressFrom(new Headers({ 'x-vercel-forwarded-for': '203.0.113.7' }))).toBe('203.0.113.7');
});

test('ignores the header that anybody can send', () => {
  expect(addressFrom(new Headers({ 'x-forwarded-for': '203.0.113.7' }))).toBeUndefined();
});

test('takes the first of a list, without spaces', () => {
  expect(addressFrom(new Headers({ 'x-vercel-forwarded-for': ' 203.0.113.7 , 10.0.0.1' }))).toBe(
    '203.0.113.7',
  );
});
