// `kit lumo <component>`, was `./sigo add`
import { defineCommand, KitError, ExitCode, requireProject, runOrThrow } from '@jordond/kit'

export default defineCommand({
  description: 'Add a Lumo UI component',
  group: 'Develop',
  args: {
    component: { type: 'positional', description: 'The component to add', required: true },
  },
  examples: 'kit lumo Button',
  async run(ctx) {
    const { root } = requireProject(ctx)
    const components = ctx.positionals
    if (components.length === 0)
      throw new KitError('No component name provided', 'kit lumo <component>', ExitCode.usage)
    const cmd = ['./gradlew', 'lumo', '--no-configuration-cache', '--add', ...components, ...ctx.rest]
    if (ctx.flags.dryRun) {
      ctx.log.info(cmd.join(' '))
      return
    }
    await runOrThrow(cmd, { cwd: root })
  },
})
