import { defineConfig, devices } from '@playwright/test';

const isPipeline = Boolean(process.env['CI']);
// Not 3000, so the tests never talk to a development server, and not a port of compose.yaml.
const port = 4310;
const address = `http://localhost:${port}`;

export default defineConfig({
  testDir: 'e2e',
  fullyParallel: true,
  forbidOnly: isPipeline,
  // A test that needs a second try is broken. We repair it and do not hide it.
  retries: 0,
  reporter: isPipeline ? [['github'], ['html', { open: 'never' }]] : 'list',
  use: { baseURL: address, trace: 'retain-on-failure' },
  // Fonts look a little different on every system, so screenshots are compared only in Linux.
  // "pnpm visual" runs them in the same Docker image as the pipeline.
  snapshotPathTemplate: '{testDir}/screenshots/{arg}{ext}',
  projects: [
    { name: 'desktop', use: devices['Desktop Chrome'], testIgnore: '*.visual.ts' },
    { name: 'phone', use: devices['Pixel 7'], testIgnore: '*.visual.ts' },
    { name: 'visual', use: devices['Desktop Chrome'], testMatch: '*.visual.ts' },
  ],
  webServer: {
    command: `pnpm start --port ${port}`,
    url: address,
    reuseExistingServer: !isPipeline,
  },
});
