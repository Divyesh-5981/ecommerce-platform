import type { OrderResponse, PlaceOrderRequest } from '@/shared/api/generated/order';

import { problem } from './answers';

type Outcome = 'CONFIRMED' | NonNullable<OrderResponse['cancelReason']>;

export interface PretendOrder {
  readonly id: string;
  readonly key: string;
  readonly request: PlaceOrderRequest;
  readonly items: OrderResponse['items'];
  readonly total: OrderResponse['total'];
  readonly placedAt: number;
  readonly outcome: Outcome;
  leftTheCart: boolean;
}

export interface PretendCustomer {
  readonly cart: Map<string, number>;
  readonly orders: PretendOrder[];
}

/** Every token is a customer of its own. Nobody checks a password here. */
export function createCustomers() {
  const customers = new Map<string, PretendCustomer>();

  return (request: Request): PretendCustomer => {
    const token = /^Bearer (.+)$/.exec(request.headers.get('authorization') ?? '')?.[1];
    if (token === undefined) {
      throw problem(401, 'NOT_LOGGED_IN', 'Log in first. The token is missing or not valid');
    }
    const customer = customers.get(token) ?? { cart: new Map<string, number>(), orders: [] };
    customers.set(token, customer);
    return customer;
  };
}

export type FindCustomer = ReturnType<typeof createCustomers>;
