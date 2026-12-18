# 0034. Product photos live in the storefront and are sized when we build

**Status:** Accepted, 18 December 2026

**Chosen:** one master photo per example product, 1200 x 1500 pixels, in `storefront/photo-masters/`, named by the product's SKU. `pnpm build` makes four widths (320, 640, 800 and 960) of two views (the whole photo and a close-up) as WebP files. A custom loader for `next/image` points each width at its file. The source of every photo is in `photo-sources.json`.

**Why the storefront and not Catalog:** the backend has no field for photos. Adding one changes the API contract of an approved, finished backend. For a demo with 64 fixed products, a list keyed by SKU is enough. Products added later have no photo and keep the drawn placeholder.

**LEARNING SHORTCUT:** a real shop stores photos in object storage, such as S3, and Catalog returns their addresses. Then a shop worker can add a photo without a new release.

**Why we make the sizes ourselves:** Vercel's free plan makes 5,000 image sizes a month. After that, new photos fail with status 402 and show only their alt text (Vercel docs, updated 12 November 2026). Our own files cost nothing, work on any host, AWS included, and have a known size. A test checks that none is over 120 KB.

**Results:** 59 of 64 products have a photo. Five keep the drawn placeholder: no CC0 photo matched, or the only one showed a brand. The product page's LCP on a slowed phone is about 2.3 seconds, inside the budget of 2.5.

**Where the photos come from:** Wikimedia Commons, only files marked CC0. CC0 asks for no credit, but we keep the record anyway. We first tried Openverse. Without a registered key it allows 10 searches a day, and a key is an account. Every chosen photo was looked at: no faces, and no logo as the subject. The map is a scan of an old print, also CC0.

**The price:** the masters add about 10 MB to the repository. Photos that are too busy to fit the budget, such as snow in trees, stop the build, and we choose a calmer one. Photos show a thing like the product, not the product itself. The close-up is a part of the same photo, not a second photo.

**Also considered:**
- `next/image` with Vercel's optimizer. Less code, but a monthly limit that breaks photos silently.
- Drawn pictures only. Free and small, but a shop without photos never looks real (plan, question 5).
