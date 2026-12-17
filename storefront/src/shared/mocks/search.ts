import type { PretendProduct } from './products';

/** A small copy of the search in Postgres: all words must fit, and each may go on. */
export function search(
  products: readonly PretendProduct[],
  text: string,
): readonly PretendProduct[] {
  const words = wordsOf(text);
  return products
    .map((product) => ({ product, rank: rankOf(product, words) }))
    .filter(({ rank }) => rank > 0)
    .toSorted((a, b) => b.rank - a.rank || (a.product.id < b.product.id ? -1 : 1))
    .map(({ product }) => product);
}

/** Without a single word, there is nothing to look for. */
export function hasWords(text: string | undefined): text is string {
  return text !== undefined && wordsOf(text).length > 0;
}

function rankOf({ name, description }: PretendProduct, words: readonly string[]): number {
  const inName = wordsOf(name);
  const inDescription = wordsOf(description);
  const ranks = words.map((word) => {
    const starts = (other: string) => other.startsWith(word);
    return 10 * Number(inName.some(starts)) + Number(inDescription.some(starts));
  });
  return ranks.every(Boolean) ? ranks.reduce((sum, rank) => sum + rank, 0) : 0;
}

function wordsOf(text: string): string[] {
  return text
    .toLowerCase()
    .split(/[^\p{L}\p{N}]+/u)
    .filter(Boolean)
    .map((word) => (word.length > 3 ? word.replace(/s$/, '') : word));
}
