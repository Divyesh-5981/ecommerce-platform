import { expect, test } from 'vitest';
import { render } from 'vitest-browser-react';

import { Placeholder } from './placeholder';

test('the drawing for a product without a photo has the shape of a photo', async () => {
  const screen = await render(
    <div className="w-40">
      <Placeholder category="books" />
    </div>,
  );

  const frame = screen.container.querySelector('div > div')?.getBoundingClientRect();
  expect(frame?.width).toBe(160);
  expect(frame?.height).toBe(200);
});
