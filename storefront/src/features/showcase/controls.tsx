import { ShoppingBag } from 'lucide-react';

import { Button } from '@/shared/ui/button';
import { Field, FieldError, FieldHint, FieldInput, FieldLabel } from '@/shared/ui/field';
import { Notice } from '@/shared/ui/notice';
import { Skeleton } from '@/shared/ui/skeleton';

import { PaymentChoice } from './payment-choice';
import { Section } from './section';

export function Controls() {
  return (
    <>
      <Section title="Buttons">
        <div className="flex flex-wrap items-center gap-3">
          <Button>
            <ShoppingBag aria-hidden /> Add to cart
          </Button>
          <Button variant="secondary">Keep shopping</Button>
          <Button variant="quiet">Remove</Button>
          <Button variant="link">See all books</Button>
          <Button disabled>Sold out</Button>
          <Button size="small">Small</Button>
        </div>
      </Section>

      <Section title="Forms">
        <div className="grid max-w-md gap-5">
          <Field>
            <FieldLabel>Recipient</FieldLabel>
            <FieldInput name="recipient" autoComplete="name" />
            <FieldHint>The name on the parcel.</FieldHint>
          </Field>
          <Field invalid>
            <FieldLabel>Country</FieldLabel>
            <FieldInput name="country" defaultValue="India" />
            <FieldError match>Use a country code, such as IN.</FieldError>
          </Field>
          <PaymentChoice />
        </div>
      </Section>

      <Section title="Messages">
        <div className="grid max-w-xl gap-3">
          <Notice tone="good">Your order is confirmed.</Notice>
          <Notice tone="bad">The card was refused. Your items are back on the shelf.</Notice>
          <Notice tone="neutral">Prices are missing for a moment. Your cart is safe.</Notice>
        </div>
      </Section>

      <Section title="Loading">
        <output className="flex max-w-sm gap-4">
          <span className="sr-only">Loading a product</span>
          <Skeleton className="size-24 shrink-0" />
          <div className="flex flex-1 flex-col gap-2 pt-1">
            <Skeleton className="h-5 w-4/5" />
            <Skeleton className="h-5 w-2/5" />
          </div>
        </output>
      </Section>
    </>
  );
}
