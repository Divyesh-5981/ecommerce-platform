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

## 11.2 What the backend had to learn

The storefront needed five things that the API did not have. All of them add something, so old callers still work.

| Change | Why the storefront needs it |
|---|---|
| A correct description of the API | TypeScript types are generated from it. A wrong description makes wrong types |
| Search, sorting and price limits | Nobody turns 10 pages to find a lamp |
| Availability for everyone | "Only a few left", without telling competitors the number |
| A delivery address | A parcel needs one |
| A login with a secret, and sign-up | So far, only three test accounts existed |

### The description tells the truth now

- **What:** before, it said that every part of an answer may be missing, and it listed no error at all. Now each part is required unless it has `@Nullable`, and each endpoint names its error codes with `@FailsWith`.
- **How it works:** `@FailsWith` takes values of the service's own enum. A code that does not exist does not compile. A test checks that each code of the enum appears on some endpoint.
- **Why not write the description by hand?** Then there are two truths, and the one that nobody runs goes out of date.

### An address that old callers do not send

`deliveryAddress` is optional, although a shop wants one for every order. If we made it required, each caller would break at the moment we deploy. The safe way has three steps: accept it, change all callers, then require it. This is called expand and contract, and it works for tables too. We stand after the first step: the storefront will send one, and our test scripts do not yet.

The database checks that an address is complete or not there. Our code checks it as well, but code changes more often than a table.

### Who is the guest?

All guests now come from the server of the storefront. For the gateway, they look like one person with a thousand hands, and the limit would stop everybody. The [limits page](../architecture/request-limits.md) shows the way out: the storefront names the guest, and a key proves that it is the storefront.

### What went wrong

| Mistake | What happened | Better |
|---|---|---|
| The error named `request` and not the field | If a method also checks a header, Spring reports body errors in another form. Our form could not have shown the message at the right place. A new test found it, and the mistake was older than the test | Test error answers as closely as good answers |
| A test for the index with four products | Postgres read all four, because that is faster. The test was red although the index was fine | Give the database enough rows before you ask for its plan |
| "The build is red, so my change is bad" | All tests had passed. The test tool adds its results to an old file, and that file still held two failures from an experiment | Read which test failed. If there is none, look at the tool |
| A pattern such as `[A-Z]{2}` in the description | Java compares it with the whole text. JavaScript is happy if a part fits, so "xxINxx" would pass. We saw it only in the generated code | Write `^` and `$`. A test checks every pattern now |
| We changed branches while the tests were running | The tests may have read old files. The result was worth nothing, and we started again | One thing at a time in one folder |
| The storm test could not log in | Since sign-up, the email is the login name. Keycloak ignored the name that the test chose. The five small journeys use older accounts, so they stayed green | After a change of the login, run every test that opens accounts |
| We broke a protection, and the build failed | But only the formatter had complained. That proves nothing about the test | Look at what is red, not only that it is red |

### Interview angle

- "How do you change an API that others use?" Add, never change. Expand and contract, with the delivery address as the example.
- "How do you keep frontend types and backend in step?" Generate them from the running code, and let the pipeline compare. Then say what you had to repair first: the description was wrong.
- "How does the rate limit know the customer behind a proxy?" Never trust a header alone. Say who may send it, and how they prove it.

## 11.3 One way to talk to the backend

Every request to Java goes through one function. It knows the time limits, the errors and when to try again. Pages only say `shop.product(id)`.

```mermaid
flowchart LR
    Page --> Shop[shop.ts<br/>list of all calls]
    Shop --> Keep[keep.ts<br/>shared answers]
    Keep --> Client[client.ts<br/>time limit, checks, errors]
    Client --> Repeat[repeat.ts<br/>try again?]
    Client -->|API=real| Java
    Client -->|API=pretend| MSW[Pretend API]
```

### Types that cannot lie

- **What:** `pnpm api:update` asks the running backend for its description and makes Zod schemas from it. A schema is a type and a check in one.
- **Why check an answer, if TypeScript knows the type?** TypeScript is gone when the program runs. Think of a parcel: the label says "mug", but only opening it shows what is inside.
- **How do we notice a change in Java?** The pipeline makes the files again from the running backend. If one line differs, it stops.
- **Best practice in production?** Yes. Many teams write such types by hand, and then they drift apart.

### When to try again

| Situation | Again? | Why |
|---|---|---|
| Reading, connection lost or 503 | Yes, twice | Reading changes nothing |
| Reading, no answer in time | No | A slow backend gets slower with more questions |
| Changing the cart | No | An old "two pieces" could arrive after a newer "three" |
| Placing an order | Once, also after a timeout, with the same key | We do not know if it arrived. The key makes the second one harmless |
| Too many requests (429) | Only if we wait two seconds or less | Then an honest message is better |

The pauses get longer, and each has a random part. Without it, a thousand clients that failed together would come back together. This is called **backoff with jitter**. You know it from our Java services.

### The pretend API

It answers like Java but needs no Docker. An order there has no timer: its age decides if it is confirmed. So it also moves on after a restart. The same 33 tests run against both, see [decision 0027](../decisions/0027-one-set-of-tests-for-both-apis.md).

### What went wrong

| Mistake | What happened | Better |
|---|---|---|
| The plan said "use the cache of Next.js" | It looks at the headers too, and ours carry the address of the guest. Each guest would have had a cache of their own | Ask what the key of a cache is before you use it. [Decision 0028](../decisions/0028-our-own-store-for-shared-answers.md) |
| The pretend search was "obviously" right | Postgres put another lamp first | Compare with the real thing, not with your idea of it |
| A test that could not fail | Vitest sets its counters back before each test, so "was never loaded" was always true | Break the code and look at *which* test turns red |
| A stand-in for fetch that let go of the request | Node links the signal of a `Request` to ours only weakly. Nobody held the request, so on Linux it was collected and never heard the timeout. The test hung every time there, never on Windows | A test double must behave like the real thing, also in what it keeps alive. Reproduce on the system that fails before you change anything |

### Interview angle

- "How do you test a frontend without its backend?" With a pretend one, and then say how you keep it honest. Most people forget the second half.
- "Which requests may you repeat?" Those that change nothing, and those with an idempotency key. Then the trap: PUT is idempotent, but a late repeat can still overwrite something newer.
- "What is in the key of your cache?" A good story: the header that would have made our cache useless.

## 11.4 The design system

A design system is the set of parts that every page is made of: colors, type, buttons, fields, motion. The page `/design` shows all of them at once. Search engines do not see it (`noindex`).

### One file for every look

- **What:** `src/shared/design/globals.css` holds every color, font, corner and timing. A token is a named value, such as `--color-action`.
- **Light and dark in one line:** `--color-ink: light-dark(#171b34, #eef0fa)`. The browser takes the first value in light mode and the second in dark mode. Which mode is decided by `color-scheme`.
- **Only our colors:** `--color-*: initial` removes all colors of Tailwind. If someone writes `bg-blue-500`, nothing happens, and the review shows it.
- **Best practice in production?** Yes. Large teams go further and make the tokens from a design tool. For one person, one CSS file is enough.

### Components we own

shadcn/ui is not a package. Its tool copies the code into our folder, and from then on it is ours. Underneath is Base UI, which knows the hard rules: where focus goes, which keys work, what a screen reader says. We changed the look and the sizes, see [decision 0029](../decisions/0029-components-copied-and-made-ours.md).

The setup tool also added packages. We read the list before keeping it, and removed two.

### Light or dark

| Step | What happens |
|---|---|
| First visit | No cookie. The page follows the device |
| Click on "Dark" | The form sends `theme=dark` to a server action. It sets a cookie for one year |
| Next request | The server reads the cookie and writes `data-theme="dark"` on `<html>` |

The page never flashes white first, and the switch works without JavaScript. See [decision 0031](../decisions/0031-colors-chosen-on-the-server.md).

### Motion that can be switched off

One variable, `--motion`, is 1 normally and 0 with reduced motion. The drawer moves `calc(100% * var(--motion))` to the side. With 0 that is no distance, so only the fade is left. Leaving takes 200 ms, arriving 320 ms: people wait for things to come, not to go.

Only `opacity`, `translate`, `scale` and `rotate` move. The browser can change those without measuring the page again, so they stay smooth on a cheap phone.

### Screenshots as a test

Playwright takes a picture of the page and compares it with a saved one, pixel by pixel. Fonts are drawn differently on Windows and Linux, so the pictures are made in one Docker image only, see [decision 0032](../decisions/0032-screenshots-in-one-linux-image.md).

### What went wrong

| Mistake | What happened | Better |
|---|---|---|
| Trusting the setup tool | It added `cn`, a package before 1.0, and tw-animate-css, which was too young | Read the diff of a generator like the code of a colleague |
| A name on a plain `div` | axe said an `aria-label` is not allowed there. A `div` has no role, so it cannot have a name | Use an element with a meaning. For "loading", that is `<output>`, which screen readers announce |
| An old server answered the tests | I had started the shop by hand earlier. Playwright reused it, so it tested the old code | Know which server your tests talk to. Stop what you started |
| Counting characters in a price | `KWD 12.345` has a non-breaking space, not a normal one | Compare with what `Intl` really writes, and write `\u00a0` in the test |

### Interview angle

- "How do you do dark mode?" Tokens with `light-dark()`, the choice in a cookie, the server writes it. Then explain why not local storage: the flash, and the security policy.
- "How do you make animation accessible?" One switch for reduced motion that every movement uses, and only properties that do not cause layout.
- "Why are your screenshot tests not flaky?" One Docker image, everywhere. Most flaky screenshot tests are different fonts, not different code.

## 11.5 The catalog

Home, categories, search, sorting, a price range and pages. Everything works without JavaScript.

```mermaid
flowchart LR
    Address["/c/books?sort=price-low&min=15"] --> Read[readFilter<br/>Zod, never fails]
    Read --> Ask[questionFor<br/>pages from 0, sort]
    Ask --> Shop[shop.products<br/>kept 60 s]
    Shop --> HTML[Whole page as HTML]
    HTML --> Form[GET form] --> Address
```

### The address holds the filter

- **What:** sort, price and page live in the address, such as `/c/books?sort=price-low&min=15`. The form sends GET, so the browser writes the address itself.
- **Why:** a link can be shared, the back button works, and no JavaScript is needed.
- **Reading never fails.** A link with `sort=cheapest` or `page=-3` still opens the page. The wrong value is left out, and a range typed the wrong way round is turned around.
- **Writing leaves out what is the same as nothing,** so each filter has exactly one address. That helps the cache and search engines.
- **Best practice in production?** Yes. Large shops do the same, often with more filters.

### Whole pages, not streamed

We first had a skeleton while products load. Then the tests without JavaScript failed: the products came, but hidden, and only a script could show them. See [decision 0033](../decisions/0033-catalog-pages-arrive-whole.md).

### Not found must say 404

A category that does not exist answers with status 404, not only with the words. A search engine reads the status, not the text. A test checks it for a category, a product and an id that is not a UUID.

### Small things that cost JavaScript

| Found | Cost | What we did |
|---|---|---|
| `cn()` in a client component | tailwind-merge, about 8 KB, in every page | Joined two class lists with a template string |
| The Base UI button for a plain submit | Base UI's event code in every list | A native `<button>` with the same look |
| lucide-react 1.x icons | Its icon marks itself as client code, because of a context for defaults. Every icon brings lucide's runtime | Kept for now. If a page gets tight, our own server icon is the fix |
| Prefetching | Next.js loads the code of linked routes, so the home page pays for the category page too | Our size test counts it, because a phone downloads it |

### What went wrong

| Mistake | What happened | Better |
|---|---|---|
| A skeleton with `loading.tsx` | Without JavaScript the products stayed hidden, and "not found" answered 200 | Test without JavaScript early. Streaming has a price |
| Tests talked to a development server | A `next dev` ran on port 3000, and Playwright reused it | The tests and Lighthouse use port 4310 |
| Port 3100 for the tests | Loki in compose uses it. Stopping "whatever listens on 3100" also stopped Docker | Check the ports of compose.yaml. Stop a process only after reading its command line |
| A label around a `<select>` | Its name became "Sort Name", with the chosen option | A separate `<label for>` |
| The browser's own 404 message | Our "no errors in the browser" check failed on pages that must be 404 | A test names the errors it expects, and only those |

### Interview angle

- "How do filters work without JavaScript?" A GET form, and the address is the state. Then explain reading that never fails and writing with one address per filter.
- "When do you not stream?" When the page is useless without the slow part, and when the status code matters. Then the opposite case: availability on the product page.
- "How do you keep JavaScript small with server components?" Know which components are client code. A helper or an icon library can make a server component pull code into the browser.

## 11.6 The product page

Photos, a gallery, the stock, the photo that grows from the list into the page, and data for Google.

```mermaid
flowchart LR
    Page[Product page] -->|at the same time| Product[shop.product<br/>kept 60 s]
    Page -->|at the same time, at most 1.5 s| Stock[shop.availability<br/>kept 10 s]
    Product --> HTML
    Stock -->|or "cannot be checked"| HTML[Whole page<br/>with JSON-LD]
```

### Photos

- **What:** one master photo per product, named by its SKU. The build makes 320, 640, 800 and 960 pixel wide WebP files of the whole photo and of a close-up. See [decision 0034](../decisions/0034-photos-made-when-we-build.md).
- **How `next/image` finds them:** a custom loader. Next.js asks it for a width, and it answers with the address of the file we made. `deviceSizes` and `imageSizes` in `next.config.ts` list only our widths, so every address in `srcset` exists.
- **`sizes`:** tells the browser how wide the photo will be on screen, before the CSS has loaded. A card in a two-column grid on a phone is half the screen, so the phone takes the 320 or 640 file, not the 960 one.
- **`preload` and `fetchPriority`:** only the first two cards of a list and the large photo of a product. Those are what the customer sees first, so they decide LCP (Largest Contentful Paint: when the biggest thing on screen is drawn). The close-up and the small photos get `fetchPriority="low"`, so they do not share the line with the first photo.
- **How we got LCP from 3.0 to 2.3 seconds:** Lighthouse showed the close-up and both small photos loading at "High" priority next to the large one, and a phone 665 pixels wide getting the 960 file. We held back the others, added an 800 width, and started the quality at 64 instead of 72. Zoomed in, nobody sees the difference, and the files are 10% smaller.
- **A budget the build enforces:** the script tries lower qualities, then a light blur. A photo that still does not fit stops the build. Snow in trees and old maps never fit, so we chose calmer photos.
- **Best practice in production?** Sizes made ahead of time are common. The shortcut is where the photos live: a real shop keeps them in object storage, and Catalog returns their addresses.

### Choosing photos honestly

- Only CC0 files, the license is checked once more when each photo is fetched.
- Every chosen photo was looked at. No faces, because a person in a photo has rights too. No logo as the subject, because a logo is a trademark even when the photo is free.
- The record of each source stays in `photo-sources.json`, though CC0 asks for no credit.

### A gallery without JavaScript

| Need | How |
|---|---|
| Swipe | CSS scroll snap: `snap-x snap-mandatory` on the row, `snap-center` on each photo |
| Arrow keys | The row takes the focus (`tabIndex={0}`) and the browser scrolls it |
| Choose a photo | Each small photo is a link to `#photo-detail`, the id of the large one |
| Zoom | The browser's own pinch zoom |

The spring when you let go of a drag needs Motion. Motion 15 is too young for our rule of 7 days until 22 December, and it is the only part that needs JavaScript.

### The stock

- **What:** "In stock", "Only a few left" or "Sold out", with an icon and words, never color alone.
- **Why not streamed:** see the update in [decision 0033](../decisions/0033-catalog-pages-arrive-whole.md). Without JavaScript a streamed part never appears, and Google wants product data in the first HTML.
- **Why it cannot make the page slow:** both questions go out at once with `Promise.all`, and the stock gets 1.5 seconds. Any failure becomes "The stock cannot be checked right now."

### The photo that grows

- React 19.3 has `<ViewTransition>`. Two elements with the same `name` on the old and the new page are morphed by the browser.
- The card and the product page both use `photo-<product id>`. One name may exist only once on a page, and a product is on a page only once.
- Timing comes from our tokens: `--duration-big` times `--motion`, which is 0 for people who asked for less motion.
- Browsers without view transitions simply show the new page. Back and forward do not animate.

### Data for search engines

- A `<script type="application/ld+json">` with a schema.org `Product` and `Offer`. Google's merchant listing requires name, image, price and currency. Availability is recommended.
- We say nothing about brand, ratings or shipping, because we have no such data. Inventing it breaks Google's rules.
- **A trap:** JSON inside a script tag ends at the first `</script>`, even inside a string. A product name could close the tag and start a script. `asScriptText` writes every `<` as `\u003c`, and a test checks it.
- The browser never runs JSON-LD, so the security policy does not block it and it needs no nonce.

### What went wrong

| Mistake | What happened | Better |
|---|---|---|
| Openverse without a key | 10 searches a day, used up after the first test | Read the limits before the first loop. A key is an account, so ask first |
| Two jobs against Wikimedia at once | Status 429, too many requests | One job at a time, and wait as long as `retry-after` says |
| "maxlag" read as "nothing found" | 25 products got no candidates | An answer with an `error` field is not an empty answer |
| `next/image` in a browser test | `process is not defined` | Keep the plain placeholder in its own file and test that |
| A situation cookie named "constructor" | The lookup would find a key of `Object` and crash | `Object.hasOwn` before reading a key that came from outside |
| Inventory-down test used the mug | Another test had just kept the mug's stock for 10 seconds, so the phone run saw "In stock" | A test that changes the backend uses a product no other test opens |
| Photos deleted, list not updated | The page asked for files that did not exist: 404 | A unit test checks that every listed SKU has a master |
| A security test looked for "the" image | With product photos there were many images | Point the locator at the exact element |

### Proof

- Schema Markup Validator: 0 errors, 0 warnings for the product data. Google's Rich Results Test needs a Google sign-in, so the owner runs it.
- A click from a card starts a view transition (`document.startViewTransition` was called once).

### Interview angle

- "How do you serve images cheaply?" Sizes made ahead of time, `srcset` with `sizes`, preload only what is seen first, a budget per photo. Then the limit of Vercel's free optimizer.
- "Why not stream the stock?" No JavaScript and Google's first-HTML rule. Then the safety net: parallel requests and a short time limit.
- "What is dangerous about JSON-LD?" Closing the script tag from inside a string. Then the fix.
