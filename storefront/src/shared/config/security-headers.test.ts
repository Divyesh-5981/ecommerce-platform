import { expect, test } from 'vitest';

import { contentSecurityPolicy } from './security-headers';

test('only scripts with the nonce of this request may run', () => {
  const policy = contentSecurityPolicy({ nonce: 'abc', isDevelopment: false });

  expect(policy).toContain("script-src 'self' 'nonce-abc' 'strict-dynamic';");
  expect(policy).not.toContain('unsafe-eval');
});

test('development may use eval, because React needs it for its messages', () => {
  expect(contentSecurityPolicy({ nonce: 'abc', isDevelopment: true })).toContain("'unsafe-eval'");
});
