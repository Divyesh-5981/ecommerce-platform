import type { Metadata } from 'next';
import { notFound } from 'next/navigation';

import { ProductDetails } from '@/features/catalog';
import { ApiFailure, guestAddress, shop } from '@/shared/api';

interface Props {
  params: Promise<{ id: string }>;
}

async function find(id: string) {
  try {
    return await shop.product(id, await guestAddress());
  } catch (error) {
    // An id that is not even a UUID is refused before Catalog looks: also "not found".
    if (error instanceof ApiFailure && (error.status === 404 || error.status === 400)) {
      notFound();
    }
    throw error;
  }
}

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const product = await find((await params).id);
  return { title: product.name, description: product.description };
}

export default async function ProductPage({ params }: Props) {
  return <ProductDetails product={await find((await params).id)} />;
}
