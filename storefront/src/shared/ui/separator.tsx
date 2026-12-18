import { Separator as SeparatorPrimitive } from '@base-ui/react/separator';

import { cn } from './cn';

export function Separator({ className, ...props }: SeparatorPrimitive.Props) {
  return (
    <SeparatorPrimitive
      className={cn('shrink-0 bg-line/40 data-horizontal:h-px data-vertical:w-px', className)}
      {...props}
    />
  );
}
