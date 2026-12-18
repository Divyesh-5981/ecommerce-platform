import { expect, test } from '@playwright/test';

const SIZES = [
  { name: 'wide', width: 1280, height: 900 },
  { name: 'phone', width: 320, height: 700 },
];

for (const colorScheme of ['light', 'dark'] as const) {
  for (const size of SIZES) {
    test(`the design page looks the same: ${colorScheme}, ${size.name}`, async ({ page }) => {
      await page.emulateMedia({ colorScheme });
      await page.setViewportSize(size);
      await page.goto('/design');

      await expect(page).toHaveScreenshot(`design-${colorScheme}-${size.name}.png`, {
        fullPage: true,
      });
    });
  }
}
