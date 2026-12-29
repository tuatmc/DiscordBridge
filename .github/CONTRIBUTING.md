# Contributing

The target branch depends on what you change.

| Change | Target |
| --- | --- |
| Everything that can change a jar (`core/`, `Fabric/`, `Forge/`, `NeoForge/`, `gradle/`, `*.gradle.kts`, `licenses/`), and docs changed together with it | `dev` |
| Everything else (`.github/`, `scripts/`, docs, `renovate.json`, `mise.toml`) | `main` |

- Branch from the target branch. With `gh pr create`, pass `--base dev`, because the default is `main`
- If you change the target of a PR, close it and open it again. The change alone does not run CI, and the old result stays
- New loaders and Minecraft versions are opened and merged by bots. You do not need to open them
- Maintainers decide the versions of the jars. Do not change `version` in a PR
- Write issues, PRs, commit messages and comments in English
- CI on a PR from outside the organization runs only after a maintainer approves it
- For the development environment, the layout of the code and the rules, see [development.md](../docs/en/development.md) ([日本語](../docs/ja/development.md))
