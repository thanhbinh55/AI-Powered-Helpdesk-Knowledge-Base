import { defineConfig } from '@playwright/test';

export default defineConfig({
  testDir: './tests/knowledge',
  testIgnore: process.env.KNOWLEDGE_REAL_API ? '**/knowledge.spec.ts' : '**/real-api.spec.ts',
  outputDir: process.env.KNOWLEDGE_REAL_API ? './test-results/real-api' : './test-results/fixtures',
  workers: 1,
  forbidOnly: !!process.env.CI,
  reporter: 'list',
  use: {
    baseURL: process.env.KNOWLEDGE_E2E_BASE_URL || 'http://127.0.0.1:4173',
    viewport: { width: 1440, height: 900 },
    screenshot: 'only-on-failure',
    trace: 'retain-on-failure',
  },
  webServer: {
    command: 'npm run dev -- --host 127.0.0.1 --port 4173 --strictPort',
    url: 'http://127.0.0.1:4173',
    reuseExistingServer: !process.env.CI,
  },
});
