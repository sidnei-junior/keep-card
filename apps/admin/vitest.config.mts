import react from "@vitejs/plugin-react";
import { fileURLToPath } from "node:url";
import { defineConfig } from "vitest/config";

const minimumCoverage = 80;

export default defineConfig({
  plugins: [react()],
  resolve: {
    alias: { "@": fileURLToPath(new URL("./src", import.meta.url)) },
  },
  test: {
    environment: "jsdom",
    setupFiles: ["./vitest.setup.ts"],
    include: ["src/**/*.test.{ts,tsx}"],
    coverage: {
      provider: "v8",
      include: ["src/lib/**", "src/components/**", "src/proxy.ts", "src/app/**/actions.ts"],
      thresholds: {
        lines: minimumCoverage,
        functions: minimumCoverage,
        branches: minimumCoverage,
        statements: minimumCoverage,
      },
    },
  },
});
