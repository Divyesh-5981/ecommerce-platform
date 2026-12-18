import { z } from 'zod';

import type { GetProductsParams } from '@/shared/api/generated/catalog';

export const PAGE_SIZE = 24;
const LONGEST_SEARCH = 100;
const LAST_PAGE = 1000;

export const SORT_NAMES = ['name', 'price-low', 'price-high', 'newest'] as const;
export type Sort = (typeof SORT_NAMES)[number];

export const SORTS: Record<Sort, { label: string; api: NonNullable<GetProductsParams['sort']> }> = {
  name: { label: 'Name', api: 'NAME' },
  'price-low': { label: 'Price, low first', api: 'PRICE_LOW_FIRST' },
  'price-high': { label: 'Price, high first', api: 'PRICE_HIGH_FIRST' },
  newest: { label: 'Newest', api: 'NEWEST' },
};

/** What the customer chose. Everything is optional, so a short link stays short. */
export interface Filter {
  readonly q?: string | undefined;
  readonly sort?: Sort | undefined;
  readonly min?: number | undefined;
  readonly max?: number | undefined;
  /** Counted from 1, as people count. */
  readonly page: number;
}

export type Address = Record<string, string | string[] | undefined>;

// A link with a mistake still opens a useful page: a value that does not fit is left out.
const one = z.preprocess((value) => (Array.isArray(value) ? value[0] : value), z.unknown());
const search = one.pipe(z.string().trim().max(LONGEST_SEARCH).optional()).catch(undefined);
const sort = one.pipe(z.enum(SORT_NAMES).optional()).catch(undefined);
const price = one.pipe(z.coerce.number().nonnegative().finite().optional()).catch(undefined);
const page = one.pipe(z.coerce.number().int().min(1).max(LAST_PAGE)).catch(1);

/** Reads the address. Never fails. */
export function readFilter(address: Address): Filter {
  const min = price.parse(emptyIsMissing(address['min']));
  const max = price.parse(emptyIsMissing(address['max']));
  const [low, high] = min !== undefined && max !== undefined && min > max ? [max, min] : [min, max];
  return {
    q: search.parse(address['q']) || undefined,
    sort: sort.parse(address['sort']),
    min: low,
    max: high,
    page: page.parse(address['page'] ?? 1),
  };
}

/** Leaves out what is the same as nothing, so every filter has exactly one address. */
export function queryOf(filter: Partial<Filter>): Record<string, string> {
  const query: Record<string, string> = {};
  if (filter.q) query['q'] = filter.q;
  if (filter.sort) query['sort'] = filter.sort;
  if (filter.min !== undefined) query['min'] = String(filter.min);
  if (filter.max !== undefined) query['max'] = String(filter.max);
  if (filter.page !== undefined && filter.page > 1) query['page'] = String(filter.page);
  return query;
}

export function addressOf(path: string, filter: Partial<Filter>): string {
  const text = new URLSearchParams(queryOf(filter)).toString();
  return text ? `${path}?${text}` : path;
}

/** Without a sort, a search shows the best match first and a list goes by name. */
export function questionFor(filter: Filter, category?: string): GetProductsParams {
  return {
    q: filter.q,
    category,
    minPrice: filter.min,
    maxPrice: filter.max,
    sort: filter.sort ? SORTS[filter.sort].api : filter.q ? undefined : 'NAME',
    page: filter.page - 1,
    size: PAGE_SIZE,
  };
}

function emptyIsMissing(value: Address[string]) {
  return value === '' ? undefined : value;
}
