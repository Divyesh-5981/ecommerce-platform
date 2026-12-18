import { cookies } from 'next/headers';

import type { Settings } from '@/shared/config/settings-schema';

import { type Client, createClient, type Send } from './client';

/** Only here do we choose between the real backend and the pretend one. */
export function connect(settings: Settings): Client {
  return settings.API === 'real'
    ? createClient({
        send: (request) => fetch(request),
        url: settings.API_URL,
        gatewayKey: settings.STOREFRONT_GATEWAY_KEY,
      })
    : createClient({ send: pretend(), url: 'http://pretend.invalid', gatewayKey: 'pretend' });
}

/** Loaded on the first request, so a server with the real backend never loads it. */
function pretend(): Send {
  let api: Promise<(request: Request, situation?: string) => Promise<Response>> | undefined;
  return async (request) => {
    api ??= import('@/shared/mocks/pretend-api').then(({ createPretendApi }) => createPretendApi());
    return (await api)(request, await situationCookie());
  };
}

async function situationCookie(): Promise<string | undefined> {
  try {
    return (await cookies()).get('pretend-situation')?.value;
  } catch {
    // Outside a request, such as in a unit test, there are no cookies.
    return undefined;
  }
}
