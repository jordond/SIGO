// `kit worker watch`, was `./sigo api:worker dev`. `kit dev worker` runs this after `kit env sync`.
import { defineCommand, KitError, requireProject, runInteractive } from '@jordond/kit'

const OUTPUT = 'apps/api/worker/build/compileSync/js/main/productionExecutable/kotlin/index.mjs'
const MAX_WAIT_SECONDS = 60

export default defineCommand({
  description: 'Recompile the Kotlin/JS worker on change and run wrangler dev',
  group: 'Develop',
  examples: 'kit dev worker',
  async run(ctx) {
    const { root } = requireProject(ctx)
    const { existsSync } = await import('node:fs')
    const { join } = await import('node:path')
    const task = ':apps:api:worker:compileProductionExecutableKotlinJs'
    if (ctx.flags.dryRun) {
      ctx.log.info(`./gradlew ${task} --quiet --continuous & pnpm exec wrangler dev`)
      return
    }

    ctx.log.step('Starting Kotlin/JS build watcher...')
    const gradle = Bun.spawn(['./gradlew', task, '--quiet', '--continuous'], {
      cwd: root,
      stdin: 'ignore',
      stdout: 'inherit',
      stderr: 'inherit',
    })
    const stop = () => {
      if (gradle.exitCode === null) gradle.kill('SIGTERM')
    }
    process.on('exit', stop)

    try {
      for (let waited = 0; !existsSync(join(root, OUTPUT)); waited++) {
        if (waited >= MAX_WAIT_SECONDS || gradle.exitCode !== null) {
          throw new KitError(
            `Initial Kotlin/JS build failed or timed out after ${MAX_WAIT_SECONDS}s`,
            'check the Gradle output above',
          )
        }
        await Bun.sleep(1000)
      }
      ctx.log.success('Initial build complete; starting wrangler dev (Ctrl-C stops both)')
      process.exitCode = await runInteractive(['pnpm', 'exec', 'wrangler', 'dev'], {
        cwd: join(root, 'apps/api/worker'),
      })
    } finally {
      stop()
    }
  },
})
