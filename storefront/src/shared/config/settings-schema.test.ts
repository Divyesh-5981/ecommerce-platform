import { expect, test } from 'vitest';

import { readSettings } from './settings-schema';

test('accepts the settings from the example', () => {
  expect(readSettings({ SITE_URL: 'http://localhost:3000' })).toEqual({
    SITE_URL: 'http://localhost:3000',
  });
});

test.each([undefined, '', 'shop', 'ftp://shop.example'])(
  'names the setting that is wrong: %s',
  (SITE_URL) => {
    expect(() => readSettings({ SITE_URL })).toThrow('SITE_URL');
  },
);
