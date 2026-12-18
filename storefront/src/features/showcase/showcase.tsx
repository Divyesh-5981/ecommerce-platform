import type { Theme } from '@/shared/design/theme';
import { ThemeSwitch } from '@/shared/design/theme-switch';
import { Separator } from '@/shared/ui/separator';

import { Colors } from './colors';
import { Controls } from './controls';
import { Motion } from './motion';
import { Type } from './type';

/** Every part of the design on one page, to check it in light, dark, on a phone and by keyboard. */
export function Showcase({ theme }: { theme: Theme | undefined }) {
  return (
    <main className="mx-auto flex max-w-5xl flex-col gap-10 px-4 py-8 sm:px-8">
      <header className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-4xl font-bold">Oddment design</h1>
          <p className="text-muted">The parts that every page is made of.</p>
        </div>
        <ThemeSwitch current={theme} />
      </header>
      <Separator />
      <Colors />
      <Type />
      <Controls />
      <Motion />
    </main>
  );
}
