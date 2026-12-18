import Link from 'next/link';
import type { ReactNode } from 'react';

/** The frame for "not found" and "something broke": what happened, and a way on. */
export function ProblemPage({ title, children }: { title: string; children: ReactNode }) {
  return (
    <main className="mx-auto flex max-w-xl flex-col items-start gap-4 px-4 py-16 sm:px-8">
      <h1 className="text-4xl font-bold">{title}</h1>
      <div className="text-muted flex flex-col gap-3 text-lg">{children}</div>
      <Link href="/" className="text-action underline-offset-4 hover:underline">
        Back to the shop
      </Link>
    </main>
  );
}
