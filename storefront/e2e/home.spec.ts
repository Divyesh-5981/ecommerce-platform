import { expect, test } from './test';

test('the home page opens and is accessible', async ({ page, expectAccessible }) => {
  await page.goto('/');

  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Oddment');
  await expectAccessible();
});

test('the browser tab has an icon', async ({ page, request }) => {
  await page.goto('/');

  const address = await page.locator('link[rel="icon"]').getAttribute('href');

  expect((await request.get(address ?? '/no-icon')).ok()).toBe(true);
});
