# Contributing

[日本語](#日本語) / [English](#english)

## 日本語

PRの行き先は,変える内容で決まります.

| 変更 | 行き先 |
| --- | --- |
| Modのコード (`core/`,各ローダーの`src`,`gradle/`,`*.gradle.kts`,ルートの`gradle.properties`など) と,一緒に変えるdocs | `dev` |
| それ以外 (`.github/`,`scripts/`,docs,`renovate.json`など) と,ローダーのバージョンなどモジュールの設定 (`<ローダー>/<Minecraft>/gradle.properties`) | `main` |

- Modのコードを含むPRは,docsやモジュールの設定を一緒に変えても`dev`です. `main`に出すとCIが落ちます
- 作業ブランチは行き先のブランチから作ります. `gh pr create`では`--base dev`のように指定します (指定しないと`main`に向きます)
- 向き先を変えたら,PRを閉じて開き直してください. 変えただけではCIが動かず,前の向き先の結果が残ります
- ローダーと新しいMinecraftのバージョンの更新は,botが`main`にPRを出します. 道具 (Gradle,プラグイン,GitHub Actions) の更新は,botが`dev`にPRを出します. 手で出す必要はありません
- 組織の外の人のPRは,毎回メンテナーが承認するまでCIが動きません
- Modのバージョン (`version`) はメンテナーが決めます. PRでは変えないでください
- ブランチの流れ,botのPRの直し方,開発環境は[docs/ja/development.md](../docs/ja/development.md)を見てください (日本語)

## English

The target branch depends on what you change.

| Change | Target |
| --- | --- |
| Mod code (`core/`, each loader's `src`, `gradle/`, `*.gradle.kts`, the root `gradle.properties`, etc.) and docs changed together with it | `dev` |
| Everything else (`.github/`, `scripts/`, docs, `renovate.json`, etc.) and module settings such as the loader version (`<loader>/<Minecraft>/gradle.properties`) | `main` |

- A PR that contains Mod code goes to `dev`, even if it also changes docs or module settings. CI fails if it targets `main`
- Branch from the target branch. With `gh pr create`, pass `--base dev` (the default is `main`)
- If you change the target, close the PR and open it again. Changing it does not rerun CI, and the old result stays
- Updates of the loader and new Minecraft versions are opened against `main` by a bot. Tool updates (Gradle, plugins, GitHub Actions) are opened against `dev` by a bot. You do not need to open them
- CI on a PR from outside the organization does not run until a maintainer approves it, every time
- Maintainers decide the Mod version (`version`). Do not change it in a PR
- For the branch flow, how to fix a bot PR, and the development environment, see [docs/ja/development.md](../docs/ja/development.md) (Japanese)
