import { CategoryTiles, ProductGrid } from '@/features/catalog';
import { guestAddress, shop } from '@/shared/api';

/** Two of each category, because the newest products often come from one category only. */
const NEW_OF_EACH = 2;

export default async function HomePage() {
  const guest = await guestAddress();
  const categories = await shop.categories('all', guest);
  const newest = await Promise.all(
    categories.map((category) =>
      shop.products({ category: category.slug, sort: 'NEWEST', page: 0, size: NEW_OF_EACH }, guest),
    ),
  );

  return (
    <main className="mx-auto flex max-w-6xl flex-col gap-12 px-4 py-8 sm:px-8">
      <section className="flex flex-col gap-2">
        <h1 className="text-5xl font-bold">Oddment</h1>
        <p className="text-muted max-w-prose text-lg">
          Well-made books, electronics, toys and things for the home. Few of each, chosen with care.
        </p>
      </section>
      <section aria-labelledby="categories" className="flex flex-col gap-4">
        <h2 id="categories" className="text-2xl font-semibold">
          Shop by category
        </h2>
        <CategoryTiles categories={categories} />
      </section>
      <section aria-labelledby="newest" className="flex flex-col gap-4">
        <h2 id="newest" className="text-2xl font-semibold">
          New on the shelf
        </h2>
        <ProductGrid products={newest.flatMap((page) => page.items)} level={3} />
      </section>
    </main>
  );
}
