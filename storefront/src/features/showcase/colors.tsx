import { cn } from '@/shared/ui/cn';

import { Section } from './section';

const COLORS = [
  { name: 'Page', use: 'Background', swatch: 'bg-page' },
  { name: 'Surface', use: 'Cards, drawer', swatch: 'bg-surface' },
  { name: 'Ink', use: 'Text', swatch: 'bg-ink' },
  { name: 'Muted', use: 'Second text', swatch: 'bg-muted' },
  { name: 'Line', use: 'Borders of controls', swatch: 'bg-line' },
  { name: 'Action', use: 'Buttons, links, focus', swatch: 'bg-action' },
  { name: 'Tag', use: 'Prices, the number at the cart', swatch: 'bg-tag' },
  { name: 'Good', use: 'Success, with an icon', swatch: 'bg-good' },
  { name: 'Bad', use: 'Errors, with an icon', swatch: 'bg-bad' },
];

export function Colors() {
  return (
    <Section title="Colors">
      <ul className="grid grid-cols-[repeat(auto-fill,minmax(9rem,1fr))] gap-3">
        {COLORS.map(({ name, use, swatch }) => (
          <li key={name} className="border-line/40 bg-surface overflow-hidden rounded-md border">
            <div className={cn('h-16 border-b border-line/40', swatch)} />
            <p className="px-3 pt-2 font-medium">{name}</p>
            <p className="text-muted px-3 pb-3 text-sm">{use}</p>
          </li>
        ))}
      </ul>
    </Section>
  );
}
