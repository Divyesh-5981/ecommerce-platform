'use client';

import Link from 'next/link';
import { usePathname } from 'next/navigation';

import type { CategoryResponse } from '@/shared/api/generated/catalog';

import { categoryAddress } from './addresses';

/**
 * In the header, which does not know the page. Only the browser's address does.
 * No cn() here: it would bring tailwind-merge, 8 KB, into the browser for two class lists.
 */
export function CategoryNav({ categories }: { categories: readonly CategoryResponse[] }) {
  const path = usePathname();
  return (
    <nav aria-label="Categories">
      <ul className="-mx-2 flex gap-1 overflow-x-auto px-2">
        {categories.map((category) => {
          const address = categoryAddress(category.slug);
          const current = path === address;
          return (
            <li key={category.slug}>
              <Link
                href={address}
                aria-current={current ? 'page' : undefined}
                className={`hover:text-ink inline-flex h-11 items-center rounded-md px-3 whitespace-nowrap ${current ? 'bg-ink/6 text-ink' : 'text-muted'}`}
              >
                {category.name}
              </Link>
            </li>
          );
        })}
      </ul>
    </nav>
  );
}
