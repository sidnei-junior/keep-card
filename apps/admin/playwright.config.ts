import { defineConfig, devices } from "@playwright/test";

const port = 3100;
const mockApiPort = 3199;
const realApi = process.env.E2E_API_BASE_URL;

export default defineConfig({
  testDir: "./e2e",
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 1 : 0,
  reporter: process.env.CI ? [["github"], ["html", { open: "never" }]] : "list",
  use: {
    baseURL: `http://localhost:${port}`,
    trace: "retain-on-failure",
  },
  projects: [{ name: "chromium", use: { ...devices["Desktop Chrome"] } }],
  webServer: [
    ...(realApi
      ? []
      : [
          {
            command: "node e2e/mock-api.mjs",
            url: `http://localhost:${mockApiPort}/actuator/health`,
            reuseExistingServer: !process.env.CI,
            env: { MOCK_API_PORT: String(mockApiPort) },
          },
        ]),
    {
      command: `npm run build && npx next start -p ${port}`,
      url: `http://localhost:${port}/login`,
      reuseExistingServer: !process.env.CI,
      timeout: 180_000,
      env: { API_BASE_URL: realApi ?? `http://localhost:${mockApiPort}` },
    },
  ],
});
