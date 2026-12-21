import sources from './photo-sources.json';

/** Where each photo comes from. All are CC0, so no credit is required, but we keep the record. */
export interface PhotoSource {
  file: string;
  page: string;
  author: string;
  /** Always "CC0 1.0". photo-sources.test.ts checks it. */
  license: string;
}

export type View = 'main' | 'detail';
export const VIEWS: readonly View[] = ['main', 'detail'];

const known: Readonly<Record<string, PhotoSource>> = sources;

/** Products added later, such as by tests, have no photo. They keep the drawn placeholder. */
export function photoOf(sku: string, view: View): string | undefined {
  return Object.hasOwn(known, sku) ? `/photos/${sku.toLowerCase()}-${view}` : undefined;
}
