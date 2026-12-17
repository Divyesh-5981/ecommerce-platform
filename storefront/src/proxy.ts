import { type NextRequest, NextResponse } from 'next/server';

import { contentSecurityPolicy } from './shared/config/security-headers';

/** Only adds the policy. Never check a permission here, because a request can get around this file. */
export function proxy(request: NextRequest): NextResponse {
  const policy = contentSecurityPolicy({
    nonce: btoa(crypto.randomUUID()),
    isDevelopment: process.env.NODE_ENV === 'development',
  });

  // Next.js reads the nonce from the request and puts it on its own scripts.
  const headers = new Headers(request.headers);
  headers.set('Content-Security-Policy', policy);

  const response = NextResponse.next({ request: { headers } });
  response.headers.set('Content-Security-Policy', policy);
  return response;
}

export const config = {
  matcher: [{ source: '/((?!_next/static|_next/image|favicon.ico).*)' }],
};
