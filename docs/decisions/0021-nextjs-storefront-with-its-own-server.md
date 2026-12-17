# 0021. A Next.js storefront that keeps the login on its server

**Status:** Accepted, 17 December 2026

**Chosen:** [Next.js](https://nextjs.org/) 16.5 with React 19.3. The browser talks only to the storefront, and the storefront talks to our gateway. This is called Backend for Frontend, or BFF.

**Also considered:** TanStack Start, React Router and Astro. For the login: tokens in the browser, as many single-page apps do.

**Why a server of its own:** a token in the browser can be stolen by any script that gets into the page. [RFC 10017](https://www.rfc-editor.org/rfc/rfc10017) recommends the BFF for apps with personal data. The browser gets only an encrypted cookie that scripts cannot read. There are two more gains: the phone sends one request and not five, and we need no CORS.

**Why Next.js:** components that run only on the server are stable there, and most employers ask for it. Our Java services do not limit the choice, because any of the four can call them.

**The price:**

- Next.js had a security release in almost every month since July. We must update fast.
- It is one more server to run, and it must never be the only place that checks a permission. Java checks again.

**How we keep it tidy:** one folder for each feature. Other folders may import only its `index.ts`, and `shared` never imports a feature. The linter checks this, as ArchUnit does in Java.
