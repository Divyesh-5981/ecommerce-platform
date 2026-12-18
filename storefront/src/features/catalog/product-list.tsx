import { SearchX } from 'lucide-react';
import type { Route } from 'next';
import Link from 'next/link';

import { ApiFailure, guestAddress, shop } from '@/shared/api';
import { Notice } from '@/shared/ui/notice';

import { type Filter, questionFor } from './filter';
import { FilterForm } from './filter-form';
import { PageLinks } from './page-links';
import { ProductGrid } from './product-grid';

interface Props {
  path: Route;
  filter: Filter;
  category?: string;
}

/** Filters, products and page links. Each piece is HTML from the server, so no JavaScript is needed. */
export async function ProductList({ path, filter, category }: Props) {
  const found = await load(filter, category);

  return (
    <div className="flex flex-col gap-6">
      <FilterForm path={path} filter={filter} />
      {found instanceof ApiFailure ? (
        <Unavailable failure={found} path={path} />
      ) : (
        <>
          <output className="text-muted">{countText(found.totalItems, filter.q)}</output>
          {found.items.length > 0 ? (
            <ProductGrid products={found.items} level={2} onFirstScreen />
          ) : (
            <Empty path={path} filter={filter} pages={found.totalPages} />
          )}
          <PageLinks path={path} filter={filter} pages={found.totalPages} />
        </>
      )}
    </div>
  );
}

async function load(filter: Filter, category?: string) {
  try {
    return await shop.products(questionFor(filter, category), await guestAddress());
  } catch (error) {
    if (error instanceof ApiFailure && error.code !== 'UNEXPECTED_ANSWER') {
      return error;
    }
    throw error;
  }
}

function countText(total: number, q: string | undefined): string {
  const products = total === 1 ? '1 product' : `${total} products`;
  return q ? `${products} for “${q}”` : products;
}

function Empty({ path, filter, pages }: { path: Route; filter: Filter; pages: number }) {
  const pageTooFar = filter.page > 1 && filter.page > pages;
  return (
    <div className="flex flex-col items-center gap-3 py-12 text-center">
      <SearchX aria-hidden className="text-muted size-10" strokeWidth={1.25} />
      <p className="text-lg font-medium">
        {pageTooFar ? `There is no page ${filter.page}.` : 'Nothing matches.'}
      </p>
      <Link href={path} className="text-action underline-offset-4 hover:underline">
        {pageTooFar ? 'Go to the first page' : 'Show everything'}
      </Link>
    </div>
  );
}

function Unavailable({ failure, path }: { failure: ApiFailure; path: Route }) {
  const busy = failure.code === 'TOO_MANY_REQUESTS';
  return (
    <Notice tone="neutral">
      <p className="font-medium">
        {busy ? 'Many people are looking right now.' : 'The shelves cannot be reached right now.'}
      </p>
      <p className="text-muted">
        Please{' '}
        <Link href={path} className="text-action underline">
          try again
        </Link>{' '}
        in a moment.
        {failure.traceId && <span className="block text-sm">Reference: {failure.traceId}</span>}
      </p>
    </Notice>
  );
}
