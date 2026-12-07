# API Worker Release Guide

The API worker runs on [Cloudflare Workers](https://developers.cloudflare.com/workers/). Releases
go through two kit commands: `kit version bump` changes the version, and `kit release api` builds,
deploys and tags it.

## Prerequisites

Before your first release:

1. **Install dependencies:** `kit init`
2. **Log in to Wrangler:** `kit wrangler worker login`
3. **Set the Cloudflare secret:** put `FORECAST_API_KEY` in `.env`, then `kit env push --target worker`

See [Cloudflare Worker setup](cloudflare.md) for details.

## Quick Start

```shell
# Patch bump (1.0.0 → 1.0.1): edits the TOML, commits, pushes
kit version bump patch --platform api

# Build, deploy to production, tag api/v1.0.1
kit release api
```

## How It Works

1. **Version bump** — `kit version bump <patch|minor|major> --platform api` updates
   `api-server-version` in `gradle/libs.versions.toml`, commits `chore(release): …` and pushes
   (`--no-push` commits only, `--pr` opens a pull request). This value is read by the Gradle build
   to generate `Version.kt`, which the worker serves at `GET /`.
2. **Build** — `kit release api` runs `kit build worker`: compiles the Kotlin/JS worker via Gradle
   and validates the bundle.
3. **Deploy** — runs `kit deploy worker`, which deploys to production.
4. **Tag** — creates and pushes `api/v<version>`.

Releases run from `main` or a `release/*` branch.

## Environments

The worker is deployed to three Cloudflare environments configured in
[`wrangler.json`](../../apps/api/worker/wrangler.json):

| Environment | URL                                        | Command                           |
|-------------|--------------------------------------------|-----------------------------------|
| `prod`      | `https://api.shouldigooutside.now`         | `kit deploy worker`               |
| `staging`   | `https://staging.api.shouldigooutside.now` | `kit deploy worker --env staging` |
| `dev`       | `https://dev.api.shouldigooutside.now`     | `kit deploy worker --env dev`     |

`kit release api` always deploys to production; `staging` and `dev` are deployed with `kit deploy`
and are not tagged. Pushes to `main` that touch the worker deploy to staging through
`.github/workflows/deploy-api-staging.yml`.

## Version Endpoint

After deploying, verify the release by hitting the root endpoint:

```shell
curl -H "Origin: https://shouldigooutside.now" https://api.shouldigooutside.now/
```

The response includes the version name, build code, and git SHA:

```json
{
  "data": {
    "version": {
      "name": "1.0.1",
      "code": 1,
      "sha": "abc1234"
    }
  }
}
```

## Common Workflows

### Production release

```shell
kit version bump patch --platform api
kit release api
```

### Test on staging first, then release

```shell
# Deploy the working tree to staging, no version change
kit deploy worker --env staging

# When ready, bump and release to prod
kit version bump patch --platform api
kit release api
```

### Dry run to preview

```shell
kit release api --dry-run
```

### Roll back

```shell
kit release rollback api
```

Rolls the worker back to the last deployment with different code. Tags are left alone.
