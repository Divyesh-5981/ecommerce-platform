import 'server-only';
import { headers } from 'next/headers';

/**
 * Vercel writes this header itself, and a proxy in front cannot replace it, unlike
 * x-forwarded-for. Anywhere else there is no trustworthy address, so the gateway counts the
 * storefront itself. See decision 0025.
 */
const CLIENT_ADDRESS = 'x-vercel-forwarded-for';

export function addressFrom(sent: Headers): string | undefined {
  return sent.get(CLIENT_ADDRESS)?.split(',')[0]?.trim() || undefined;
}

export async function guestAddress(): Promise<string | undefined> {
  return addressFrom(await headers());
}
