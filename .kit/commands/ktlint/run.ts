// `kit ktlint run`, was scripts/ktlint.sh. `kit lint` and `kit format` run this through `workspace`.
import { defineCommand, ExitCode, KitError, requireProject, run } from '@jordond/kit'

const ALL = ['**/*.kt', '**/*.kts', '!**/build/**', '!**/generated/**']

export default defineCommand({
  description: 'Run ktlint on the given Kotlin files, or on every Kotlin file when none are given',
  group: 'Quality',
  passthrough: true,
  examples: 'kit lint\nkit lint --staged --fix\nkit ktlint run -F path/to/File.kt',
  async run(ctx) {
    const { root } = requireProject(ctx)
    const { existsSync } = await import('node:fs')
    const { join } = await import('node:path')

    const ktlint = join(root, '.app/ktlint')
    if (!existsSync(ktlint)) {
      throw new KitError('.app/ktlint not found', 'run `kit ktlint install`', ExitCode.precondition)
    }

    const flags = ctx.rest.filter((arg) => arg.startsWith('-'))
    const files = ctx.rest.filter((arg) => !arg.startsWith('-'))
    const kotlin = files.filter((file) => /\.kts?$/.test(file))
    // `--staged` hands over every staged file: nothing to do when none of them is Kotlin.
    if (files.length > 0 && kotlin.length === 0) return

    const patterns = files.length > 0 ? kotlin : ALL
    process.exitCode = await run([ktlint, '--relative', '--reporter=plain', ...flags, ...patterns], { cwd: root })
  },
})
