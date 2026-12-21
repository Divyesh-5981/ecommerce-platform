import { BookOpen, Headphones, Lamp, Package, ToyBrick } from 'lucide-react';

import { cn } from '@/shared/ui/cn';

const ICONS: Record<string, typeof Package> = {
  books: BookOpen,
  electronics: Headphones,
  home: Lamp,
  toys: ToyBrick,
};

export const FRAME = 'aspect-[4/5] overflow-hidden rounded-md bg-surface';

/** A drawing of the category, for products without a photo and for the category tiles. */
export function Placeholder({
  category,
  className,
}: {
  category: string;
  className?: string | undefined;
}) {
  const Icon = ICONS[category] ?? Package;
  return (
    <div className={cn(FRAME, 'flex items-center justify-center text-line', className)}>
      <Icon aria-hidden className="size-1/4" strokeWidth={1.25} />
    </div>
  );
}
