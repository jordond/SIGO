// `kit ktlint install`, was scripts/init-ktlint.sh
import { defineCommand, KitError, requireProject, runCapture, runOrThrow } from '@jordond/kit'

const REPO = 'https://github.com/ktlint/ktlint'
const CI_VERSION = '2.0.0'

async function tags(): Promise<string[]> {
  const { code, stdout } = await runCapture(['git', 'ls-remote', '--refs', '--sort=version:refname', '--tags', REPO])
  if (code !== 0) throw new KitError('Unable to list ktlint releases', 'check the network and try again')
  return (
    stdout
      .split('\n')
      .map((line) => line.split('/').slice(2).join('/').replace(/^v/, ''))
      // Stable releases only: a pre-release tag sorts after the release it precedes.
      .filter((tag) => /^\d+\.\d+\.\d+$/.test(tag))
  )
}

export default defineCommand({
  description: 'Install the ktlint binary into .app/ (what `kit lint` and `kit format` run)',
  group: 'Setup',
  cwd: 'root',
  args: {
    update: { type: 'boolean', short: 'u', description: 'Reinstall even when ktlint is already there' },
    'ktlint-version': {
      type: 'string',
      description: `ktlint version, or "latest" (default: latest; ${CI_VERSION} in CI)`,
    },
    ci: { type: 'boolean', description: 'Behave as in CI: pinned version, never auto-update' },
    idea: { type: 'boolean', description: 'Apply the ktlint styles to the Android Studio project' },
  },
  examples:
    'kit ktlint install\nkit ktlint install --ktlint-version 2.0.0\nkit ktlint install --ci --ktlint-version 2.0.0',
  async run(ctx) {
    const { root } = requireProject(ctx)
    const { chmod, mkdir, readFile, writeFile } = await import('node:fs/promises')
    const { existsSync } = await import('node:fs')
    const { join } = await import('node:path')

    const dir = join(root, '.app')
    const binary = join(dir, 'ktlint')
    const versionFile = join(dir, 'ktlint.version')
    const ci = ctx.flags.ci || !!ctx.args.ci
    const explicit = ctx.args['ktlint-version']
    const wanted = explicit ?? (ci ? CI_VERSION : 'latest')

    const resolve = async () => {
      const all = await tags()
      if (wanted === 'latest') {
        const latest = all.at(-1)
        if (!latest) throw new KitError('Unable to fetch the latest ktlint version')
        return latest
      }
      if (!all.includes(wanted)) throw new KitError(`ktlint ${wanted} does not exist`, `see ${REPO}/releases`)
      return wanted
    }

    const installed = existsSync(binary) && existsSync(versionFile) ? (await readFile(versionFile, 'utf8')).trim() : ''
    let install = !!ctx.args.update || !existsSync(binary)
    let version = wanted
    if (!install) {
      if (!installed) {
        // A binary with no version file: reinstall unless CI was given nothing to pin.
        install = !ci || !!explicit
      } else {
        version = await resolve()
        if (installed === version) ctx.log.success(`ktlint ${installed} is already installed`)
        else if (ci) ctx.log.info(`CI: keeping ktlint ${installed} (wanted ${version})`)
        else install = true
      }
    }

    if (install) {
      if (version === 'latest' || version === wanted) version = await resolve()
      const url = `${REPO}/releases/download/${version}/ktlint`
      if (ctx.flags.dryRun) {
        ctx.log.info(`curl -SL -o ${binary} ${url}`)
        return
      }
      await mkdir(dir, { recursive: true })
      await runOrThrow(['curl', '-fSL', '-o', binary, url])
      await chmod(binary, 0o755)
      await writeFile(versionFile, `${version}\n`)
      ctx.log.success(`ktlint ${version} installed to .app/ktlint`)
    }

    if (ctx.args.idea && !ci && !ctx.flags.dryRun) {
      await runOrThrow([binary, 'applyToIDEAProject', '-y'], { cwd: root })
      ctx.log.info('Restart Android Studio for the styles to take effect')
    }
  },
})
