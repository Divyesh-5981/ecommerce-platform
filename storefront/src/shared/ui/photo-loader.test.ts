import { describe, expect, it } from 'vitest';

import photoLoader from './photo-loader';

describe('photoLoader', () => {
  it.each([
    [320, 320],
    [400, 640],
    [640, 640],
    [700, 800],
    [961, 960],
    [3840, 960],
  ])('asks for %i pixels with the file of %i', (width, made) => {
    expect(photoLoader({ src: '/photos/home-001-main', width })).toBe(
      `/photos/home-001-main-${made}.webp`,
    );
  });
});
