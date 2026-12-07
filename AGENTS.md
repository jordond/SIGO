<!-- kit:start -->
## Commands: use `kit`

This repo is driven by [kit](https://github.com/jordond/kit). Build, test and lint with `kit`, never with `./gradlew` directly: kit picks the tool, runs it in the right directory and applies this repo's config.

| Task | Command |
| --- | --- |
| Build | `kit build` |
| Test | `kit test` |
| Build one module, one platform | `kit build -m <module> -p <platform>` |
| Test one module, one platform | `kit test -m <module> -p <platform>` |
| Lint and typecheck | `kit check` (`kit check --fix` applies the fixes) |
| Only what this branch changed | `kit check --affected`, `kit test --affected` |
| Run a target | `kit dev <target>` |
| Anything else in `./gradlew` | `kit gradle <args>` |

- Targets: `app` (gradle), `server` (docker), `worker` (worker), `website` (astro). Name them to narrow a run: `kit test app`.
- `-m` and `-p` repeat (`-m core -m data -p jvm`). Platforms are named as the build tool names them: `jvm`, `android`, `iosSimulatorArm64`, `wasmJs`.
- Arguments after `--` go to the underlying tool: `kit test -- <tool arguments>`.
- `--dry-run` prints the commands without running them; `--json` writes one JSON document to stdout.
- `kit --help` and `kit <command> --help` list everything else.
- A new repeatable task (a script, a multi-step command) is a kit command, not a standalone script: `.kit/commands/<name>.ts` adds `kit <name>` (see [repo commands](https://github.com/jordond/kit/blob/main/docs/commands.md)). A script file is fine only for a one-off, deleted once it has run.
- When `kit` is not on PATH, run `./.kit/node_modules/.bin/kit`.

_kit writes this block (`kit agents sync`); edit outside the markers._
<!-- kit:end -->
