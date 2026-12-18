'use client';

import { Radio as RadioPrimitive } from '@base-ui/react/radio';
import { RadioGroup as RadioGroupPrimitive } from '@base-ui/react/radio-group';

import { cn } from './cn';

export function RadioGroup({ className, ...props }: RadioGroupPrimitive.Props) {
  return <RadioGroupPrimitive className={cn('grid gap-2', className)} {...props} />;
}

/** Put it in a label with its text, so that the whole line can be clicked. */
export function RadioGroupItem({ className, ...props }: RadioPrimitive.Root.Props) {
  return (
    <RadioPrimitive.Root
      className={cn(
        'flex size-5 shrink-0 items-center justify-center rounded-full border border-line bg-surface data-checked:border-action data-checked:bg-action data-disabled:opacity-50',
        className,
      )}
      {...props}
    >
      <RadioPrimitive.Indicator className="bg-on-action size-2 rounded-full" />
    </RadioPrimitive.Root>
  );
}
