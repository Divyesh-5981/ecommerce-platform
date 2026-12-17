import type { Metadata } from 'next';
import { connection } from 'next/server';
import type { ReactNode } from 'react';

import { settings } from '@/shared/config/settings';

import '@/shared/design/globals.css';

export const metadata: Metadata = {
  metadataBase: new URL(settings.SITE_URL),
  title: { default: 'Oddment', template: '%s | Oddment' },
  description: 'A small shop for well-made books, electronics, toys and things for the home.',
};

export default async function RootLayout({ children }: { children: ReactNode }) {
  // A page that is built in advance cannot carry the nonce of a request. See decision 0023.
  await connection();

  return (
    <html lang="en">
      <body>{children}</body>
    </html>
  );
}
