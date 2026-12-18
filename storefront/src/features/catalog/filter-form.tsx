import { SlidersHorizontal } from 'lucide-react';
import type { Route } from 'next';
import Link from 'next/link';

import { buttonVariants } from '@/shared/ui/button-style';

import { type Filter, SORT_NAMES, SORTS } from './filter';

const BEST_MATCH = '';

/**
 * A plain form that sends GET, so the address holds the filter and the back button works.
 * Without JavaScript, it works the same.
 */
export function FilterForm({ path, filter }: { path: Route; filter: Filter }) {
  const filtered =
    filter.sort !== undefined || filter.min !== undefined || filter.max !== undefined;

  return (
    <form action={path} className="flex flex-wrap items-end gap-3" aria-label="Filter and sort">
      {filter.q && <input type="hidden" name="q" value={filter.q} />}
      <div className="flex flex-col gap-1.5">
        <label htmlFor="sort" className="text-sm font-medium">
          Sort
        </label>
        <select
          id="sort"
          name="sort"
          defaultValue={filter.sort ?? BEST_MATCH}
          className="border-line bg-surface h-11 rounded-md border px-3 text-base font-normal"
        >
          <option value={BEST_MATCH}>{filter.q ? 'Best match' : SORTS.name.label}</option>
          {SORT_NAMES.filter((name) => filter.q || name !== 'name').map((name) => (
            <option key={name} value={name}>
              {SORTS[name].label}
            </option>
          ))}
        </select>
      </div>
      <fieldset className="flex items-end gap-2">
        <legend className="mb-1.5 text-sm font-medium">Price in dollars</legend>
        <PriceInput name="min" label="From" value={filter.min} />
        <span aria-hidden className="text-muted pb-3">
          to
        </span>
        <PriceInput name="max" label="To" value={filter.max} />
      </fieldset>
      {/* A native button: Base UI would add JavaScript to every list for a plain submit. */}
      <button type="submit" className={buttonVariants({ variant: 'secondary' })}>
        <SlidersHorizontal aria-hidden /> Show
      </button>
      {filtered && (
        <Link
          href={path}
          className="text-action flex h-11 items-center px-2 underline-offset-4 hover:underline"
        >
          Clear
        </Link>
      )}
    </form>
  );
}

function PriceInput({
  name,
  label,
  value,
}: {
  name: string;
  label: string;
  value?: number | undefined;
}) {
  return (
    <label className="flex flex-col">
      <span className="sr-only">{label}</span>
      <input
        name={name}
        type="number"
        inputMode="decimal"
        min={0}
        step="any"
        placeholder={label}
        defaultValue={value}
        className="border-line bg-surface placeholder:text-muted h-11 w-24 rounded-md border px-3 text-base tabular-nums"
      />
    </label>
  );
}
