// `kit commit`, was `./sigo commit`
import { defineCommand, kitArgv, requireProject, runOrThrow } from '@jordond/kit'

export default defineCommand({
  description: 'Stage everything, fix the staged files, and commit (arguments go to git commit)',
  group: 'Develop',
  passthrough: true,
  examples: 'kit commit -m "your message"\nkit commit',
  async run(ctx) {
    const { root } = requireProject(ctx)
    await runOrThrow(['git', 'add', '--all'], { cwd: root })
    await runOrThrow(kitArgv('lint', '--staged', '--fix'), { cwd: root })
    await runOrThrow(['git', 'add', '--all'], { cwd: root })
    await runOrThrow(['git', 'commit', '--no-verify', ...ctx.rest], { cwd: root })
  },
})
