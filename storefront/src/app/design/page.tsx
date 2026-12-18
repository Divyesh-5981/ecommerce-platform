import type { Metadata } from 'next';

import { Showcase } from '@/features/showcase';
import { chosenTheme } from '@/shared/design/theme';

export const metadata: Metadata = { title: 'Design', robots: { index: false } };

export default async function DesignPage() {
  return <Showcase theme={await chosenTheme()} />;
}
