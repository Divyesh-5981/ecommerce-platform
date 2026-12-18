import { CircleAlert, CircleCheck, Info } from 'lucide-react';

import { cn } from './cn';

const TONES = {
  good: { Icon: CircleCheck, className: 'border-good text-good' },
  bad: { Icon: CircleAlert, className: 'border-bad text-bad' },
  neutral: { Icon: Info, className: 'border-line text-ink' },
};

/** A state is never told by color alone: there is always an icon and a sentence. */
export function Notice({
  tone,
  children,
  className,
  ...props
}: { tone: keyof typeof TONES } & React.ComponentProps<'div'>) {
  const { Icon, className: toneClass } = TONES[tone];
  return (
    <div
      className={cn(
        'flex items-start gap-3 rounded-md border-l-4 bg-surface p-4',
        toneClass,
        className,
      )}
      {...props}
    >
      <Icon aria-hidden className="mt-0.5 size-5 shrink-0" />
      <div className="text-ink">{children}</div>
    </div>
  );
}
