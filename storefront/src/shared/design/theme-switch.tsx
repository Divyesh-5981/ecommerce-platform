import { Monitor, Moon, Sun } from 'lucide-react';

import { cn } from '@/shared/ui/cn';

import type { Theme } from './theme';
import { chooseTheme } from './theme-actions';

const CHOICES = [
  { value: 'light', label: 'Light', Icon: Sun },
  { value: 'dark', label: 'Dark', Icon: Moon },
  { value: 'device', label: 'Like my device', Icon: Monitor },
] as const;

export function ThemeSwitch({ current }: { current: Theme | undefined }) {
  return (
    <form
      action={chooseTheme}
      aria-label="Colors"
      className="border-line inline-flex rounded-md border p-1"
    >
      {CHOICES.map(({ value, label, Icon }) => {
        const chosen = (current ?? 'device') === value;
        return (
          <button
            key={value}
            name="theme"
            value={value}
            aria-pressed={chosen}
            className={cn(
              'inline-flex size-11 items-center justify-center rounded-sm text-muted transition-colors duration-(--duration-feedback) hover:text-ink',
              chosen && 'bg-ink text-page hover:text-page',
            )}
          >
            <Icon aria-hidden className="size-5" />
            <span className="sr-only">{label}</span>
          </button>
        );
      })}
    </form>
  );
}
