'use server';

import { cookies } from 'next/headers';

import { Theme, THEME_COOKIE } from './theme';

const ONE_YEAR_SECONDS = 365 * 24 * 60 * 60;

/** A form calls it, so it also works before the JavaScript has loaded. */
export async function chooseTheme(form: FormData): Promise<void> {
  const choice = Theme.safeParse(form.get('theme'));
  const jar = await cookies();
  if (choice.success) {
    jar.set(THEME_COOKIE, choice.data, {
      maxAge: ONE_YEAR_SECONDS,
      httpOnly: true,
      sameSite: 'lax',
      secure: process.env.NODE_ENV === 'production',
    });
  } else {
    jar.delete(THEME_COOKIE);
  }
}
