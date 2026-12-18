import type { ReactNode } from 'react';

export function Section({ title, children }: { title: string; children: ReactNode }) {
  return (
    <section aria-labelledby={idOf(title)} className="flex flex-col gap-4">
      <h2 id={idOf(title)} className="text-2xl font-semibold">
        {title}
      </h2>
      {children}
    </section>
  );
}

function idOf(title: string): string {
  return title.toLowerCase().replaceAll(/\W+/g, '-');
}
