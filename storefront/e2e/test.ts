import { AxeBuilder } from '@axe-core/playwright';
import { test as base, expect } from '@playwright/test';

const WCAG_2_2_AA = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22aa'];

interface Checks {
  /** Fails every test in which the browser reports an error, such as a blocked script. */
  noBrowserErrors: undefined;
  expectAccessible: () => Promise<void>;
}

export const test = base.extend<Checks>({
  noBrowserErrors: [
    async ({ page }, provide) => {
      const errors: string[] = [];
      page.on('pageerror', (error) => errors.push(error.message));
      page.on('console', (message) => {
        if (message.type() === 'error') {
          errors.push(message.text());
        }
      });
      await provide(undefined);
      expect(errors, 'errors in the browser').toEqual([]);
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
