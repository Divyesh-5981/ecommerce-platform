'use client';

import { ShoppingBag } from 'lucide-react';
import { useState } from 'react';

import { Button } from '@/shared/ui/button';
import { Sheet, SheetContent, SheetDescription, SheetTitle, SheetTrigger } from '@/shared/ui/sheet';

import { Section } from './section';

export function Motion() {
  const [count, setCount] = useState(0);

  return (
    <Section title="Motion">
      <p className="text-muted max-w-prose">
        Each movement answers a question. With reduced motion in your settings, things only fade.
      </p>
      <div className="flex flex-wrap items-center gap-6">
        <Button onClick={() => setCount((before) => before + 1)}>Put one in the cart</Button>
        <span className="relative inline-flex size-11 items-center justify-center">
          <ShoppingBag aria-hidden className="size-6" />
          {/* A new key starts the animation again: "it worked". */}
          <span
            key={count}
            aria-live="polite"
            className="animate-swing bg-tag text-on-tag absolute -top-1 -right-1 min-w-6 origin-top px-1 text-center text-sm font-semibold tabular-nums"
          >
            {count}
            <span className="sr-only"> in the cart</span>
          </span>
        </span>
        <Sheet>
          <SheetTrigger render={<Button variant="secondary" />}>Open the cart</SheetTrigger>
          <SheetContent>
            <SheetTitle>Your cart</SheetTitle>
            <SheetDescription>It slides in from the side, and Escape closes it.</SheetDescription>
          </SheetContent>
        </Sheet>
      </div>
    </Section>
  );
}
