// `kit hooks`, was scripts/init-hooks.sh
import { defineCommand, requireProject } from '@jordond/kit'

export default defineCommand({
  description: 'Install the git hooks from .kit/hooks into .git/hooks',
  group: 'Setup',
  args: {
    output: { type: 'boolean', description: 'Print each hook as it is installed' },
  },
  examples: 'kit hooks\nkit hooks --output',
  async run(ctx) {
    const { root } = requireProject(ctx)
    const { chmod, copyFile, mkdir, readdir, readFile } = await import('node:fs/promises')
    const { join } = await import('node:path')

    const source = join(root, '.kit/hooks')
    const target = join(root, '.git/hooks')
    for (const name of await readdir(source)) {
      ctx.log.info(`${ctx.flags.dryRun ? 'would install' : 'installing'} ${name} to .git/hooks`)
      if (ctx.args.output) ctx.log.dim(await readFile(join(source, name), 'utf8'))
      if (ctx.flags.dryRun) continue
      await mkdir(target, { recursive: true })
      await copyFile(join(source, name), join(target, name))
      await chmod(join(target, name), 0o755)
    }
  },
})
