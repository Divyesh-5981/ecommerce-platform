import { defineConfig, devices } from '@playwright/test';

const isPipeline = Boolean(process.env['CI']);
const address = 'http://localhost:3000';

export default defineConfig({
  testDir: 'e2e',
  fullyParallel: true,
  forbidOnly: isPipeline,
  // A test that needs a second try is broken. We repair it and do not hide it.
  retries: 0,
  reporter: isPipeline ? [['github'], ['html', { open: 'never' }]] : 'list',
  use: { baseURL: address, trace: 'retain-on-failure' },
  projects: [
    { name: 'desktop', use: devices['Desktop Chrome'] },
    { name: 'phone', use: devices['Pixel 7'] },
  ],
  webServer: {
    command: 'pnpm start',
    url: address,
    reuseExistingServer: !isPipeline,
  },
});
