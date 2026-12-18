import type { Metadata } from 'next';
import { connection } from 'next/server';
import type { ReactNode } from 'react';

import { settings } from '@/shared/config/settings';
import { headingFont, textFont } from '@/shared/design/fonts';
import { chosenTheme } from '@/shared/design/theme';

import '@/shared/design/globals.css';

export const metadata: Metadata = {
  metadataBase: new URL(settings.SITE_URL),
  title: { default: 'Oddment', template: '%s | Oddment' },
  description: 'A small shop for well-made books, electronics, toys and things for the home.',
};

export default async function RootLayout({ children }: { children: ReactNode }) {
  // A page that is built in advance cannot carry the nonce of a request. See decision 0023.
  await connection();
  // The server knows the choice, so the page never flashes in the wrong colors.
  const theme = await chosenTheme();

  return (
    <html lang="en" data-theme={theme} className={`${headingFont.variable} ${textFont.variable}`}>
      <body>{children}</body>
    </html>
  );
}
