import { defineConfig } from '@jordond/kit'

const ktlint = ".app/ktlint --relative --reporter=plain '**/*.kt' '**/*.kts' '!**/build/**' '!**/generated/**'"

export default defineConfig({
  name: 'sigo',
  gradle: { root: '.' },
  versions: {
    file: 'gradle/libs.versions.toml',
    keys: { ios: 'app-ios-version', android: 'app-android-version', api: 'api-server-version' },
  },
  targets: {
    app: {
      kind: 'gradle',
      dir: '.',
      paths: ['apps/android', 'apps/ios', 'apps/desktop', 'apps/cli', 'core', 'feature', 'test', 'buildLogic', 'gradle'],
      lint: false,
      format: false,
      test: 'jvmTest',
      build: 'compileDebugKotlin',
    },
    server: {
      kind: 'docker',
      dir: 'apps/api/server',
      paths: ['core', 'buildLogic', 'gradle'],
      build: 'docker build -f Dockerfile -t sigo-api ../../..',
      dev: '../../../gradlew -p ../../.. :apps:api:server:run',
    },
    worker: {
      kind: 'worker',
      dir: 'apps/api/worker',
      envs: ['staging', 'dev'],
      paths: ['core', 'buildLogic', 'gradle'],
      deploy: { before: ['build worker'] },
      build: [
        '../../../gradlew -p ../../.. :apps:api:worker:compileProductionExecutableKotlinJs',
        'pnpm exec wrangler deploy --dry-run --outdir dist',
      ],
    },
    website: { kind: 'astro', dir: 'website', envs: ['staging'] },
  },
  workspace: {
    lint: ktlint,
    format: [`${ktlint} -F`, 'shfmt -w -i 4 scripts/'],
  },
  env: {
    outputs: {
      'app-env.properties': {
        pick: ['USE_DIRECT_API', 'ENABLE_INTERNAL_SETTINGS', 'APP_BACKEND_URL', 'FORECAST_API_KEY'],
      },
      'apps/api/worker/.dev.vars': { pick: ['FORECAST_API_KEY'] },
    },
    workerSecrets: { worker: ['FORECAST_API_KEY'] },
  },
  app: {
    ios: { bundleId: 'now.shouldigooutside', project: 'apps/ios/iosApp.xcodeproj', scheme: 'iosApp' },
    android: { packageName: 'now.shouldigooutside', module: ':apps:android' },
  },
})
