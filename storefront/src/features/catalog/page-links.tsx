import { ChevronLeft, ChevronRight } from 'lucide-react';
import type { Route } from 'next';
import Link from 'next/link';

import { type Filter, queryOf } from './filter';

const linkStyle =
  'inline-flex h-11 items-center gap-1 rounded-md px-3 text-action hover:bg-ink/6 aria-disabled:pointer-events-none aria-disabled:text-muted';

export function PageLinks({ path, filter, pages }: { path: Route; filter: Filter; pages: number }) {
  if (pages <= 1) {
    return null;
  }
  const to = (page: number) => ({ pathname: path, query: queryOf({ ...filter, page }) });
  const first = filter.page <= 1;
  const last = filter.page >= pages;

  return (
    <nav aria-label="Pages" className="flex items-center justify-center gap-2">
      <Link
        href={to(filter.page - 1)}
        aria-disabled={first}
        tabIndex={first ? -1 : undefined}
        className={linkStyle}
      >
        <ChevronLeft aria-hidden className="size-5" /> Back
      </Link>
      <p className="text-muted px-2 tabular-nums" aria-current="page">
        Page {filter.page} of {pages}
      </p>
      <Link
        href={to(filter.page + 1)}
        aria-disabled={last}
        tabIndex={last ? -1 : undefined}
        className={linkStyle}
      >
        Next <ChevronRight aria-hidden className="size-5" />
      </Link>
    </nav>
  );
}
