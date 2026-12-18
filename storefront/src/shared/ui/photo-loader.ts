import type { ImageLoaderProps } from 'next/image';

/** The widths that scripts/photos.mjs makes for every photo. next.config.ts asks only for these. */
export const PHOTO_WIDTHS = [320, 640, 800, 960] as const;

/**
 * We make the sizes ourselves when we build, instead of asking Vercel to make them on request.
 * Vercel's free plan makes 5,000 a month and then shows no photo at all (docs, 12 November 2026).
 */
export default function photoLoader({ src, width }: ImageLoaderProps): string {
  const size = PHOTO_WIDTHS.find((made) => made >= width) ?? PHOTO_WIDTHS[PHOTO_WIDTHS.length - 1];
  return `${src}-${size}.webp`;
}
