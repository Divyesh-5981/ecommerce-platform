import 'server-only';
import { cookies } from 'next/headers';
import { z } from 'zod';

export const THEME_COOKIE = 'theme';

export const Theme = z.enum(['light', 'dark']);
export type Theme = z.infer<typeof Theme>;

/** Nothing means: follow the device. */
export async function chosenTheme(): Promise<Theme | undefined> {
  return Theme.safeParse((await cookies()).get(THEME_COOKIE)?.value).data;
}
