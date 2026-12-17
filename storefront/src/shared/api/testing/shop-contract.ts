import { beforeAll, describe, expect, test } from 'vitest';

import exampleProducts from '../../../../example-data/products.json';
import { ApiFailure } from '../failure';
import type { GetProductsParams, ProductResponse } from '../generated/catalog';
import type { PlaceOrderRequest } from '../generated/order';
import type { Shop } from '../shop';

const UNKNOWN_ID = '00000000-0000-4000-8000-000000000001';
const GOOD_CARD = 'pm_card_visa';
const REFUSED_CARD = 'pm_card_visa_chargeDeclined';
const ADDRESS = { recipient: 'Asha Rao', line1: '12 Lake Road', city: 'Pune', country: 'IN' };
const DECIDED = { timeout: 20_000, interval: 200 };

const exampleSkus = new Set(exampleProducts.map(({ sku }) => sku));

/**
 * What the storefront expects from its backend. The pretend API and the real one must both pass,
 * because tests with a pretend API that behaves differently prove nothing.
 */
export function describeShop(name: string, shop: Shop, logIn: () => Promise<string>): void {
  /** A real shop has other products too. We only look at the ones that we know. */
  async function find(filter: GetProductsParams): Promise<ProductResponse[]> {
    const { items, totalPages, page } = await shop.products({ size: 100, ...filter });
    const known = items.filter(({ sku }) => exampleSkus.has(sku));
    return page + 1 < totalPages
      ? [...known, ...(await find({ ...filter, page: page + 1 }))]
      : known;
  }

  async function productWith(sku: string): Promise<ProductResponse> {
    const product = (await find({})).find((other) => other.sku === sku);
    if (!product) {
      throw new Error(`${sku} is missing. Run "pnpm example-products"`);
    }
    return product;
  }

  const namesOf = (products: readonly ProductResponse[]) => products.map((product) => product.name);

  describe(`${name}: products`, () => {
    test('has all example products', async () => {
      expect(await find({})).toHaveLength(exampleProducts.length);
    });

    test('cuts the list into pages', async () => {
      const first = await shop.products({ size: 5 });
      const second = await shop.products({ size: 5, page: 1 });

      expect(first).toMatchObject({ page: 0, size: 5 });
      expect(first.totalPages).toBe(Math.ceil(first.totalItems / 5));
      const ids = [...first.items, ...second.items].map(({ id }) => id);
      expect(new Set(ids).size).toBe(10);
    });

    test('shows one category', async () => {
      const toys = await find({ category: 'toys' });

      expect(toys).toHaveLength(16);
      expect(new Set(toys.map(({ category }) => category.name))).toEqual(new Set(['Toys']));
    });

    test.each(['PRICE_LOW_FIRST', 'PRICE_HIGH_FIRST'] as const)('sorts by %s', async (sort) => {
      const amounts = (await find({ sort })).map(({ price }) => price.amount);
      const lowFirst = amounts.toSorted((a, b) => a - b);

      expect(amounts).toEqual(sort === 'PRICE_LOW_FIRST' ? lowFirst : lowFirst.toReversed());
    });

    test('shows the newest first', async () => {
      expect((await find({ sort: 'NEWEST' }))[0]?.sku).toBe(exampleProducts.at(-1)?.sku);
    });

    test('keeps both price limits', async () => {
      const amounts = (await find({ minPrice: 24, maxPrice: 29 })).map(({ price }) => price.amount);

      expect(Math.min(...amounts)).toBe(24);
      expect(Math.max(...amounts)).toBe(29);
    });

    test.each([
      // It says "lamp" in the description too.
      ['lamp', 'Paper Lampshade'],
      ['lamps', 'Paper Lampshade'],
      ['des la', 'Desk Lamp with Warm Dimmer'],
      ['KITE', 'Kite with Long Tail'],
      ['blocks & !', 'Building Blocks, 50 Pieces'],
    ])('finds "%s"', async (q, expected) => {
      expect(namesOf(await find({ q }))[0]).toBe(expected);
    });

    test('finds nothing without an error', async () => {
      expect(await shop.products({ q: 'xylophonist' })).toMatchObject({ items: [], totalItems: 0 });
    });

    test('shows everything if the search has no word', async () => {
      expect(await find({ q: '&!' })).toHaveLength(exampleProducts.length);
    });

    test('shows one product', async () => {
      const mug = await productWith('HOME-001');

      expect(await shop.product(mug.id)).toEqual(mug);
    });

    test('leaves out what it does not know', async () => {
      const mug = await productWith('HOME-001');

      expect(await shop.productsForCart([UNKNOWN_ID, mug.id])).toEqual([mug]);
    });

    test('names the categories', async () => {
      const slugs = (await shop.categories('all')).map(({ slug }) => slug);

      expect(slugs).toEqual(expect.arrayContaining(['books', 'electronics', 'home', 'toys']));
    });

    test('tells what is there, but not how much', async () => {
      const products = await Promise.all(['HOME-001', 'BOOK-004', 'BOOK-014'].map(productWith));
      const ids = products.map(({ id }) => id);
      const answers = await shop.availability([...ids, UNKNOWN_ID]);
      const availabilityOf = (id: string | undefined) =>
        answers.find(({ productId }) => productId === id)?.availability;

      expect([...ids, UNKNOWN_ID].map(availabilityOf)).toEqual(['IN_STOCK', 'LOW', 'OUT', 'OUT']);
    });

    test.each([
      ['an unknown product', () => shop.product(UNKNOWN_ID), 'PRODUCT_NOT_FOUND', 404],
      ['an id that is none', () => shop.product('abc'), 'BAD_REQUEST', 400],
      ['an unknown category', () => shop.products({ category: 'x' }), 'UNKNOWN_CATEGORY', 400],
      ['a page that is too large', () => shop.products({ size: 101 }), 'VALIDATION_FAILED', 400],
      ['a cart without login', () => shop.cart(''), 'NOT_LOGGED_IN', 401],
    ])('refuses %s', async (_, ask, code, status) => {
      await expect(ask()).rejects.toMatchObject({ code, status });
    });

    test('names the wrong field', async () => {
      const failure = await failureOf(shop.products({ size: 101 }));

      expect(failure.fields.map(({ field }) => field)).toEqual(['size']);
    });
  });

  describe(`${name}: cart and orders`, () => {
    let token: string;
    let mug: ProductResponse;
    let puppets: ProductResponse;

    beforeAll(async () => {
      [token, mug, puppets] = await Promise.all([
        logIn(),
        productWith('HOME-001'),
        productWith('TOYS-014'),
      ]);
      await shop.emptyCart(token);
    });

    const place = (order: Partial<PlaceOrderRequest> = {}, key: string = crypto.randomUUID()) =>
      shop.placeOrder(token, key, {
        expectedTotal: mug.price,
        paymentMethod: GOOD_CARD,
        deliveryAddress: ADDRESS,
        ...order,
      });

    const decisionOf = async (id: string) => {
      const { status, cancelReason } = await shop.order(token, id);
      return cancelReason ? `${status} ${cancelReason}` : status;
    };

    test('starts empty and refuses to order nothing', async () => {
      expect(await shop.cart(token)).toEqual({ items: [], totals: [], pricesAvailable: true });
      await expect(place()).rejects.toMatchObject({ code: 'CART_EMPTY', status: 409 });
    });

    test('changes the quantity and calculates the total', async () => {
      await shop.setQuantity(token, mug.id, 1);
      await shop.setQuantity(token, mug.id, 3);
      const cart = await shop.cart(token);

      expect(cart.items).toMatchObject([{ productId: mug.id, quantity: 3, name: mug.name }]);
      expect(cart.totals).toEqual([{ amount: mug.price.amount * 3, currency: 'USD' }]);
    });

    test('refuses a wrong quantity and an unknown product', async () => {
      const failure = await failureOf(shop.setQuantity(token, mug.id, 100));

      expect(failure).toMatchObject({ code: 'VALIDATION_FAILED', status: 400 });
      expect(failure.fields.map(({ field }) => field)).toEqual(['quantity']);
      await expect(shop.setQuantity(token, UNKNOWN_ID, 1)).rejects.toMatchObject({
        code: 'PRODUCT_NOT_FOUND',
      });
    });

    test('never charges more than the customer saw', async () => {
      await expect(place()).rejects.toMatchObject({ code: 'PRICE_CHANGED', status: 409 });
    });

    test('names the wrong part of an address', async () => {
      await shop.setQuantity(token, mug.id, 1);
      const deliveryAddress = { ...ADDRESS, recipient: ' ', country: 'India' };
      const failure = await failureOf(place({ deliveryAddress }));

      expect(failure.code).toBe('VALIDATION_FAILED');
      expect(failure.fields.map(({ field }) => field).toSorted()).toEqual([
        'deliveryAddress.country',
        'deliveryAddress.recipient',
      ]);
    });

    test('makes one order from one key, and empties the cart when it is paid', async () => {
      const key = crypto.randomUUID();
      const first = await place({}, key);
      const second = await place({}, key);

      expect(first).toMatchObject({ status: 'PENDING', total: mug.price });
      expect(first.deliveryAddress).toMatchObject(ADDRESS);
      expect(second.id).toBe(first.id);
      await expect(place({ paymentMethod: REFUSED_CARD }, key)).rejects.toMatchObject({
        code: 'IDEMPOTENCY_KEY_REUSED',
      });
      await expect.poll(() => decisionOf(first.id), DECIDED).toBe('CONFIRMED');
      await expect.poll(async () => (await shop.cart(token)).items, DECIDED).toEqual([]);
      expect((await shop.orders(token, 0)).items[0]?.id).toBe(first.id);
    });

    test('keeps the cart if the card is refused', async () => {
      await shop.setQuantity(token, mug.id, 1);
      const { id } = await place({ paymentMethod: REFUSED_CARD });

      await expect.poll(() => decisionOf(id), DECIDED).toBe('CANCELLED PAYMENT_REFUSED');
      expect((await shop.cart(token)).items).toHaveLength(1);
    });

    test('cancels an order for something that is sold out', async () => {
      await shop.emptyCart(token);
      await shop.setQuantity(token, puppets.id, 1);
      const { id } = await place({ expectedTotal: puppets.price });

      await expect.poll(() => decisionOf(id), DECIDED).toBe('CANCELLED OUT_OF_STOCK');
      await shop.emptyCart(token);
    });

    test('does not know the order of somebody else', async () => {
      await expect(shop.order(token, UNKNOWN_ID)).rejects.toMatchObject({
        code: 'ORDER_NOT_FOUND',
        status: 404,
      });
    });
  });
}

async function failureOf(answer: Promise<unknown>): Promise<ApiFailure> {
  const error = await answer.then(
    () => undefined,
    (reason: unknown) => reason,
  );
  if (error instanceof ApiFailure) {
    return error;
  }
  throw new Error('The backend should have refused this', { cause: error });
}
