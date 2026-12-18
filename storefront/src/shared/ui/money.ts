export interface Money {
  readonly amount: number;
  readonly currency: string;
}

/**
 * Only formats. The storefront never calculates with money, because Java has the exact numbers.
 * The currency says how many decimals: none for yen, three for the Kuwaiti dinar.
 */
export function formatMoney({ amount, currency }: Money, locale = 'en-US'): string {
  return new Intl.NumberFormat(locale, { style: 'currency', currency }).format(amount);
}
