import { expect, test } from 'vitest';
import { render } from 'vitest-browser-react';

import { StockLine } from './stock-line';

test.each([
  ['IN_STOCK', 'In stock'],
  ['LOW', 'Only a few left'],
  ['OUT', 'Sold out'],
  [undefined, 'The stock cannot be checked right now.'],
] as const)('says %s in words, not only with color', async (stock, words) => {
  const screen = await render(<StockLine stock={stock} />);

  await expect.element(screen.getByText(words)).toBeVisible();
});
