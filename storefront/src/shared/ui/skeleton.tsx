import { cn } from './cn';

/** Holds the place of something that is loading, so nothing jumps when it arrives. */
export function Skeleton({ className, ...props }: React.ComponentProps<'div'>) {
  return (
    <div aria-hidden className={cn('animate-pulse rounded-md bg-ink/10', className)} {...props} />
  );
}
