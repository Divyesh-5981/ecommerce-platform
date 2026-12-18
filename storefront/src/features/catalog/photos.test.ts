import { expect, test } from 'vitest';

import { photoOf } from './photos';

test('a product added later, without a photo, gets none', () => {
  expect(photoOf('ADDED-BY-A-TEST', 'main')).toBeUndefined();
});

test('an inherited name such as "constructor" is not a photo', () => {
  expect(photoOf('constructor', 'main')).toBeUndefined();
});
