import { existsSync } from 'node:fs';

import { expect, test } from 'vitest';

import sources from './photo-sources.json';

const entries = Object.entries(sources);

test.each(entries)('%s has a master photo, so its page asks for no missing file', (sku) => {
  expect(existsSync(`photo-masters/${sku}.webp`)).toBe(true);
});

test.each(entries)('%s is CC0, with its source page written down', (_, source) => {
  expect(source.license).toBe('CC0 1.0');
  expect(source.page).toMatch(/^https:\/\/commons\.wikimedia\.org\/wiki\/File:/);
});
