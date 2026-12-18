import { AxeBuilder } from '@axe-core/playwright';
import { test as base, expect } from '@playwright/test';

const WCAG_2_2_AA = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];

interface Checks {
  /** Errors that a test expects, such as the 404 of a page that must not exist. */
  expectedBrowserErrors: readonly RegExp[];
  /** Fails every test in which the browser reports an error, such as a blocked script. */
  noBrowserErrors: undefined;
  expectAccessible: () => Promise<void>;
}

export const test = base.extend<Checks>({
  expectedBrowserErrors: [[], { option: true }],
  noBrowserErrors: [
    async ({ page, expectedBrowserErrors }, provide) => {
      const errors: string[] = [];
      page.on('pageerror', (error) => errors.push(error.message));
      page.on('console', (message) => {
        if (message.type() === 'error') {
          errors.push(message.text());
        }
      });
      await provide(undefined);
      const unexpected = errors.filter(
        (error) => !expectedBrowserErrors.some((known) => known.test(error)),
      );
      expect(unexpected, 'errors in the browser').toEqual([]);
    },
    { auto: true },
  ],
  expectAccessible: async ({ page }, provide) => {
    await provide(async () => {
      const { violations } = await new AxeBuilder({ page }).withTags(WCAG_2_2_AA).analyze();
      expect(violations.map(({ id, help, nodes }) => ({ id, help, places: nodes.length }))).toEqual(
        [],
      );
    });
  },
});

export { expect };
