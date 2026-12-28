import { defineConfig, devices } from '@playwright/test';

/**
 * End-to-end tests: the real front and back, on a throwaway PostgreSQL started by Testcontainers
 * (TestBackApplication). Needs Docker. Ports differ from the usual 4200 and 8081, so the tests can
 * run while the app is open, and never touch the local database.
 */
export default defineConfig({
  testDir: './e2e',
  forbidOnly: !!process.env['CI'],
  // The tests share one database.
  workers: 1,
  reporter: 'list',
  use: {
    baseURL: 'http://localhost:4300',
    trace: 'retain-on-failure',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
  webServer: [
    {
      name: 'back',
      command: 'mvn -q spring-boot:test-run',
      cwd: '../back',
      env: { SERVER_PORT: '8181' },
      url: 'http://localhost:8181/users/ping',
      timeout: 120_000,
      gracefulShutdown: { signal: 'SIGTERM', timeout: 10_000 },
    },
    {
      name: 'front',
      command: 'npx ng serve --configuration e2e',
      url: 'http://localhost:4300',
      timeout: 120_000,
    },
  ],
});
