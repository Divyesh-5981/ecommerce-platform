import type { Metadata } from 'next';
import { notFound } from 'next/navigation';

import { type Address, categoryAddress, ProductList, readFilter } from '@/features/catalog';
import { guestAddress, shop } from '@/shared/api';

interface Props {
  params: Promise<{ slug: string }>;
  searchParams: Promise<Address>;
}

async function categoryOf(slug: string) {
  const categories = await shop.categories('all', await guestAddress());
  return categories.find((category) => category.slug === slug) ?? notFound();
}

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { slug } = await params;
  const category = await categoryOf(slug);
  // Every filter of a category is the same page for search engines.
  return { title: category.name, alternates: { canonical: `/c/${slug}` } };
}

export default async function CategoryPage({ params, searchParams }: Props) {
  const { slug } = await params;
  const category = await categoryOf(slug);

  return (
    <main className="mx-auto flex max-w-6xl flex-col gap-6 px-4 py-8 sm:px-8">
      <h1 className="text-4xl font-bold">{category.name}</h1>
      <ProductList
        path={categoryAddress(slug)}
        filter={readFilter(await searchParams)}
        category={slug}
      />
    </main>
  );
}
