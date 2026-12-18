'use client';

import { Dialog as SheetPrimitive } from '@base-ui/react/dialog';
import { X } from 'lucide-react';

import { Button } from './button';
import { cn } from './cn';

/** A panel from the side, for the cart. Focus stays inside until it closes, then goes back. */
export const Sheet = SheetPrimitive.Root;
export const SheetTrigger = SheetPrimitive.Trigger;
export const SheetClose = SheetPrimitive.Close;

export function SheetContent({ className, children, ...props }: SheetPrimitive.Popup.Props) {
  return (
    <SheetPrimitive.Portal>
      <SheetPrimitive.Backdrop className="fade bg-ink/30 fixed inset-0 z-40" />
      <SheetPrimitive.Popup
        className={cn(
          'slide-from-end fixed inset-y-0 right-0 z-50 flex w-full max-w-sm flex-col gap-4 bg-surface p-5 shadow-xl',
          className,
        )}
        {...props}
      >
        {children}
        <SheetPrimitive.Close
          render={<Button variant="quiet" size="icon" className="absolute top-3 right-3" />}
        >
          <X aria-hidden />
          <span className="sr-only">Close</span>
        </SheetPrimitive.Close>
      </SheetPrimitive.Popup>
    </SheetPrimitive.Portal>
  );
}

export function SheetTitle({ className, ...props }: SheetPrimitive.Title.Props) {
  return (
    <SheetPrimitive.Title className={cn('pr-12 text-xl font-semibold', className)} {...props} />
  );
}

export function SheetDescription({ className, ...props }: SheetPrimitive.Description.Props) {
  return <SheetPrimitive.Description className={cn('text-muted', className)} {...props} />;
}
