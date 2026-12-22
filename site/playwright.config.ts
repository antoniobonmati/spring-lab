import { defineConfig } from '@playwright/test';

const url = 'http://localhost:4700';

export default defineConfig({
  testDir: './e2e',
  use: { baseURL: url },
  projects: [
    { name: 'phone', use: { viewport: { width: 390, height: 844 } } },
    { name: 'desktop', use: { viewport: { width: 1440, height: 900 } } },
  ],
  webServer: { command: 'node e2e/serve.mjs 4700', url },
});
