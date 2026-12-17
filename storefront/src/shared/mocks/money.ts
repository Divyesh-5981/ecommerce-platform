interface Money {
  readonly amount: number;
  readonly currency: string;
}

/** Counts in cents, because 0.1 + 0.2 is not 0.3 in JavaScript. Only the pretend API calculates. */
export function times({ amount, currency }: Money, quantity: number): Money {
  return { amount: (Math.round(amount * 100) * quantity) / 100, currency };
}

export function add(amounts: readonly Money[]): Money {
  const cents = amounts.reduce((sum, { amount }) => sum + Math.round(amount * 100), 0);
  return { amount: cents / 100, currency: amounts[0]?.currency ?? 'USD' };
}
