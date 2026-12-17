/** The same for every answer. The content security policy is not here, because it needs a nonce. */
export const staticSecurityHeaders = [
  { key: 'Strict-Transport-Security', value: 'max-age=63072000; includeSubDomains' },
  { key: 'X-Content-Type-Options', value: 'nosniff' },
  { key: 'Referrer-Policy', value: 'strict-origin-when-cross-origin' },
  { key: 'Permissions-Policy', value: 'camera=(), microphone=(), geolocation=(), payment=()' },
  { key: 'Cross-Origin-Opener-Policy', value: 'same-origin' },
];

interface PolicyOptions {
  nonce: string;
  isDevelopment: boolean;
}

export function contentSecurityPolicy({ nonce, isDevelopment }: PolicyOptions): string {
  // React needs eval for its error messages in development, and the dev server has no HTTPS.
  const scriptExtras = isDevelopment ? " 'unsafe-eval'" : '';
  const directives = [
    "default-src 'self'",
    `script-src 'self' 'nonce-${nonce}' 'strict-dynamic'${scriptExtras}`,
    `style-src 'self' 'nonce-${nonce}'`,
    // Animations write positions into style attributes. An attribute cannot load or run anything.
    "style-src-attr 'unsafe-inline'",
    "img-src 'self' data: blob:",
    "font-src 'self'",
    "connect-src 'self'",
    "object-src 'none'",
    "base-uri 'self'",
    "form-action 'self'",
    "frame-ancestors 'none'",
  ];
  return directives.join('; ');
}
