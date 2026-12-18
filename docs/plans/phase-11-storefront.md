# Phase 11: Storefront

**Status:** approved on 17 December 2026, with "yes" to questions Q1 to Q6.

**Goal:** a shop in the browser that feels like a real product, is built like one, and gives you clear things to explain in an interview.

All versions and facts were checked on 17 December 2026. Sources are at the end.

## 1. Assumptions and open questions

### What the backend gives us today

The backend is finished and running, so we build against the real one. I read its API description and its code.

| We have | We do not have |
|---|---|
| Products by category, 100 for each page, sorted by name | Search, other sorting, price filter |
| Product with name, text and price | Images |
| Cart for logged-in customers, with current prices | Cart for guests |
| Orders with five states and two cancel reasons | Delivery address, cancel by the customer |
| Stock, for admins only | Stock that a customer may see |
| Login with Keycloak, three test users | Sign-up |
| One error format with stable codes, such as `PRICE_CHANGED` | Errors in the API description. All answer fields are marked optional there, and "202" is described as "200" |

### Assumptions

1. The storefront lives in this repository, in `storefront/`. One pull request can then change both sides, and you show one project.
2. Decision records go into the existing `docs/decisions/`, from number 0021. A second folder `docs/adr` would split them.
3. The shop speaks English. Prices and dates follow the customer's language settings.
4. There are no reviews in the backend, so there are none in the shop. We never show invented ratings.
5. "Cancel an order" stays out. That is the feature you write yourself, without AI.

### What I need from you

One "yes" to this plan can answer all of these. My recommendation is yes for each.

| # | Question | Why | If you say no |
|---|---|---|---|
| Q1 | May I change the backend API as in the table below? | Generated types are only as good as the description. Search is in your list of critical flows | The storefront does search and sorting itself, which works for some hundred products. No address, no "only 3 left" |
| Q2 | May I change the login setup: a secret for the storefront, and sign-up? | The current guide for browser apps says the server part must have its own secret | Only the three test users can log in |
| Q3 | Will you create a free Vercel account, and later a free Sentry account? | Hosting and error tracking. Only you can create them | No public address. Errors go only to the server log |
| Q4 | May the public site run on example data? | Our backend uses about 6 GB of memory, and its Keycloak and Kafka are not ready for the open internet | The public address waits for Phase 9, and disappears when the free time on AWS ends |
| Q5 | May I download about 80 free product photos, each with its source written down? | A shop without photos never looks real | Drawn pictures only |
| Q6 | May I push feature branches and open pull requests without asking each time? I never merge without you | Previews and checks need pull requests | I ask for each push, as today |

### Changes to the backend API (Q1)

All of them add something. Nothing that exists changes its meaning.

| # | Change | Where |
|---|---|---|
| B1 | Correct the description: required fields, "202" for a new order, all errors with their codes | All four services |
| B2 | `GET /products` also takes `q`, `sort`, `minPrice` and `maxPrice` | Catalog |
| B3 | `GET /availability?ids=...` for everyone. It says `IN_STOCK`, `LOW` or `OUT`, never the exact number, because competitors read that too | Inventory, gateway |
| B4 | A delivery address in `POST /orders` and in the answer. It is not sent to other services | Order |
| B5 | Example products, so that a fresh start is not an empty shop | A script that uses the API |

## 2. Technology

**Rule for versions:** exact numbers, stable releases only, at least seven days old. pnpm enforces the age with its setting `minimumReleaseAge`, so it is a check and not a promise. At the start of the first milestone, we check all numbers again.

**One exception I ask for:** a security fix may be younger than seven days, if we have read what it fixes. This is not theory. Next.js 16.5.1 fits the rule today, but 16.5.2 from 15 December closes several serious weaknesses. Strictly following the rule would mean installing known holes.

| Part | Tool and version | Why | Rejected, and why |
|---|---|---|---|
| Runtime | Node.js 26 (Active LTS, 26.15.0) | Supported until April 2029 | 24: already in maintenance |
| Packages | pnpm 12.29.0 | Blocks packages that are too young | npm, yarn: no need to switch to something else |
| Framework | Next.js 16.5.2 | See below | TanStack Start, React Router, Astro |
| UI library | React 19.3.1 | Includes view transitions, which we need | None, it is given by shadcn/ui |
| Language | TypeScript 7.0.2, strict, `noUncheckedIndexedAccess` | Stable since July. Next.js runs it through its command line | 6: the fallback if milestone 1 finds a problem |
| Styles | Tailwind CSS 4.3.5 | Required. Design tokens are plain CSS variables | None |
| Components | shadcn/ui 4.24.1 on Base UI 1.9.0 | Required. Base UI is its default since July and has eight maintainers. It brings drawer and toast, so we save two packages | Radix: still fine, but no longer the default. Vaul: no release for two years |
| Animation | CSS now, Motion 15.0.3 from milestone 6 | Required. 15.0.3 repairs a bug where closed drawers stay in the page. It is too young until 22 December, see [0030](../decisions/0030-motion-in-css-first.md) | 15.0.2: has that bug. tw-animate-css: we need two effects and write them |
| API types | Orval 8.52.0 | Makes types and Zod schemas from the API description. Developed on TypeScript 7 itself | openapi-typescript: does not work with TypeScript 7, last release 308 days ago. Hey API: crash with TypeScript 7 reported |
| Checks of outside data | Zod 4.6.7 | One tool for answers, forms, addresses and settings | Valibot: smaller, but Orval and the examples use Zod |
| Server data in the browser | TanStack Query 5.108.7 | Only for the cart and for watching an order | SWR: less help with undoing a failed change. Redux, Zustand: we have no large state in the browser |
| Login | openid-client 6.9.1 and jose 6.3.1 | Certified for OpenID Connect. jose encrypts our session cookie | Auth.js: version 5 never became stable. Better Auth: wants its own user database, and we have Keycloak |
| Unit tests | Vitest 5.1.2 in a real browser | Focus, keyboard and dialogs behave as for a customer | jsdom: only pretends to be a browser |
| End-to-end tests | Playwright 1.65.2, axe 4.14.1 | Required. axe finds accessibility mistakes | None |
| Pretend API | MSW 3.0.10 | Required. Serves tests and the public demo | None |
| Linting | Oxlint 1.97.0 with tsgolint 7.0.2009 | Required. Rules that know the types are stable since July | None |
| Formatting | Oxfmt 0.82.0 | Nearly the same output as Prettier, and it sorts Tailwind classes. A formatter is low risk, because it never reaches the customer | Prettier: our fallback, because Oxfmt is not at 1.0 yet |
| Git hooks | Lefthook 2.3.2 | One file, no script in `package.json` | Husky and lint-staged: two packages |
| Updates | Dependabot with a waiting time | Already used here | Renovate: more options, but a second tool for the same job |
| Error tracking | Sentry 11.25.0 | Free for one person, 5,000 errors each month | Own solution: we would have to make errors readable again |

### Why Next.js

| Question | Next.js | TanStack Start | React Router | Astro |
|---|---|---|---|---|
| Pages ready for search engines | Yes | Yes | Yes | Yes |
| Components that run only on the server, so less code for the browser | Stable | Experimental | Partly | Other approach |
| A server part that keeps the tokens | Built in | Built in | Built in | Built in |
| Very interactive cart and checkout | Yes | Yes | Yes | Not its strength |
| What employers ask for | Most | Little | Some | Little |

The Java backend does not limit the choice, because all of them talk to it over HTTP. The server part of the storefront decides it: the browser should never see a token.

**The honest price:** Next.js had a security release in almost every month since July. We need fast updates, and we must never rely on its request filter ("proxy") for permissions. Next.js says the same.

### What we build ourselves instead of installing it

| Need | Our solution |
|---|---|
| Light and dark mode | A cookie and CSS. The server knows the choice, so nothing flashes. next-themes had no release for 645 days |
| Forms | React's own form actions with Zod. We have one real form, so a form library would cost more than it gives |
| Filters in the address | Zod reads the address. One small function writes it |
| Settings checked at startup | Zod, about 20 lines |
| Cookie with the session | jose, about 40 lines |
| Size limit for JavaScript | A Playwright test that adds up what the browser really loads |

## 3. Architecture

### The big picture

```mermaid
flowchart LR
    B[Browser<br/>no tokens] -->|session cookie| S
    subgraph S[Storefront server, Next.js]
        P[Pages on the server]
        R[Routes for cart,<br/>orders and login]
        C[One API client:<br/>time limits, retries, checks]
        P --> C
        R --> C
    end
    C -->|token| G[API gateway] --> J[Java services]
    C -.->|in tests and demo| M[Pretend API, MSW]
    R -->|login| K[Keycloak]
```

This is called **Backend for Frontend**, or BFF. The browser talks only to the storefront. The storefront talks to the Java backend. Think of a waiter: guests never walk into the kitchen.

| Why | What it gives us |
|---|---|
| Security | RFC 10017 from August 2026 recommends it strongly for apps with personal data. A script that gets into the page finds no token to steal |
| Speed | One request from the phone, several fast ones between servers |
| No CORS | The browser knows only one address |

### Folders

```
storefront/
  openapi/            the API description of each service, copied from the running backend
  src/
    app/              only routes and layouts, no logic
    features/
      catalog/        lists, search, filters, product page
      cart/           drawer, cart page, guest cart, merging
      checkout/       address, payment choice, placing the order
      orders/         list, details, live progress
      account/        login, logout, session
    shared/
      api/            client, errors, generated code
      ui/             shadcn components in our design
      design/         tokens and motion settings
      config/         checked settings
      mocks/          pretend API, used by tests and demo
  e2e/                Playwright
```

A feature offers one `index.ts`. Others may import only that file, and `shared` never imports a feature. A lint rule checks both. This is the same idea as our ArchUnit rule in Java.

### Where data lives

| Data | Home | Reason |
|---|---|---|
| Products, categories | Server, cached for 60 seconds in our own store ([0028](../decisions/0028-our-own-store-for-shared-answers.md)) | The same for everyone |
| Availability | Server, cached for 10 seconds | May be a little old. Inventory decides at the end anyway |
| Filters, search, page number | The address | Can be shared, and the back button works |
| Cart | Java backend, with a copy in the browser | Several parts of the page show it. It changes before the answer arrives, and goes back if the answer is bad |
| Cart of a guest | Encrypted cookie | The backend has no guests. Prices still come from Catalog |
| Drawer open or closed | The component | Nobody else needs it |

There is no global store.

### Talking to the API

1. Orval makes types and schemas from the files in `openapi/`. The pipeline fails if those files differ from the real backend.
2. One client does it all: a time limit for each call, and one error type with our codes. It shows the trace id that Java sends with an error. It never sends its own, because the gateway ignores ids from outside.
3. **It repeats only what is safe.** Reading is repeated twice. Placing an order is repeated only with the same `Idempotency-Key`. With 429, it waits as long as `Retry-After` says.
4. **We never calculate with money.** Java sends the amounts, and we only format them. The total goes back to Order exactly as we got it.

### Login

```mermaid
sequenceDiagram
    actor C as Customer
    participant S as Storefront
    participant K as Keycloak
    C->>S: Log in
    S->>K: Redirect, with PKCE and state
    C->>K: Email and password
    K->>S: One-time code
    S->>K: Code and the storefront's secret
    K-->>S: Access and refresh token
    S->>S: Encrypt them, merge the guest cart
    S-->>C: Session cookies, back to the same page
```

- **The cookies** are encrypted, `HttpOnly`, `Secure`, `SameSite=Lax`.
- **Two cookies, not one.** I measured our tokens: encrypted, all three need about 4.2 KB, and a browser allows about 4 KB for one cookie. So the access token and the refresh token get one each, and we do not keep the third.
- **No session server.** A stolen cookie still works as a login, so scripts can't read it and it travels only encrypted. It ends after at most 30 minutes without use, and at once when the customer logs out everywhere.
- **Other sites can't send orders.** Each change needs a matching `Origin` and JSON.
- **Merging is safe to repeat.** For each product, we keep the higher of the two quantities. Doing it twice gives the same cart.
- **Permissions are checked where the data is**, and again in Java. Never only in the request filter.

## 4. Design

**Working name:** Oddment, a shop for well-made odds and ends: books, electronics, home, toys. We check the name before launch.

**Idea: the price tag.** Small good shops write prices on yellow tags by hand. Our tag is the one loud thing on every page. Everything around it is calm: cool light grey, dark ink, big photos.

| Token | Light | Dark | Used for |
|---|---|---|---|
| Page | `#EEF1F4` | `#10132A` | Background |
| Surface | `#FFFFFF` | `#1A1E3C` | Cards, drawer |
| Ink | `#171B34` | `#EEF0FA` | Text |
| Muted | `#555B78` | `#A9AFCB` | Second text |
| Action | `#2B35AF` | `#AAB4FF` | Buttons, links, focus |
| Tag | `#FFC22E` | `#FFC22E` | Prices, number in the cart. Nothing else |
| Good, bad | `#146C43`, `#B3261E` | `#6FD3A0`, `#FFB0A8` | State, always with a word or an icon |

I calculated the contrast of each pair. The lowest for text is 5.87, and WCAG AA needs 4.5.

- **Type:** Bricolage Grotesque for headings, because it has character. Hanken Grotesk for text, with digits of equal width so that prices line up. Both are free, and we host them ourselves.
- **Shape:** one corner of the tag is cut. Cards have small corners and hardly any shadow. Photos have none.

**Motion rules**

1. Each movement answers a question: where did it go, what changed, did it work?
2. Only position, size by scaling, and opacity. Never height or width.
3. 120 ms for feedback, 200 ms for small things, 320 ms for big ones. Leaving is faster than arriving.
4. With `prefers-reduced-motion`, things fade or just appear. Nothing moves.
5. Most effects are CSS. Motion loads only where we need springs or dragging.

**Five moments people remember**

| Moment | What happens | What it tells |
|---|---|---|
| Photo opens | The small photo in the list grows into the large one | You are still looking at the same thing |
| Into the cart | The button becomes a counter, and the tag at the cart swings once | It worked |
| The tag turns | If a price changed, the old digits flip to the new ones | Look here before you pay |
| **Live order** | Received, stock held, paid, confirmed. If the card is refused, the line runs back and says "your items are back on the shelf" | What our saga does, for real |
| Photo gallery | Dragging with a spring, pinch to zoom, arrow keys | Look closely |

The live order is the best one for interviews. It makes the hardest part of the backend visible.

**Component collections:** we take ideas, and code only if it is MIT licensed, works with Base UI and is small enough to understand. Candidates are Magic UI and the shadcn directory. Paid collections are out.

## 5. Pages and features

| MVP | What it must do |
|---|---|
| Home | Categories, selected products |
| Category and search | Search, sorting, price filter, pages. Works without JavaScript |
| Product | Gallery, price, availability, add to cart |
| Cart | Drawer and full page, for guests too. Limits, changed prices, products that are gone |
| Login, sign-up, logout | Back to the same page, cart merged |
| Checkout | Address, payment choice with test cards, summary, one click and one order |
| Order progress | Live, and it survives a reload |
| My orders | List and details |
| Error, not found, offline | Helpful, in our design |

| Nice to have | Why later |
|---|---|
| Keycloak page in our design | Nice, but the plain one works |
| Wish list, recently viewed | No backend needed, but not part of the story |
| Admin page for products and stock | A second audience with its own needs |
| Second language | Doubles all texts |
| AI features | Phase 12. Your choice first |

**Not planned:** reviews, coupons, real payments.

### Edge cases and where we test them

| Case | What the customer sees | Test |
|---|---|---|
| Two clicks on "Order" | One order | Unit, end-to-end |
| Answer to the order gets lost | We ask again with the same key and show the same order | End-to-end |
| Price changed during checkout | The tag turns, and the customer must confirm | End-to-end |
| Last item sold to someone else | "Sold out", nothing charged, cart kept | End-to-end |
| Catalog is down | The cart shows names we know and says that prices are missing | End-to-end |
| Session ended in the middle | Log in, then back to the same step with the same address | End-to-end |
| 429 | A calm message, and it continues by itself | Unit |
| Slow, offline | Catalog pages arrive whole ([0033](../decisions/0033-catalog-pages-arrive-whole.md)). Parts that may come later, such as availability, show a skeleton. Then a banner. Nothing typed is lost | End-to-end |
| One part of the page breaks | Only that part shows an error and "try again" | Unit |
| 200 letters in a name, no photo, yen, Kuwaiti dinar (three decimals) | Still looks right | Screenshots |
| Two currencies in the cart | Two totals, and an explanation why ordering is not possible | Unit |

## 6. Milestones

Every milestone ends with: lint, types, unit and end-to-end tests green, a pull request with a preview, decision records, and a learning note with interview questions. That is our rule from the other phases.

| # | Milestone | Done when |
|---|---|---|
| 1 | **Foundation.** Project, checks, hooks, pipeline, settings | An empty page passes every check. Each check was seen failing once |
| 2 | **Backend changes B1 to B5**, login setup | Java tests and the pipeline are green. The storm still balances |
| 3 | **API layer.** Generated types, client, errors, pretend API | Both the real and the pretend API pass the same tests |
| 4 | **Design system.** Tokens, components, motion, one page that shows all of it | Works in light, dark, on 320 pixels and by keyboard. Screenshots are saved |
| 5 | **Catalog.** Home, category, search, filters | Browse, search and filter work, also without JavaScript. Size and speed are within budget |
| 6 | **Product page.** Photos, gallery, availability, photo transition, data for search engines | Google's test for product data finds no error |
| 7 | **Login.** Session, refresh, logout, sign-up | Tests for expired, stolen and changed cookies pass. No token reaches the browser |
| 8 | **Cart.** Guest cart, merging, drawer, undo after errors | All cart cases from the table pass |
| 9 | **Checkout and live order** | All checkout cases pass, also against the real backend with Payment stopped |
| 10 | **My orders, errors, offline** | Each page has loading, empty, error and partial states |
| 11 | **Hardening.** Full audit of speed, accessibility, security | All budgets in section 8 hold. A walk through the shop with a screen reader works |
| 12 | **Launch.** Demo data, public address, Sentry, README with a GIF, interview pack | A stranger can open the link on a phone and buy something |

## 7. Tests

| Kind | Tool | What | How many |
|---|---|---|---|
| Unit | Vitest | Money, error codes, merging, retry rules | Many |
| Component | Vitest in a browser | One component with keyboard and mouse | Some |
| End-to-end, pretend API | Playwright | All flows and edge cases, with axe on each page | About 25 |
| End-to-end, real backend | Playwright | The three most important flows | 3 |
| Screenshots | Playwright | Key pages in light, dark, phone and desktop | About 16 |

**Why two kinds of end-to-end tests?** The pretend API can produce every failure in milliseconds. But it only proves that we fit our own idea of the backend. Three flows against the real one prove that the idea is right.

**Critical flows**

1. Browse, search, filter, product, cart, checkout, confirmed. *(also real)*
2. Refused card: stock goes back, cart stays. *(also real)*
3. Guest fills a cart, logs in, finds it merged. *(also real)*
4. Sign up and buy.
5. Price changes during checkout.
6. Sold out during checkout.
7. Session ends during checkout.
8. Answer gets lost, one order only.
9. Whole purchase with the keyboard only.
10. Log out, then go back: no private data.

**How MSW works here:** our API client gets its answers straight from the MSW handlers with `getResponse`. We do not change `fetch` for the whole server. Tests choose a situation, such as "Catalog is down", with a cookie. In normal operation, this code is not loaded, and a test checks that.

## 8. Budgets

The pipeline fails if we go over them.

| Area | Budget | How we measure |
|---|---|---|
| LCP, the largest part is visible | Under 2.5 s | Lighthouse, phone, middle of five runs |
| CLS, the page jumps | Under 0.1 | Lighthouse |
| INP, reaction to a click | Under 200 ms | Playwright for "add to cart". Lighthouse can't measure it, so we also limit its blocking time to 300 ms. We planned 200 ms, but React and Next.js alone need about that much (measured on 17 December 2026) |
| Lighthouse | Speed 90, accessibility 100, good practice 95, search 100 | Pipeline |
| JavaScript, compressed | Catalog and product 170 KB, checkout 190 KB | What the browser really loads. We set the final number after milestone 1 |
| Photos | Under 120 KB for the largest one | Playwright |

**Accessibility:** WCAG 2.2 AA. axe finds only part of the mistakes, so we also test by keyboard and with a screen reader.

**Security**

| Topic | Decision |
|---|---|
| Content Security Policy | A new nonce for each request. Only our own scripts run |
| Other headers | HSTS, `nosniff`, no framing, strict referrer, no camera or microphone |
| Secrets | Only on the server. The build fails if a server file is imported in the browser |
| Text from the backend | React escapes it. `dangerouslySetInnerHTML` is forbidden by a lint rule, with one checked exception for product data |
| Packages | Seven days waiting time, no install scripts, weekly check |

### The hardest trade-off: strict policy or prepared pages

Next.js can prepare pages in advance, which is the fastest way. But a strict security policy needs a new secret number, a nonce, in each answer. A prepared page has none. Both together are not possible today, and yesterday somebody reported that a cached page can give one visitor's nonce to others.

| Option | Good | Bad |
|---|---|---|
| Prepared pages, weaker policy | Fastest first byte | One injected script may act as the customer. A policy is only as strong as the weakest page of the site |
| **Page for each request, prepared data** | Strict policy everywhere | Some milliseconds more on the server |
| Hashes instead of nonces | Both | Still experimental in Next.js |

I choose the second. The slow part, the data, still comes from the cache. If we miss the LCP budget, we measure first and then look at hashes again.

## 9. Pipeline and hosting

```mermaid
flowchart LR
    I[Install] --> L[Format, lint, types] --> U[Unit tests] --> B[Build] --> E[End-to-end,<br/>screenshots, axe]
    B --> H[Lighthouse] 
    B --> S[JavaScript size]
    I --> O[API description<br/>still correct?]
    B --> R[Three flows,<br/>real backend]
```

- It gets its own file and runs when `storefront/` or an API changes. The Java pipeline stays as it is.
- Vercel makes a preview for each pull request and publishes `main`.

| Place | Backend | Purpose |
|---|---|---|
| Your machine | Real, in Docker | Development |
| Pipeline | Both | Proof |
| Preview and public address | Pretend API with example data | Always online, free |
| After Phase 9 | Real, on AWS | The recorded demo |

**The public demo is honest.** A small line says: "Example shop. No real money, nothing is sent. The Java backend runs from the repository." Login there is a button "Continue as a test customer", because a fake password form teaches people bad habits. Each visitor's cart and orders live in their own encrypted cookie, so no database is needed.

**Cost: 0.** Vercel Hobby is for personal, non-commercial use and has fixed limits. If we reach them, the site pauses. It never sends a bill. I will read the exact limits again before we publish. Oracle's free server has enough memory for the real backend, but it was cut to half in June with little warning. And our Keycloak and Kafka would first need encryption and passwords.

## 10. Risks

| Risk | What we do |
|---|---|
| TypeScript 7 is new, and the option in Next.js is called experimental | Milestone 1 tests it. The way back to version 6 is one line |
| Oxfmt is not at 1.0 | Prettier gives nearly the same output, so changing back is cheap |
| Pretend and real API drift apart | Same tests for both, and the pipeline compares the descriptions |
| **All guests share one limit at the gateway,** because their requests now come from the storefront's server | The cache takes most of them. The storefront passes on the customer's address, and the gateway believes it only from the storefront. Milestone 2 |
| Serious weaknesses in Next.js | Alerts from GitHub, updates within days, permissions never in the proxy |
| Animation makes the page slow | Budgets in the pipeline, and a test on a slowed-down processor |
| Too much work | Each milestone from 5 on can be shown. If time runs out, we cut "nice to have", never tests |
| People think the demo is everything | The line in the demo, and a video with the real backend in the README |
| **You can't explain it** | Learning note and questions for each milestone. You know React already, so this part should be easier than Java |

## 11. What you can talk about

1. **The browser never sees a token.** Why a BFF, what it protects, and what it does not.
2. **4.2 KB of tokens and a 4 KB cookie.** How a measurement decided the design.
3. **Strict policy against prepared pages.** A real trade-off, with numbers.
4. **The live order.** How a saga in the backend becomes a moment for the customer.
5. **One click, one order.** The same key from the button to the payment provider.
6. **Optimistic cart.** When it is right to show success early, and why never for an order.
7. **Merging a guest cart** so that repeating it changes nothing.
8. **Types from the contract.** Why we first had to repair the API description.
9. **Pretend and real backend in tests.** What each one can't prove.
10. **The seven-day rule and its exception.** How to protect yourself from bad packages without keeping known holes.

## Deliverables at the end

Public address, README with a demo GIF, picture, reasons and measured results, decision records, green badge.

## Sources

**Read:** [Next.js security release, 15 December](https://nextjs.org/blog/december-2026-security-release), [Next.js and TypeScript 7](https://nextjs.org/docs/app/api-reference/config/next-config-js/useTypeScriptCli), [Next.js and security policies](https://nextjs.org/docs/app/guides/content-security-policy), [nonce bug](https://github.com/vercel/next.js/issues/103463), [view transitions](https://nextjs.org/docs/app/guides/view-transitions), [RFC 10017](https://www.rfc-editor.org/rfc/rfc10017.txt), [openapi-typescript and TypeScript 7](https://github.com/openapi-ts/openapi-typescript/issues/2841), [Orval on TypeScript 7](https://github.com/orval-labs/orval/issues/4562), [Motion changes](https://github.com/motiondivision/motion/blob/main/CHANGELOG.md), [Oxfmt](https://oxc.rs/docs/guide/usage/formatter), [React rules from Vercel](https://github.com/vercel-labs/agent-skills/tree/main/skills/react-best-practices), [Vercel Hobby](https://vercel.com/docs/plans/hobby), [Sentry prices](https://sentry.io/pricing/), [Node.js schedule](https://github.com/nodejs/Release). Versions and ages come from the npm registry.

**Only seen in search results, not read in full:** [type-aware Oxlint](https://oxc.rs/blog/2026-07-22-type-aware-linting-stable), [Base UI as default](https://ui.shadcn.com/docs/changelog/2026-07-base-ui-default), [Oracle's free tier](https://infoq.com/news/2026/07/oracle-cloud-free-tier-limits/), comparisons of [Next.js and TanStack Start](https://crystallize.com/blog/next-vs-tanstack-start), the report that Hey API crashes with TypeScript 7.

**Not found:** useful threads on Reddit, Hacker News or X. So opinions here come from issues on GitHub. The license page of Unsplash could not be read by a program. I check it by hand before any download. The two guides in your brief (roadmap.sh, bitloops) are read in milestone 1.
