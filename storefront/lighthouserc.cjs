/** Budgets: docs/plans/phase-11-storefront.md, section 8. Lighthouse acts as a middle-class phone. */
// Ubuntu does not let this browser build its own sandbox. The only page it opens there is ours.
const chromeFlags = process.env.CI ? '--headless=new --no-sandbox' : '--headless=new';

const budgets = {
  'categories:performance': ['error', { minScore: 0.9, aggregationMethod: 'median' }],
  'categories:accessibility': ['error', { minScore: 1 }],
  'categories:best-practices': ['error', { minScore: 0.95 }],
  'categories:seo': ['error', { minScore: 1 }],
  'largest-contentful-paint': ['error', { maxNumericValue: 2500, aggregationMethod: 'median' }],
  // 563 ms of it are the network of the phone.
  'server-response-time': ['error', { maxNumericValue: 900, aggregationMethod: 'median' }],
  'cumulative-layout-shift': ['error', { maxNumericValue: 0.1 }],
  // It stands in for INP, which needs a real customer. React and Next.js alone need 187 to
  // 245 ms on the pipeline's machine, so this leaves about 100 ms for our own code.
  'total-blocking-time': ['error', { maxNumericValue: 300, aggregationMethod: 'median' }],
};

// Every weighted rule of the category "seo" except is-crawlable, as of Lighthouse in lhci 0.17.
const OTHER_SEARCH_ENGINE_RULES = [
  'document-title',
  'meta-description',
  'http-status-code',
  'link-text',
  'crawlable-anchors',
  'hreflang',
];

module.exports = {
  ci: {
    collect: {
      // Port 4310 as in the Playwright tests, away from a development server on 3000.
      startServerCommand: 'pnpm start --port 4310',
      startServerReadyPattern: 'Ready in',
      url: [
        'http://localhost:4310/',
        'http://localhost:4310/c/books',
        'http://localhost:4310/search?q=lamp',
        // Knots You Will Use. The pretend API gives the example products fixed ids.
        'http://localhost:4310/products/0190a000-0000-7000-8000-000000000010',
      ],
      numberOfRuns: 5,
      // The default only calculates a slow phone, and ignores the time that our server needs.
      settings: { chromeFlags, throttlingMethod: 'devtools' },
    },
    assert: {
      assertMatrix: [
        { matchingUrlPattern: '^(?!.*/search)', assertions: budgets },
        {
          // Result pages say noindex on purpose. Every other rule for search engines still applies.
          matchingUrlPattern: '/search',
          assertions: {
            ...budgets,
            'categories:seo': 'off',
            ...Object.fromEntries(
              OTHER_SEARCH_ENGINE_RULES.map((rule) => [rule, ['error', { minScore: 1 }]]),
            ),
          },
        },
      ],
    },
    upload: { target: 'filesystem', outputDir: '.lighthouseci/reports' },
  },
};
