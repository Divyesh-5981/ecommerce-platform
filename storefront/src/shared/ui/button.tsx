import { Button as ButtonPrimitive } from '@base-ui/react/button';
import { cva, type VariantProps } from 'class-variance-authority';

import { cn } from './cn';

/** At least 44 pixels high, so a thumb hits it. Pressing shrinks it a little: it worked. */
export const buttonVariants = cva(
  'inline-flex shrink-0 cursor-pointer items-center justify-center gap-2 rounded-md font-medium whitespace-nowrap transition-[background-color,color,scale] duration-(--duration-feedback) select-none active:scale-97 disabled:pointer-events-none disabled:opacity-50 motion-reduce:active:scale-100 [&_svg]:size-5 [&_svg]:shrink-0',
  {
    variants: {
      variant: {
        primary: 'bg-action text-on-action hover:bg-action/88',
        secondary: 'border border-line bg-surface text-ink hover:bg-page',
        quiet: 'text-ink hover:bg-ink/6',
        link: 'text-action underline-offset-4 hover:underline',
      },
      size: {
        normal: 'h-11 px-4',
        small: 'h-9 px-3 text-sm',
        icon: 'size-11',
      },
    },
    defaultVariants: { variant: 'primary', size: 'normal' },
  },
);

export function Button({
  className,
  variant,
  size,
  ...props
}: ButtonPrimitive.Props & VariantProps<typeof buttonVariants>) {
  return (
    <ButtonPrimitive className={cn(buttonVariants({ variant, size }), className)} {...props} />
  );
}
