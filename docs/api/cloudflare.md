# Cloudflare Worker API

Located in the [`./apps/api/worker`](../../apps/api/worker) directory.

The worker is the `worker` target in `.kit/kit.config.ts`. `kit init` installs its node
dependencies (pnpm); the kit commands below also install them when they are missing.

### Deploying

Before deploying to your Cloudflare account:

1. Update [`wrangler.json`](../../apps/api/worker/wrangler.json) with your domain routes
    - **Note:** If your domain's DNS nameservers are **not** Cloudflare, you'll need to set up the
      worker with your domain separately
2. Log in to Wrangler: `kit wrangler worker login`
3. Set the `FORECAST_API_KEY` secret: put it in `.env`, then `kit env push --target worker`
   (`kit env check --workers worker` checks the deployed worker has it)

Deploy:

```shell
kit deploy worker
```

This builds the project (`kit build worker`) and deploys the `apps/api/worker` module to Cloudflare.

The API will be available at:

`https://your-domain.com/forecast?lat=123&lon=321`

All requests require an `X-Client-ID` header with a valid UUID. The server returns 400 if it is
missing. See [JVM Server API - Required Headers](server.md#required-headers) for details.

### Developing

Start the dev server with file watching:

```shell
kit dev worker
```

This renders `.dev.vars` from `.env` (`kit env sync`) first. Gradle re-compiles on source changes and Wrangler picks them up automatically.

**Note:** You might see a Wrangler error about missing files on first start. Wait for the initial
build to finish.

### Environments

Deploy to staging or dev with `--env`:

```shell
# Deploy to staging
kit deploy worker --env staging

# Deploy to dev
kit deploy worker --env dev
```

The worker will be available at `https://api.shouldigooutside.now` (or `dev`/
`staging.api.shouldigooutside.now`).

### Releasing

For versioned releases (bump, build, deploy, tag), use the release commands instead:

```shell
kit version bump patch --platform api
kit release api
```

See [API Release Guide](release.md) for the full workflow.

### Misc

Wrangler is installed to `apps/api/worker/node_modules`. Run it through kit:

```shell
kit wrangler worker <command>
```
