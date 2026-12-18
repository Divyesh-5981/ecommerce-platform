import type { Metadata } from 'next';

import { type Address, ProductList, readFilter } from '@/features/catalog';

interface Props {
  searchParams: Promise<Address>;
}

export async function generateMetadata({ searchParams }: Props): Promise<Metadata> {
  const { q } = readFilter(await searchParams);
  // Result pages change all the time and would compete with the categories.
  return { title: q ? `“${q}”` : 'Search', robots: { index: false, follow: true } };
}

export default async function SearchPage({ searchParams }: Props) {
  const filter = readFilter(await searchParams);
  return (
    <main className="mx-auto flex max-w-6xl flex-col gap-6 px-4 py-8 sm:px-8">
      <h1 className="text-4xl font-bold">{filter.q ? `Search: ${filter.q}` : 'All products'}</h1>
      <ProductList path="/search" filter={filter} />
    </main>
  );
}
