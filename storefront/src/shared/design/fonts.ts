import { Bricolage_Grotesque, Hanken_Grotesk } from 'next/font/google';

// Next.js downloads them while building and serves them from our own address.
export const headingFont = Bricolage_Grotesque({
  subsets: ['latin'],
  variable: '--font-bricolage',
});
export const textFont = Hanken_Grotesk({ subsets: ['latin'], variable: '--font-hanken' });
