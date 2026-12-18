import Link from 'next/link';

import { CategoryNav, SearchBox } from '@/features/catalog';
import type { CategoryResponse } from '@/shared/api/generated/catalog';

export function Header({ categories }: { categories: readonly CategoryResponse[] }) {
  return (
    <header className="border-line/30 bg-page border-b">
      <div className="mx-auto flex max-w-6xl flex-col gap-3 px-4 pt-4 sm:px-8">
        <div className="flex flex-wrap items-center gap-x-6 gap-y-3">
          <Link href="/" className="font-heading text-2xl font-bold">
            Oddment
          </Link>
          <SearchBox />
        </div>
        <CategoryNav categories={categories} />
      </div>
    </header>
  );
}
