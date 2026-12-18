import { Search } from 'lucide-react';

/** A form that sends GET to /search. It works before any JavaScript has loaded. */
export function SearchBox({ value }: { value?: string | undefined }) {
  return (
    <search className="w-full max-w-md">
      <form action="/search" className="relative">
        <label htmlFor="search" className="sr-only">
          Search the shop
        </label>
        <input
          id="search"
          name="q"
          type="search"
          maxLength={100}
          defaultValue={value}
          placeholder="Search the shop"
          className="border-line bg-surface placeholder:text-muted h-11 w-full rounded-md border pr-12 pl-3 text-base"
        />
        <button
          type="submit"
          className="text-muted hover:text-ink absolute inset-y-0 right-0 inline-flex w-11 items-center justify-center"
        >
          <Search aria-hidden className="size-5" />
          <span className="sr-only">Search</span>
        </button>
      </form>
    </search>
  );
}
