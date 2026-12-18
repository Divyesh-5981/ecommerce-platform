import { expect, test } from 'vitest';

import { formatMoney } from './money';

test.each([
  [{ amount: 19.9, currency: 'USD' }, '$19.90'],
  [{ amount: 1111.11, currency: 'USD' }, '$1,111.11'],
  [{ amount: 4800, currency: 'JPY' }, '¥4,800'],
  [{ amount: 12.345, currency: 'KWD' }, 'KWD\u00a012.345'],
  [{ amount: 24, currency: 'EUR' }, '€24.00'],
])('writes %o as %s', (money, text) => {
  expect(formatMoney(money)).toBe(text);
});
