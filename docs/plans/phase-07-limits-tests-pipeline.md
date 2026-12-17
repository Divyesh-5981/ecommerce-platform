# Phase 7: Request limits, contract tests, end-to-end tests and the full pipeline

**Goal:** one caller cannot take the shop from the others, and a change that breaks another service never reaches `main`.

**Design:** [request-limits.md](../architecture/request-limits.md) and [testing.md](../architecture/testing.md)

| Step | What we add | What you learn |
|---|---|---|
| 7.1 | Limits per customer and per address in the gateway | Token buckets, shared counters, and what to do when the protection itself fails |
| 7.2 | Contract tests for 3 REST calls and 10 messages | Why green tests on both sides can still mean a broken shop |
| 7.3 | Five journeys through the whole shop, and a shorter smoke test | What belongs in an end-to-end test, and what does not |
| 7.4 | Image scan, contract check, weekly run | What a pipeline must prove before we trust it |
| 7.5 | Failure tests | Each check must fail when it should |

## Not in this phase

- **Publishing the images.** Nobody downloads them yet. This comes with the deployment in Phase 9.
- **Tests in a browser.** They come with the storefront.
- **A load test in the pipeline.** GitHub's machines are too different from day to day. We measure on one machine and write the numbers down.
