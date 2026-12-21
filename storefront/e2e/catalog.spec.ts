import type { Page } from '@playwright/test';

import { expect, test } from './test';

const prices = async (page: Page) =>
  (await page.getByRole('main').getByRole('listitem').locator('span.bg-tag').allInnerTexts()).map(
    (text) => Number(text.replace(/[^0-9.]/g, '')),
  );

test('from the home page to a category and a product', async ({ page, expectAccessible }) => {
  await page.goto('/');
  await expect(page.getByRole('heading', { name: 'New on the shelf' })).toBeVisible();
  await expectAccessible();

  await page.getByRole('main').getByRole('link', { name: 'Books' }).click();
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Books');
  await expect(page.getByText('16 products')).toBeVisible();
  await expect(
    page.getByRole('navigation', { name: 'Categories' }).getByRole('link', { name: 'Books' }),
  ).toHaveAttribute('aria-current', 'page');
  await expectAccessible();

  await page.getByRole('link', { name: 'Knots You Will Use' }).click();
  await expect(page.getByRole('heading', { level: 1 })).toHaveText('Knots You Will Use');
  // After a click, Next.js may send the title a moment after the page.
  await expect(page).toHaveTitle(/Knots You Will Use/);
  await expectAccessible();
});

test('an empty search says so, and leads back', async ({ page, expectAccessible }) => {
  await page.goto('/search?q=zebra%20umbrella');

  await expect(page.getByText('Nothing matches.')).toBeVisible();
  await expectAccessible();
  await page.getByRole('link', { name: 'Show everything' }).click();
  await expect(page.getByText('64 products')).toBeVisible();
});

test.describe('addresses that do not exist', () => {
  // The browser reports the 404 of the page itself as an error.
  test.use({ expectedBrowserErrors: [/status of 404/] });

  test('a category that does not exist is "not found"', async ({ page, expectAccessible }) => {
    const answer = await page.goto('/c/garden');

    expect(answer?.status()).toBe(404);
    await expect(page.getByRole('heading', { level: 1 })).toHaveText('We cannot find this page');
    await expectAccessible();
  });

  test('a product that does not exist is "not found"', async ({ page }) => {
    expect((await page.goto('/products/0190a000-0000-7000-8000-999999999999'))?.status()).toBe(404);
    expect((await page.goto('/products/not-an-id'))?.status()).toBe(404);
  });
});

test('a mistake in the address still opens the page', async ({ page }) => {
  await page.goto('/c/books?sort=cheapest&min=lots&page=-3');

  await expect(page.getByText('16 products')).toBeVisible();
});

test('when Catalog is down, the page says so calmly', async ({
  page,
  context,
  expectAccessible,
}) => {
  await context.addCookies([
    { name: 'pretend-situation', value: 'catalog-down', domain: 'localhost', path: '/' },
  ]);
  // A search nobody else makes, so no kept answer hides the failure.
  await page.goto('/search?q=down%20test');

  await expect(page.getByText('The shelves cannot be reached right now.')).toBeVisible();
  await expect(page.getByRole('link', { name: 'Oddment' })).toBeVisible();
  await expectAccessible();
});

test.describe('without JavaScript', () => {
  test.use({ javaScriptEnabled: false });

  test('search from the header', async ({ page }) => {
    await page.goto('/');
    await page.getByRole('searchbox', { name: 'Search the shop' }).fill('lamp');
    await page.getByRole('searchbox', { name: 'Search the shop' }).press('Enter');

    await expect(page).toHaveURL(/\/search\?q=lamp$/);
    await expect(page.getByText('3 products for “lamp”')).toBeVisible();
  });

  test('sort and a price range', async ({ page }) => {
    await page.goto('/c/books');
    await page.getByLabel('Sort', { exact: true }).selectOption('price-high');
    await page.getByRole('spinbutton', { name: 'From' }).fill('15');
    await page.getByRole('spinbutton', { name: 'To' }).fill('30');
    await page.getByRole('button', { name: 'Show' }).click();

    await expect(page).toHaveURL(/\/c\/books\?sort=price-high&min=15&max=30$/);
    const shown = await prices(page);
    expect(shown.length).toBeGreaterThan(0);
    expect(shown.every((price) => price >= 15 && price <= 30)).toBe(true);
    expect(shown).toEqual(shown.toSorted((a, b) => b - a));

    await page.getByRole('link', { name: 'Clear' }).click();
    await expect(page).toHaveURL(/\/c\/books$/);
  });

  test('pages', async ({ page }) => {
    await page.goto('/search');
    await expect(page.getByText('Page 1 of 3')).toBeVisible();
    expect(await prices(page)).toHaveLength(24);

    await page.getByRole('link', { name: 'Next' }).click();
    await expect(page).toHaveURL(/\/search\?page=2$/);
    await expect(page.getByText('Page 2 of 3')).toBeVisible();
  });
});
