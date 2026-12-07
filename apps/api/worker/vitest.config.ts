import { mkdirSync, readFileSync, writeFileSync } from "node:fs";
import { resolve } from "node:path";
import { cloudflareTest } from "@cloudflare/vitest-plugin";
import { defineConfig } from "vitest/config";

// The plugin always adds this flag to the test runner, and workerd rejects a flag that is
// listed twice, so the tests run against a copy of wrangler.json without it.
const RUNNER_FLAG = "no_handle_cross_request_promise_resolution";

function testWranglerConfig(): string {
  const { env: _env, $schema: _schema, ...config } = JSON.parse(readFileSync("./wrangler.json", "utf8"));
  const directory = resolve("node_modules/.cache/vitest");
  const path = resolve(directory, "wrangler.json");

  mkdirSync(directory, { recursive: true });
  writeFileSync(
    path,
    JSON.stringify({
      ...config,
      main: resolve(config.main),
      compatibility_flags: config.compatibility_flags.filter((flag: string) => flag !== RUNNER_FLAG),
    }),
  );

  return path;
}

export default defineConfig({
  plugins: [
    cloudflareTest({
      wrangler: { configPath: testWranglerConfig() },
      miniflare: {
        bindings: {
          FORECAST_API_KEY: "test-api-key",
        },
      },
    }),
  ],
});
