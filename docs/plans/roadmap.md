# Roadmap

The step counts are estimates. One step is one sitting.

| # | Phase | Steps | Group |
|---|---|---|---|
| 1 | Catalog | 11 | Core |
| 2 | Cart with Redis, caching and safe REST calls | 6 | Core |
| 3 | Gateway and Keycloak | 5 | Core |
| 4 | Order and Inventory with Kafka | 7 | Core |
| 5 | Payment, saga and Notification | 6 | Core |
| 6 | Logs, metrics and tracing | 4 | Production |
| 7 | End-to-end tests, contract tests, full pipeline | 4 | Production |
| 8 | Kubernetes on your machine | 5 | Production |
| 9 | AWS | 6 | Production |
| 10 | Interview pack | 4 | Finish |
| 11 | [Storefront](phase-11-storefront.md) | 12 | Extra |
| 12 | AI features | Planned later | Extra |

**Where we are:** phases 1 to 8 and 10 are done, and the storefront has started. We moved Phase 10 before Phase 9. The project can be shown without the cloud, and the free time on AWS is short, so it should start close to the interviews.

## What fits in two weeks

Core is 35 steps, or two to three a day for 14 days. That is a full schedule, and all ten phases do not fit. So the target for a two-week window is **Core**, with interview notes written as we go.

Core alone is a complete story: a customer logs in, fills a cart, orders and pays, and the system recovers when payment fails. The Production group comes next.

If time runs short, cut scope inside a phase. Do not cut tests or understanding.

## AWS without paying

Checked on 15 December 2026.

- New AWS customers get $100 in credits, and can earn up to $100 more.
- On the Free plan there are no charges. It ends after six months or when the credits run out, whichever is first. Then the account closes.
- Anyone who has, or has had, an AWS account is not eligible.

**So do not create an AWS account until Phase 9.** The six months start when you sign up.

In Phase 9 we check which services the Free plan allows and what they cost, then choose. The likely shape is: deploy, record a demo, shut it down. A server running all year is not free.

**Sources:** [AWS plans](https://docs.aws.amazon.com/awsaccountbilling/latest/aboutv2/free-tier-plans.html), [AWS Free Tier FAQ](https://aws.amazon.com/free/free-tier-faqs/)
