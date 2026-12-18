import { expect, test } from './test';

const nonceOf = (policy: string | undefined) => policy?.match(/'nonce-([^']+)'/)?.[1];

test('every answer has its own nonce, and all scripts carry it', async ({ page }) => {
  const first = await page.goto('/');
  const firstNonce = nonceOf(first?.headers()['content-security-policy']);
  const scripts = await page.evaluate(() => Array.from(document.scripts, ({ nonce }) => nonce));
  const second = await page.goto('/');

  expect(firstNonce).toBeTruthy();
  expect(scripts.length).toBeGreaterThan(0);
  expect(new Set(scripts)).toEqual(new Set([firstNonce]));
  expect(nonceOf(second?.headers()['content-security-policy'])).not.toBe(firstNonce);
});

test('a script that somebody injects does not run', async ({ browser, baseURL }) => {
  // A page of its own, because here the browser must report an error.
  const page = await browser.newPage();
  await page.goto(baseURL ?? '/');

  await page.evaluate(() => {
    const review = document.createElement('div');
    review.innerHTML = '<img src="data:," onerror="window.hacked = true">';
    document.body.append(review);
  });

  await expect(page.locator('img[src="data:,"]')).toHaveJSProperty('complete', true);
  expect(await page.evaluate(() => 'hacked' in window)).toBe(false);
  await page.close();
});

test('the fixed security headers are there', async ({ request }) => {
  const headers = (await request.get('/')).headers();

  expect(headers).toMatchObject({
    'x-content-type-options': 'nosniff',
    'referrer-policy': 'strict-origin-when-cross-origin',
    'strict-transport-security': expect.stringContaining('max-age='),
  });
  expect(headers['x-powered-by']).toBeUndefined();
});
