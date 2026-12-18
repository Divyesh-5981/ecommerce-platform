# 0033. Catalog pages arrive whole, without streaming

**Status:** Accepted, 18 December 2026

**Chosen:** category and search pages have no `loading.tsx` and no Suspense boundary around the products. The server sends the whole page at once.

**Why:** with streaming, the server first sends a skeleton and the products later, hidden. A small script then swaps them in. We found two problems in our own tests:

- **Without JavaScript,** the script never runs. The customer sees the skeleton for ever, while the plan says the catalog must work without JavaScript.
- **"Not found" becomes 200.** The status goes out with the first bytes. When the page learns later that the category does not exist, it can only show the text "not found". Search engines see a normal page.

**Why it stays fast:** products come from our own store for 60 seconds ([0028](0028-our-own-store-for-shared-answers.md)), so most pages need no request to Java at all. Lighthouse measured an LCP of about 1.5 seconds on a slowed-down phone. The budget is 2.5.

**Also considered:** streaming with a skeleton, as the plan said for slow answers.

**The price:** when Java is slow, the customer waits on the old page, with the browser's own loading sign, instead of seeing a skeleton. If that happens often, a skeleton for navigation with JavaScript is possible without breaking the page for everyone else.

**When we look again:** when a page has a slow part that is not needed for the first view. The product page will have one: availability. Streaming is right there, because the page is complete without it.
