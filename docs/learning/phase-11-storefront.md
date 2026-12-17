# Phase 11: what we built and why

The storefront is the website of the shop. The [plan](../plans/phase-11-storefront.md) has twelve milestones. This note grows with each one.

**Start it:** Java developers need only [pnpm](https://pnpm.io/installation). It downloads the right Node.js by itself.

```bash
cd storefront
cp .env.example .env
pnpm install
pnpm exec lefthook install
pnpm dev
```

`pnpm check` runs format, lint, types and unit tests. `pnpm build && pnpm e2e` runs the browser tests.

## 11.1 The foundation

An almost empty page, and all checks around it. That sounds backwards. But a speed limit that starts on day one stays green. A speed limit that comes at the end shows 400 problems, and then somebody raises the limit.

### The checks, and what each one is for

We broke each one on purpose. A check that was never red proves nothing.

| What we broke | Who noticed |
|---|---|
| Wrong format, `any`, a `console.log` | The git hook, before the commit |
| Commit message "stuff" | The git hook |
| Cart imports a file from inside Catalog | Oxlint, our import rule |
| A forgotten `await` | Oxlint, because it knows the types |
| Package version from today | pnpm: `NO_MATURE_MATCHING_VERSION` |
| `package.json` and lockfile differ | `pnpm install --frozen-lockfile` |
| The policy allows every script | One unit test and one browser test |
| Page built in advance, so without a nonce | Browser test: our scripts carry no number, so the policy would block them |
| No language on the page, or grey text on grey | axe, the accessibility checker |
| Zod sent to the browser | The size test. Today the page loads 134 KB, and 140 KB are allowed |
| Server needs 2.6 seconds | Lighthouse, but only after we repaired it. See below |
| No `SITE_URL` | The server stops with a clear message, also only after a repair |

### The content security policy

- **What:** a list in each answer that tells the browser what may run. Ours says: only scripts with the number of this request.
- **How it works:** think of a party with a guest list. The password changes every evening. Somebody who heard yesterday's password stays outside.
- **Why in `proxy.ts`?** It runs before each page, so it can make the number. It does nothing else. Next.js had holes that let a request go around this file, so a permission check there is not safe.
- **Best practice in production?** Yes. [Decision 0023](../decisions/0023-content-security-policy-with-a-nonce.md) has the price.

### Settings that are checked at the start

- **What:** `settings-schema.ts` describes each setting with Zod. The server reads them once, when it starts.
- **Why:** you know this from Spring. `@ConfigurationProperties` with `@Validated` stops a service that has a wrong setting. JavaScript would carry on with `undefined` until a customer finds it.

### What went wrong

| Mistake | What happened | Better |
|---|---|---|
| We trusted a green Lighthouse | A page that took 2.7 seconds got 98 points. By default, Lighthouse calculates a slow phone and leaves out the waiting time of the server | Really slow the browser down, and add a limit for the server. The same page now gets 85 and fails |
| We thought a failed start stops the server | Next.js printed the error and kept running. In Kubernetes, that looks like a healthy program | Stop the process ourselves |
| "Zero findings" from a new linter | It could also mean that it checks nothing | Plant mistakes first, then believe the zero |
| The first import rule | It missed `../catalog/parts/price`, the way around the alias | Test a rule with the paths people use to get around it |
| A speed limit that we had only guessed | The browser may be busy for 200 ms after the first picture. On our machine we had 70 ms. In the pipeline it was 200.02 ms, on a page without any code of our own | Our machine is twice as fast as the one in the pipeline, so our number was too kind. React and Next.js alone take about 200 ms there. The limit is 300 ms now, with the measurement next to it |

### Interview angle

- "How do you keep a frontend fast?" Do not start with `useMemo`. Say: a budget that fails the build, measured on a slow phone, and how you saw it fail.
- "What does a CSP protect you from?" From a script that somebody got into the page. It does not stop the script from getting in. React does that, because it writes text as text. Two locks on one door.
- "How do you protect yourself from bad packages?" Exact versions, a lockfile, a week of waiting, no install scripts, and few packages at all. Then name the exception for security fixes, because it shows that you understand the rule.
