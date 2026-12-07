# Commands Reference

All project tooling goes through [kit](https://github.com/jordond/kit). The config is
`.kit/kit.config.ts`; the repo's own commands live in `.kit/commands/`.

Install kit once (`bun add -g @jordond/kit`) to get `kit` on your `PATH`; it runs the copy pinned in
`.kit/`. Without the global install, run `.kit/node_modules/.bin/kit` after `cd .kit && bun install`.

`kit --help` lists every command, and `kit <command> --help` its flags. `--dry-run` prints what a
command would run.

---

## Targets

| Target    | Kind     | Dir               | What it is                           |
|-----------|----------|-------------------|--------------------------------------|
| `app`     | `gradle` | `.`               | The KMP apps and shared modules      |
| `server`  | `docker` | `apps/api/server` | The JVM API server                   |
| `worker`  | `worker` | `apps/api/worker` | The Cloudflare Worker API (Kotlin/JS) |
| `website` | `astro`  | `website`         | The marketing website                |

Verbs take target names: `kit build worker`, `kit test app`. With none, every target runs.

---

## Setup

| Command              | Does                                                                              |
|----------------------|-----------------------------------------------------------------------------------|
| `kit init`           | Fresh clone: creates `.env` from `.env.example`, installs dependencies, runs `kit env sync` |
| `kit hooks`          | Copies the hooks in `.kit/hooks/` into `.git/hooks/` (`--output` prints them)     |
| `kit doctor`         | Checks tools, versions and `.env`                                                 |

### Env

`.env` (gitignored) holds every value; `.env.example` lists the keys. `kit env sync` renders
`app-env.properties` (read by Gradle) and `apps/api/worker/.dev.vars` from it. Edit `.env`, never
the rendered files.

| Command                                | Does                                                    |
|----------------------------------------|---------------------------------------------------------|
| `kit env`                              | Adds keys `.env.example` names and `.env` lacks         |
| `kit env sync`                         | Renders `app-env.properties` and the worker's `.dev.vars` |
| `kit env check`                        | Validates `.env` and checks the rendered files for drift |
| `kit env check --workers worker`       | Checks the deployed worker has `FORECAST_API_KEY` (`--env staging` for another environment) |
| `kit env push --target worker`         | Sends `FORECAST_API_KEY` from `.env` to the worker      |

---

## Linting & Formatting

| Command                     | Does                                                                   |
|-----------------------------|------------------------------------------------------------------------|
| `kit lint`                  | `./gradlew spotlessCheck`: ktlint on every module's Kotlin and build scripts |
| `kit lint --staged`         | The same check, only when a staged file belongs to the app             |
| `kit lint --fix`            | Auto-fix (`spotlessApply`)                                             |
| `kit format`                | Auto-fix everything                                                    |
| `kit check`                 | Lint and typecheck every target                                        |

Kotlin is formatted by [Spotless](https://github.com/diffplug/spotless) running
[ktlint](https://github.com/ktlint/ktlint); both versions are pinned in `gradle/libs.versions.toml`
and Gradle downloads them, so there is nothing to install. The config is in the root
`build.gradle.kts`; the rules are in `.editorconfig`.

The same commands also lint and format the TypeScript under `.kit/`.

### `kit commit`

Stages all changes, runs the formatter, re-stages, and commits. Arguments go to `git commit`.

```
kit commit                    # opens editor for commit message
kit commit -m "message"       # inline commit message
```

Uses `--no-verify` since the lint already ran.

---

## Building, testing, running

| Command                    | Does                                                                |
|----------------------------|---------------------------------------------------------------------|
| `kit gradle <args>`        | Runs `./gradlew` with any arguments                                 |
| `kit test app`             | `./gradlew jvmTest`                                                 |
| `kit build app`            | `./gradlew compileDebugKotlin`                                      |
| `kit dev app`              | Runs the desktop app (`./gradlew :apps:desktop:run`)                |
| `kit app run <android\|ios>` | Builds, installs and launches the debug app on a device, emulator or simulator |
| `kit app install <android\|ios>` | Builds and installs without launching (`--no-build`, `--file <apk>`) |
| `kit app build <android\|ios>` | Builds the debug app and prints the artifact path              |
| `kit app uninstall` / `kit app clear` | Removes the app, or wipes its data, on a device          |
| `kit device list` / `kit device boot` | Lists or boots simulators, emulators and devices         |
| `kit lumo <component>`     | Adds a Lumo UI component                                            |
| `kit xcode`                | Opens the Xcode project                                             |
| `kit clean`                | Removes build output                                                |
| `kit cli [args]`           | Builds `:apps:cli:installDist` and runs the SIGO CLI with the arguments |

### API server (JVM)

| Command                             | Does                                                    |
|-------------------------------------|---------------------------------------------------------|
| `kit dev server`                    | Runs the server via Gradle (`PORT=9090 kit dev server` for another port) |
| `kit gradle :apps:api:server:installDist` | Builds the distribution                           |
| `kit server run [--port <port>]`    | Runs the built distribution, building it when missing   |
| `kit build server`                  | Builds the Docker image `sigo-api`                      |
| `kit server docker [--port] [--tag]` | Runs the Docker container                              |

### API worker (Cloudflare)

| Command                              | Does                                                             |
|--------------------------------------|------------------------------------------------------------------|
| `kit build worker`                   | Compiles the Kotlin/JS worker and validates the bundle (`wrangler deploy --dry-run`) |
| `kit dev worker`                     | `kit env sync`, then the Kotlin/JS watcher and `wrangler dev`    |
| `kit test worker`                    | Runs the worker's vitest suite                                   |
| `kit deploy worker [--env <env>]`    | Builds, then deploys to production, or to `staging` / `dev`      |
| `kit wrangler worker <args>`         | Pass-through to the Wrangler CLI in the worker's directory       |
| `kit logs worker`                    | Tails the deployed worker's logs                                 |
| `kit open worker`                    | Opens the worker's Cloudflare dashboard page                     |
| `kit deps`                           | Lists or updates npm dependencies (Wrangler included)            |

`kit dev worker` starts two processes: a Gradle continuous build watching for Kotlin/JS changes, and
the Wrangler dev server. Both stop on `Ctrl+C`. It waits up to 60s for the initial build.

### Website

| Command                             | Does                                            |
|-------------------------------------|-------------------------------------------------|
| `kit dev website`                   | Starts the Astro dev server                     |
| `kit preview website`               | Builds and serves the site locally via Wrangler |
| `kit build website`                 | Builds the site                                 |
| `kit deploy website`                | Builds and deploys to production                |
| `kit deploy website --env staging`  | Builds and deploys to staging                   |

See [Website](website.md) for more about the marketing site.

---

## Releasing

Version names live in `gradle/libs.versions.toml` (`app-android-version`, `app-ios-version`,
`api-server-version`). Build numbers are never committed: they come from the store.

| Command                                                  | Does                                                       |
|----------------------------------------------------------|------------------------------------------------------------|
| `kit version show`                                       | Version names and the last release tags                    |
| `kit version bump <patch\|minor\|major> --platform <p>`  | Edits the TOML, commits and pushes (`--no-push`, `--pr`). `<p>` is `android`, `ios`, `all` or `api` |
| `kit release android --track <track>`                    | Builds, signs and uploads to Play; tags `android/v<version>+<code>` |
| `kit release ios --track <track>`                        | Archives, signs and uploads to TestFlight / the App Store; tags `ios/v<version>+<build>` |
| `kit release api`                                        | Builds and deploys the worker; tags `api/v<version>`       |
| `kit release rollback api`                               | Rolls the worker back to the previous code                 |
| `kit release status`                                     | The latest build per store track                           |

Tracks are `internal`, `alpha`, `beta` and `prod`. Releases run from `main` or a `release/*` branch.
`--dry-run` runs the checks and the build, and never uploads or tags.

The release secrets live in `.env`; `kit release setup android` and `kit release setup ios` create
and store them. See [API Release Guide](api/release.md) for the worker.

---

## Git Hooks

### `pre-commit`

Runs automatically on `git commit` (after `kit hooks`): `kit lint --staged`, which runs the
Spotless check when Kotlin files are staged.

**Source:** `.kit/hooks/pre-commit`

---

## Quick Start

```bash
# 1. Initialize the project (.env, dependencies, rendered env files)
kit init

# 2. Fill in FORECAST_API_KEY in .env, then render it
kit env sync

# 3. Install git hooks
kit hooks
```
