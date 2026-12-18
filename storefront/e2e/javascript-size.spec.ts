import { expect, test } from './test';

const KILOBYTE = 1024;

/**
 * Compressed, as the customer downloads it, including the code that Next.js prefetches for links.
 * Raise a number only together with a reason. Plan section 8: catalog pages 170 KB. The home page
 * had 140 while it was one heading. With the catalog it measured 140.4 KB on 18 December 2026.
 */
const budgets = { '/': 170, '/c/books': 170, '/search?q=lamp': 170 };

for (const [path, budget] of Object.entries(budgets)) {
  test(`${path} loads at most ${budget} KB of JavaScript`, async ({ page }) => {
    const sizes: Promise<number>[] = [];
    page.on('requestfinished', (request) => {
      if (request.resourceType() === 'script') {
        sizes.push(request.sizes().then((size) => size.responseBodySize));
      }
    });

    await page.goto(path, { waitUntil: 'networkidle' });

    const total = (await Promise.all(sizes)).reduce((sum, size) => sum + size, 0) / KILOBYTE;
    test.info().annotations.push({ type: 'size', description: `${total.toFixed(1)} KB` });
    expect(total).toBeGreaterThan(0);
    expect(total).toBeLessThanOrEqual(budget);
  });
}
