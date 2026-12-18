import { Field as FieldPrimitive } from '@base-ui/react/field';
import { CircleAlert } from 'lucide-react';

import { cn } from './cn';

/** Base UI connects label, hint and error to the input, so a screen reader reads all of them. */
export function Field({ className, ...props }: FieldPrimitive.Root.Props) {
  return <FieldPrimitive.Root className={cn('flex flex-col gap-1.5', className)} {...props} />;
}

export function FieldLabel({ className, ...props }: FieldPrimitive.Label.Props) {
  return <FieldPrimitive.Label className={cn('text-sm font-medium', className)} {...props} />;
}

/** 16 pixels of text, because a phone zooms in on anything smaller. */
export function FieldInput({ className, ...props }: FieldPrimitive.Control.Props) {
  return (
    <FieldPrimitive.Control
      className={cn(
        'h-11 w-full min-w-0 rounded-md border border-line bg-surface px-3 text-base placeholder:text-muted data-invalid:border-bad data-invalid:border-2',
        className,
      )}
      {...props}
    />
  );
}

export function FieldHint({ className, ...props }: FieldPrimitive.Description.Props) {
  return <FieldPrimitive.Description className={cn('text-sm text-muted', className)} {...props} />;
}

/** Red alone says nothing to many people, so an icon and a word come with it. */
export function FieldError({ className, children, ...props }: FieldPrimitive.Error.Props) {
  return (
    <FieldPrimitive.Error
      className={cn('flex items-start gap-1.5 text-sm text-bad', className)}
      {...props}
    >
      <CircleAlert aria-hidden className="mt-0.5 size-4 shrink-0" />
      <span>{children}</span>
    </FieldPrimitive.Error>
  );
}
