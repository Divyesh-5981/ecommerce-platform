'use client';

import { buttonVariants } from '@/shared/ui/button-style';
import { ProblemPage } from '@/shared/ui/problem-page';

/** React needs a client component to catch errors. Without JavaScript the link home still works. */
export default function ShopError({
  error,
  reset,
}: {
  error: Error & { digest?: string };
  reset: () => void;
}) {
  return (
    <ProblemPage title="Something went wrong">
      <p>This part of the shop did not load. Your cart is safe.</p>
      {error.digest && <p className="text-sm">Reference: {error.digest}</p>}
      <button type="button" onClick={reset} className={`${buttonVariants()} self-start`}>
        Try again
      </button>
    </ProblemPage>
  );
}
