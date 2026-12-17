# 0022. The tools of the storefront

**Status:** Accepted, 17 December 2026

**Chosen:** pnpm 12, TypeScript 7, Oxlint, Oxfmt, Vitest in a real browser, Playwright, Lighthouse CI and Lefthook. All versions are exact numbers, without `^` or `~`.

**Also considered:** npm, TypeScript 6, ESLint with Prettier, jsdom, Husky.

**Why pnpm:** it refuses packages that are younger than seven days. Attackers sometimes take over a package and publish a bad version. Most of those are found within days. pnpm also blocks install scripts, and it downloads the right Node.js by itself.

**One exception:** `next@16.5.2` was two days old when we started. It closes several serious weaknesses of 16.5.1. A rule that makes us install known holes is a bad rule. So `pnpm-workspace.yaml` names this one version. A security fix may skip the week if we have read what it fixes.

**Why TypeScript 7:** it is stable since July and checks our types in about one second. Next.js 16.5 works with it. We tested that first, because it was the largest risk in the plan.

**Why Oxlint and Oxfmt:** Oxlint was given. It knows the types, so it finds a forgotten `await`. Oxfmt is not at 1.0 yet. The risk is small, because a formatter never reaches the customer. If it fails us, we take Prettier.

**Why a real browser for component tests:** jsdom only pretends to be a browser. It has no layout, so it cannot tell you whether a button is visible. In our tests, a hidden button makes the test fail.

**Why our own size check:** it is one short Playwright test. It adds up what the browser really downloads. A package for this would read files on the disk and guess which page needs them.
