/** Budgets: docs/plans/phase-11-storefront.md, section 8. Lighthouse acts as a middle-class phone. */
module.exports = {
  ci: {
    collect: {
      startServerCommand: 'pnpm start',
      startServerReadyPattern: 'Ready in',
      url: ['http://localhost:3000/'],
      numberOfRuns: 5,
      // The default only calculates a slow phone, and ignores the time that our server needs.
      settings: { chromeFlags: '--headless=new', throttlingMethod: 'devtools' },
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
        // It stands in for INP, which needs a real customer.
        'total-blocking-time': ['error', { maxNumericValue: 200, aggregationMethod: 'median' }],
      },
    },
    upload: { target: 'filesystem', outputDir: '.lighthouseci/reports' },
  },
};
