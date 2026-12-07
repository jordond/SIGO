// `kit cli [args]`, was scripts/cli.sh
import { defineCommand, requireProject, run, runOrThrow } from '@jordond/kit'

export default defineCommand({
  description: 'Build and run the CLI version of SIGO (arguments pass through)',
  group: 'Develop',
  passthrough: true,
  examples: 'kit cli\nkit cli --help',
  async run(ctx) {
    const { root } = requireProject(ctx)
    const { join } = await import('node:path')
    ctx.log.info('Building...')
    await runOrThrow(['./gradlew', '--quiet', ':apps:cli:installDist'], { cwd: root, separate: true })
    process.exitCode = await run([join(root, 'apps/cli/build/install/sigo/bin/sigo'), ...ctx.rest])
  },
})
