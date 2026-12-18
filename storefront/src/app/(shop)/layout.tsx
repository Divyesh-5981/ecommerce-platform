import type { ReactNode } from 'react';

import { Header } from '@/features/site';
import { guestAddress, shop } from '@/shared/api';

export default async function ShopLayout({ children }: { children: ReactNode }) {
  // Without categories the header still works: search and the home link remain.
  const categories = await shop.categories('all', await guestAddress()).catch(() => []);
  return (
    <>
      <a
        href="#content"
        className="focus:bg-surface sr-only focus:not-sr-only focus:fixed focus:top-2 focus:left-2 focus:z-50 focus:rounded-md focus:p-3"
      >
        Skip to the products
      </a>
      <Header categories={categories} />
      <div id="content">{children}</div>
    </>
  );
}
