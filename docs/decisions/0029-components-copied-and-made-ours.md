# 0029. Components are copied in and made ours

**Status:** Accepted, 18 December 2026

**Chosen:** shadcn/ui copies the code of each component into `src/shared/ui`. We then rewrite it on our own tokens. Base UI underneath does the hard part: focus, keyboard and screen readers.

**What we changed after copying:**

- **Our colors only.** The design file switches off all Tailwind colors (`--color-*: initial`). A class such as `bg-blue-500` does not exist, so nobody can pick a color outside the design.
- **Bigger targets.** Buttons and fields are 44 pixels high, and text in fields is 16 pixels, because a phone zooms in on anything smaller.
- **No `cn` package.** The setup tool added `cn` 0.5.2, a new package by the shadcn team. Its first version under them came out in October 2026, and it is still before 1.0. Clsx and tailwind-merge do the same in 6 lines that we can read, and both have been stable for years.
- **No tw-animate-css.** Version 1.5.0 is younger than seven days, and we need only two effects. We wrote them ourselves.

**Also considered:** a component library from npm, such as a ready Base UI kit.

**Why not:** we would style around someone else's choices and update when they decide. Copied code is ours to change.

**The price:** updates of shadcn/ui do not arrive on their own. We copy a component again only when we want its change. The settings in `components.json` point the tool to our folders, so it still works.
