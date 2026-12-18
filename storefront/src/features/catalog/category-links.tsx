import Link from 'next/link';

import type { CategoryResponse } from '@/shared/api/generated/catalog';

import { categoryAddress } from './addresses';
import { Placeholder } from './placeholder';

export function CategoryTiles({ categories }: { categories: readonly CategoryResponse[] }) {
  return (
    <ul className="grid grid-cols-2 gap-4 sm:grid-cols-4">
      {categories.map((category) => (
        <li key={category.slug} className="group relative">
          <Placeholder category={category.slug} className="aspect-square" />
          <Link
            href={categoryAddress(category.slug)}
            className="font-heading mt-2 block text-lg font-semibold after:absolute after:inset-0 hover:underline"
          >
            {category.name}
          </Link>
        </li>
      ))}
    </ul>
  );
}
