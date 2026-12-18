import { expect, test } from './test';

const PHONE_WIDTH = 320;

test.describe('the design page', () => {
  for (const colorScheme of ['light', 'dark'] as const) {
    test(`is accessible in ${colorScheme} mode`, async ({ page, expectAccessible }) => {
      await page.emulateMedia({ colorScheme });
      await page.goto('/design');

      await expectAccessible();
    });
  }

  test('fits a phone that is 320 pixels wide', async ({ page }) => {
    await page.setViewportSize({ width: PHONE_WIDTH, height: 700 });
    await page.goto('/design');

    expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBe(PHONE_WIDTH);
  });

  test('opens and closes the drawer by keyboard, and gives the focus back', async ({ page }) => {
    await page.goto('/design');
    const opener = page.getByRole('button', { name: 'Open the cart' });
    await opener.focus();
    await page.keyboard.press('Enter');

    const drawer = page.getByRole('dialog', { name: 'Your cart' });
    await expect(drawer).toBeVisible();
    await expect(drawer.getByRole('button', { name: 'Close' })).toBeFocused();
    await page.keyboard.press('Escape');
    await expect(drawer).toBeHidden();
    await expect(opener).toBeFocused();
  });

  test('shows clearly where the keyboard is', async ({ page }) => {
    await page.goto('/design');
    await page.keyboard.press('Tab');

    const focused = page.locator(':focus');
    await expect(focused).toHaveAccessibleName('Light');
    await expect(focused).toHaveCSS('outline-style', 'solid');
    await expect(focused).toHaveCSS('outline-width', '2px');
  });

  test('moves nothing for people who asked for less motion', async ({ page }) => {
    await page.emulateMedia({ reducedMotion: 'reduce' });
    await page.goto('/design');
    await page.getByRole('button', { name: 'Put one in the cart' }).click();

    const motion = await page.evaluate(() =>
      getComputedStyle(document.documentElement).getPropertyValue('--motion').trim(),
    );
    expect(motion).toBe('0');
  });
});

test.describe('without JavaScript', () => {
  test.use({ javaScriptEnabled: false });

  test('the color choice still works and is kept', async ({ page }) => {
    await page.emulateMedia({ colorScheme: 'light' });
    await page.goto('/design');
    await page.getByRole('button', { name: 'Dark' }).click();

    await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark');
    await expect(page.getByRole('button', { name: 'Dark' })).toHaveAttribute(
      'aria-pressed',
      'true',
    );
    await page.reload();
    await expect(page.locator('html')).toHaveAttribute('data-theme', 'dark');
    await page.getByRole('button', { name: 'Like my device' }).click();
    await expect(page.locator('html')).not.toHaveAttribute('data-theme');
  });
});
