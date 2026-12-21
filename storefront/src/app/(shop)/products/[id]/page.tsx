import type { Metadata } from 'next';
import { notFound } from 'next/navigation';

import { ProductDetails, productAddress } from '@/features/catalog';
import { ApiFailure, guestAddress, shop } from '@/shared/api';
import { settings } from '@/shared/config/settings';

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

/** The page is useful without it, so any failure, slow answer included, means "unknown". */
async function stockOf(id: string) {
  try {
    const [answer] = await shop.availability([id], await guestAddress());
    return answer?.availability;
  } catch {
    return undefined;
  }
}

export async function generateMetadata({ params }: Props): Promise<Metadata> {
  const { id } = await params;
  const product = await find(id);
  return {
    title: product.name,
    description: product.description,
    alternates: { canonical: productAddress(id) },
  };
}

/** Both questions go out at once. The stock is in the HTML, for search engines and without JavaScript. */
export default async function ProductPage({ params }: Props) {
  const { id } = await params;
  const [product, stock] = await Promise.all([find(id), stockOf(id)]);
  const url = new URL(productAddress(id), settings.SITE_URL).href;
  return <ProductDetails product={product} stock={stock} url={url} />;
}
