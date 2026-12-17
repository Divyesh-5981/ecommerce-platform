import { http, HttpResponse } from 'msw';

import { GetProductsParams } from '@/shared/api/generated/catalog';

import { page, problem, readIds, readQuery, requireId } from './answers';
import { asAnswer, categories, findProduct, type PretendProduct, products } from './products';
import { hasWords, search } from './search';

const LOW_STOCK = 5;

type Compare = (a: PretendProduct, b: PretendProduct) => number;
type Order = NonNullable<GetProductsParams['sort']>;

const newestFirst: Compare = (a, b) => (a.id < b.id ? 1 : -1);
const orders: Record<Order, Compare> = {
  NAME: (a, b) => a.name.localeCompare(b.name, 'en'),
  PRICE_LOW_FIRST: (a, b) => a.price.amount - b.price.amount || newestFirst(b, a),
  PRICE_HIGH_FIRST: (a, b) => b.price.amount - a.price.amount || newestFirst(a, b),
  NEWEST: newestFirst,
};

function matching({ q, category, minPrice = 0, maxPrice = Infinity, sort }: GetProductsParams) {
  if (category !== undefined && !categories.some(({ slug }) => slug === category)) {
    throw problem(400, 'UNKNOWN_CATEGORY', 'The category does not exist');
  }
  const bestFirst = hasWords(q) ? search(products, q) : undefined;
  const found = (bestFirst ?? products).filter(
    (product) =>
      (category === undefined || product.category.slug === category) &&
      product.price.amount >= minPrice &&
      product.price.amount <= maxPrice,
  );
  return bestFirst && sort === undefined ? found : found.toSorted(orders[sort ?? 'NAME']);
}

export const catalog = [
  http.get('*/api/v1/products', ({ request }) => {
    const filter = readQuery(request, GetProductsParams);
    return HttpResponse.json(page(matching(filter).map(asAnswer), filter));
  }),

  http.get('*/api/v1/products/lookup', ({ request }) =>
    HttpResponse.json(
      readIds(request)
        .flatMap((id) => findProduct(id) ?? [])
        .map(asAnswer),
    ),
  ),

  http.get('*/api/v1/products/:id', ({ params }) => {
    const product = findProduct(requireId(params['id']));
    if (!product) {
      throw problem(404, 'PRODUCT_NOT_FOUND', 'The product does not exist');
    }
    return HttpResponse.json(asAnswer(product));
  }),

  http.get('*/api/v1/categories', () => HttpResponse.json(categories)),

  http.get('*/api/v1/availability', ({ request }) =>
    HttpResponse.json(
      readIds(request).map((productId) => ({
        productId,
        availability: availabilityOf(findProduct(productId)?.stock ?? 0),
      })),
    ),
  ),
];

function availabilityOf(stock: number): 'IN_STOCK' | 'LOW' | 'OUT' {
  if (stock > LOW_STOCK) {
    return 'IN_STOCK';
  }
  return stock > 0 ? 'LOW' : 'OUT';
}
