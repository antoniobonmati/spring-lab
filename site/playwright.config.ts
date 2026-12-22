import { defineConfig } from '@playwright/test';

// The three levels are written at the same time; each one tests its own port (S13).
const port = Number(process.env['E2E_PORT']) || 4700;
const url = `http://localhost:${port}`;

export default defineConfig({
  testDir: './e2e',
  use: { baseURL: url },
  projects: [
    { name: 'phone', use: { viewport: { width: 390, height: 844 } } },
    { name: 'desktop', use: { viewport: { width: 1440, height: 900 } } },
  ],
  webServer: { command: `node e2e/serve.mjs ${port}`, url },
});
