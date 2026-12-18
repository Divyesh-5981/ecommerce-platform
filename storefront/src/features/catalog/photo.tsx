import Image from 'next/image';

import { cn } from '@/shared/ui/cn';

import { photoOf, type View } from './photos';
import { FRAME, Placeholder } from './placeholder';

export function photoTransitionName(productId: string): string {
  return `photo-${productId}`;
}

const FETCH_PRIORITY = { first: 'high', normal: 'auto', later: 'low' } as const;

interface Props {
  product: { sku: string; category: { slug: string } };
  view?: View;
  /** Empty when the name stands next to the photo anyway, as on a card. */
  alt: string;
  /** How wide the photo is on screen, so the browser picks the right file. */
  sizes: string;
  /**
   * "first": what the customer sees first, so it decides LCP. "later": it may wait, such as a
   * photo off to the side in the gallery, so it leaves the line free for the first one.
   */
  importance?: 'first' | 'normal' | 'later';
  className?: string;
}

/** Always 4 to 5, so the page does not jump while the photo loads. */
export function Photo({
  product,
  view = 'main',
  alt,
  sizes,
  importance = 'normal',
  className,
}: Props) {
  const src = photoOf(product.sku, view);
  const frame = cn(FRAME, className);

  if (src === undefined) {
    return <Placeholder category={product.category.slug} className={className} />;
  }
  return (
    <Image
      src={src}
      alt={alt}
      width={960}
      height={1200}
      sizes={sizes}
      preload={importance === 'first'}
      fetchPriority={FETCH_PRIORITY[importance]}
      className={cn(frame, 'h-auto w-full object-cover')}
    />
  );
}
