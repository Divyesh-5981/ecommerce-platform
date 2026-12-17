# 0023. A content security policy with a nonce

**Status:** Accepted, 17 December 2026

**Chosen:** each answer carries a content security policy, or CSP, with a new random number. This number is called a nonce. The browser runs only scripts that carry it.

**Also considered:** allowing all inline scripts with `'unsafe-inline'`, or a list of hashes that is made while building.

**Why:** Next.js puts small scripts directly into the page. With `'unsafe-inline'` they run, but so does the script of an attacker. Then the policy protects nobody. Next.js can also make hashes, but [its guide](https://nextjs.org/docs/app/guides/content-security-policy) still calls that experimental.

**The price:** the nonce is different for each request, so no page can be built in advance. Each page is put together when somebody asks for it. We pay with a little server time. The data behind the pages is cached, so a visit to the product list does not mean a call to Java.

**What we give up for now:** Cache Components, a feature of Next.js that sends a finished frame of the page at once. The frame is stored and shared, but a nonce belongs to one visitor. Today, a visitor can even get the nonce of somebody else ([issue 103463](https://github.com/vercel/next.js/issues/103463)). If that changes, we look again.

**One loose place:** `style-src-attr 'unsafe-inline'`. Our animations write positions into `style` attributes. Such an attribute cannot run code. Inline `<style>` blocks still need the nonce.
