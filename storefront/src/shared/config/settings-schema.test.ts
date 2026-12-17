import { expect, test } from 'vitest';

import { readSettings } from './settings-schema';

const pretend = { SITE_URL: 'http://localhost:3000', API: 'pretend' };
const real = {
  SITE_URL: 'https://shop.example',
  API: 'real',
  API_URL: 'http://127.0.0.1:8000',
  STOREFRONT_GATEWAY_KEY: 'a-key',
};

test.each([pretend, real])('accepts complete settings for the $API API', (settings) => {
  expect(readSettings(settings)).toEqual(settings);
});

test.each([
  ['SITE_URL', { ...pretend, SITE_URL: undefined }],
  ['SITE_URL', { ...pretend, SITE_URL: '' }],
  ['SITE_URL', { ...pretend, SITE_URL: 'shop' }],
  ['SITE_URL', { ...pretend, SITE_URL: 'ftp://shop.example' }],
  ['API', { ...pretend, API: undefined }],
  ['API', { ...pretend, API: 'prod' }],
  ['API_URL', { ...real, API_URL: undefined }],
  ['STOREFRONT_GATEWAY_KEY', { ...real, STOREFRONT_GATEWAY_KEY: '' }],
])('names %s if it is wrong', (name, settings) => {
  expect(() => readSettings(settings)).toThrow(`at ${name}`);
});
