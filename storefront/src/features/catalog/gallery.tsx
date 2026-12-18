import { ViewTransition } from 'react';

import type { ProductResponse } from '@/shared/api/generated/catalog';

import { Photo, photoTransitionName } from './photo';
import { photoOf, type View, VIEWS } from './photos';
import { Placeholder } from './placeholder';

/** Half of max-w-5xl from md up, else the whole screen. */
const LARGE_SIZES = '(min-width: 768px) 480px, 100vw';

const NAMES: Record<View, string> = { main: 'whole', detail: 'close-up' };

/**
 * Works without JavaScript: the photos snap side by side, a finger swipes, arrow keys scroll once
 * the row has focus, and each small photo is a link to its large one. Pinch to zoom is the browser's.
 */
export function Gallery({ product }: { product: ProductResponse }) {
  const name = photoTransitionName(product.id);

  if (photoOf(product.sku, 'main') === undefined) {
    return (
      <ViewTransition name={name}>
        <Placeholder category={product.category.slug} />
      </ViewTransition>
    );
  }
  return (
    <div className="flex min-w-0 flex-col gap-3">
      <section
        aria-label={`Photos of ${product.name}`}
        // A row that scrolls, with nothing inside to focus, must take the focus itself (axe:
        // scrollable-region-focusable). Then the arrow keys scroll it.
        // oxlint-disable-next-line jsx-a11y/no-noninteractive-tabindex
        tabIndex={0}
        className="focus-visible:outline-action flex snap-x snap-mandatory [scrollbar-width:none] overflow-x-auto overscroll-x-contain rounded-md focus-visible:outline-2 focus-visible:outline-offset-2"
      >
        {VIEWS.map((view) => (
          <div key={view} id={`photo-${view}`} className="w-full shrink-0 snap-center scroll-mt-4">
            {view === 'main' ? (
              <ViewTransition name={name}>
                <Photo
                  product={product}
                  alt={product.name}
                  sizes={LARGE_SIZES}
                  importance="first"
                />
              </ViewTransition>
            ) : (
              <Photo
                product={product}
                view={view}
                alt={`${product.name}, ${NAMES[view]}`}
                sizes={LARGE_SIZES}
                importance="later"
              />
            )}
          </div>
        ))}
      </section>
      <ul className="flex gap-2">
        {VIEWS.map((view) => (
          <li key={view}>
            <a
              href={`#photo-${view}`}
              className="ring-line focus-visible:outline-action block w-16 rounded-md hover:ring-2 focus-visible:outline-2 focus-visible:outline-offset-2"
            >
              <Photo product={product} view={view} alt="" sizes="64px" importance="later" />
              <span className="sr-only">Show the {NAMES[view]} photo</span>
            </a>
          </li>
        ))}
      </ul>
    </div>
  );
}
