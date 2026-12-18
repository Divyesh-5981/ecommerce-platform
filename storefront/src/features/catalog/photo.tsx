import { BookOpen, Headphones, Lamp, Package, ToyBrick } from 'lucide-react';

import { cn } from '@/shared/ui/cn';

const ICONS: Record<string, typeof Package> = {
  books: BookOpen,
  electronics: Headphones,
  home: Lamp,
  toys: ToyBrick,
};

/** Holds the place of the photo, with a fixed shape, so the page does not jump when it loads. */
export function Photo({ category, className }: { category: string; className?: string }) {
  const Icon = ICONS[category] ?? Package;
  return (
    <div
      className={cn(
        'flex aspect-[4/5] items-center justify-center rounded-md bg-surface text-line',
        className,
      )}
    >
      <Icon aria-hidden className="size-1/4" strokeWidth={1.25} />
    </div>
  );
}
