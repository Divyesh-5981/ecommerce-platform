/** Budgets: docs/plans/phase-11-storefront.md, section 8. Lighthouse acts as a middle-class phone. */
// Ubuntu does not let this browser build its own sandbox. The only page it opens there is ours.
const chromeFlags = process.env.CI ? '--headless=new --no-sandbox' : '--headless=new';

module.exports = {
  ci: {
    collect: {
      startServerCommand: 'pnpm start',
      startServerReadyPattern: 'Ready in',
      url: ['http://localhost:3000/'],
      numberOfRuns: 5,
      // The default only calculates a slow phone, and ignores the time that our server needs.
      settings: { chromeFlags, throttlingMethod: 'devtools' },
    },
    assert: {
      assertions: {
        'categories:performance': ['error', { minScore: 0.9, aggregationMethod: 'median' }],
        'categories:accessibility': ['error', { minScore: 1 }],
        'categories:best-practices': ['error', { minScore: 0.95 }],
        'categories:seo': ['error', { minScore: 1 }],
        'largest-contentful-paint': [
          'error',
          { maxNumericValue: 2500, aggregationMethod: 'median' },
        ],
        // 563 ms of it are the network of the phone.
        'server-response-time': ['error', { maxNumericValue: 900, aggregationMethod: 'median' }],
        'cumulative-layout-shift': ['error', { maxNumericValue: 0.1 }],
        // It stands in for INP, which needs a real customer. React and Next.js alone need 187 to
        // 245 ms on the pipeline's machine, so this leaves about 100 ms for our own code.
        'total-blocking-time': ['error', { maxNumericValue: 300, aggregationMethod: 'median' }],
      },
    },
    upload: { target: 'filesystem', outputDir: '.lighthouseci/reports' },
  },
};
