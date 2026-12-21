import type { Page } from '@playwright/test';
import { z } from 'zod';

import { expect, test } from './test';

/** The plan's budget for the largest photo: section 8. */
const LARGEST_PHOTO_BYTES = 120 * 1024;

async function openProduct(page: Page, name: string) {
  await page.goto(`/search?q=${encodeURIComponent(name)}`);
  await page.getByRole('link', { name, exact: true }).click();
  await expect(page.getByRole('heading', { level: 1 })).toHaveText(name);
}

/** The fields Google's merchant listing requires, and the stock. */
const ProductData = z.object({
  name: z.string(),
  image: z.array(z.url()),
  offers: z.object({
    price: z.number().positive(),
    priceCurrency: z.string().regex(/^[A-Z]{3}$/),
    availability: z.string().startsWith('https://schema.org/').optional(),
  }),
});

async function productData(page: Page) {
  const text = await page.locator('script[type="application/ld+json"]').textContent();
  return ProductData.parse(JSON.parse(text ?? 'null'));
}

test('a product shows its photos, price, stock and data for search engines', async ({
  page,
  request,
  expectAccessible,
}) => {
  await openProduct(page, 'Knots You Will Use');

  const photo = page.getByRole('img', { name: 'Knots You Will Use', exact: true });
  await expect(photo).toBeVisible();
  expect(await photo.evaluate((image: HTMLImageElement) => image.naturalWidth)).toBeGreaterThan(0);
  await expect(page.getByText(/^(In stock|Only a few left|Sold out)$/)).toBeVisible();

  const data = await productData(page);
  expect(data.name).toBe('Knots You Will Use');
  expect(data.offers.availability).toBeDefined();
  // The address uses SITE_URL. The test server runs elsewhere, so we ask it for the same path.
  expect((await request.get(new URL(data.image[0] ?? '').pathname)).ok()).toBe(true);

  await expectAccessible();
});

test.describe('without JavaScript', () => {
  test.use({ javaScriptEnabled: false });

  test('the small photo leads to the close-up', async ({ page }) => {
    await openProduct(page, 'Knots You Will Use');

    await page.getByRole('link', { name: 'Show the close-up photo' }).click();

    await expect(page).toHaveURL(/#photo-detail$/);
    await expect(page.getByRole('img', { name: 'Knots You Will Use, close-up' })).toBeInViewport();
  });
});

test('when Inventory is down, the page opens and says it cannot check the stock', async ({
  page,
  context,
}) => {
  await context.addCookies([
    { name: 'pretend-situation', value: 'inventory-down', domain: 'localhost', path: '/' },
  ]);
  // Only this test opens this product. Another test's stock answer, kept for 10 seconds, would hide
  // the failure.
  await openProduct(page, 'Wool Throw');

  await expect(page.getByText('The stock cannot be checked right now.')).toBeVisible();
  expect((await productData(page)).offers).not.toHaveProperty('availability');
});

test('no photo that the browser asks for is larger than the budget', async ({ page, request }) => {
  const photos = new Set<string>();
  page.on('request', (asked) => {
    if (new URL(asked.url()).pathname.startsWith('/photos/')) photos.add(asked.url());
  });

  await page.goto('/c/home');
  await openProduct(page, 'Stoneware Mug');
  await page.getByRole('link', { name: 'Show the close-up photo' }).click();
  await page.waitForLoadState('networkidle');

  expect(photos.size).toBeGreaterThan(0);
  const sizes = await Promise.all(
    [...photos].map(async (url) => ({
      url,
      bytes: (await (await request.get(url)).body()).length,
    })),
  );
  for (const { url, bytes } of sizes) {
    expect(bytes, url).toBeLessThan(LARGEST_PHOTO_BYTES);
  }
});
