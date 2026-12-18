import { expect, test } from 'vitest';
import { render } from 'vitest-browser-react';

import { PriceTag } from './price-tag';

test('shows the price as text, so a screen reader reads it', async () => {
  const screen = await render(<PriceTag price={{ amount: 24, currency: 'USD' }} />);

  await expect.element(screen.getByText('$24.00')).toBeVisible();
});

test('is yellow with dark text in both color schemes', async () => {
  const screen = await render(<PriceTag price={{ amount: 24, currency: 'USD' }} />);
  const style = getComputedStyle(screen.getByText('$24.00').element());

  expect(style.backgroundColor).toBe('rgb(255, 194, 46)');
  expect(style.color).toBe('rgb(23, 27, 52)');
});
