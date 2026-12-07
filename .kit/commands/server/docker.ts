// `kit server docker`, was `./sigo api:server docker run`
import { defineCommand, runInteractive } from '@jordond/kit'

export default defineCommand({
  description: 'Run the API server Docker image (build it with `kit build server`)',
  group: 'Develop',
  args: {
    port: { type: 'string', default: '8080', description: 'Host port to bind' },
    tag: { type: 'string', default: 'sigo-api', description: 'Image tag to run' },
  },
  examples: 'kit server docker\nkit server docker --port 9090',
  async run(ctx) {
    const cmd = ['docker', 'run', '-p', `${ctx.args.port}:8080`, ctx.args.tag]
    if (ctx.flags.dryRun) {
      ctx.log.info(cmd.join(' '))
      return
    }
    process.exitCode = await runInteractive(cmd)
  },
})
