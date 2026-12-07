// `kit server run`, was `./sigo api:server run`
import { defineCommand, requireProject, runInteractive, runOrThrow } from '@jordond/kit'

export default defineCommand({
  description: 'Run the built JVM API server distribution (builds it when missing)',
  group: 'Develop',
  args: {
    port: { type: 'string', default: '8080', description: 'Port the server listens on' },
  },
  examples: 'kit server run\nkit server run --port 9090',
  async run(ctx) {
    const { root } = requireProject(ctx)
    const { existsSync } = await import('node:fs')
    const { join } = await import('node:path')
    const binary = join(root, 'apps/api/server/build/install/server/bin/server')
    if (ctx.flags.dryRun) {
      ctx.log.info(`PORT=${ctx.args.port} ${binary}`)
      return
    }
    if (!existsSync(binary)) {
      ctx.log.info('Distribution not found. Building...')
      await runOrThrow(['./gradlew', ':apps:api:server:installDist'], { cwd: root })
    }
    process.exitCode = await runInteractive([binary], { cwd: root, env: { PORT: ctx.args.port } })
  },
})
