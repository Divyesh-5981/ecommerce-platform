'use client';

import { RadioGroup, RadioGroupItem } from '@/shared/ui/radio-group';

const CARDS = [
  { value: 'pm_card_visa', label: 'Test card that works' },
  { value: 'pm_card_visa_chargeDeclined', label: 'Test card that the bank refuses' },
];

export function PaymentChoice() {
  return (
    <div className="flex flex-col gap-2">
      <p id="payment-label" className="text-sm font-medium">
        Payment
      </p>
      <RadioGroup aria-labelledby="payment-label" name="payment" defaultValue={CARDS[0]?.value}>
        {CARDS.map(({ value, label }) => (
          <label key={value} className="flex min-h-11 cursor-pointer items-center gap-3">
            <RadioGroupItem value={value} />
            {label}
          </label>
        ))}
      </RadioGroup>
    </div>
  );
}
