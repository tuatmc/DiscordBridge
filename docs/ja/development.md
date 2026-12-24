# 開発

## 開発環境

- miseで整える
  - Windowsでも実行できるように`run_windows`を使用

```
mise install
mise run setup
mise run client <runtime:version>
mise run server <runtime:version>
mise run format
mise run build [runtime:version]
mise run test
```

- `<runtime:version>`はディレクトリ名と同じ綴りで指定 (例: `mise run client Fabric:26.3`)
- `mise run build`は, 指定がなければすべてをビルド
  - 指定するとそのバージョンだけをビルドし, ソースの整形と検査は行わない

### miseなしでビルド

- GradleはWrapper (`gradlew`, `gradlew.bat`) が入れるので, miseに入れなくてよい
  - バージョンは`gradle/wrapper/gradle-wrapper.properties`に, 配布物のSHA-256とともに書く
- JDK 25を`JAVA_HOME`に, JDK 21を環境変数`JDK_21`に指定すればよい

```
./gradlew build
./gradlew :Fabric:26.3:assemble
```

- Windowsは`gradlew.bat`を使う
- `mise run`のタスクは, 内部で`gradlew`を呼ぶ
- WindowsでもGitHub Actionsの`windows-latest`で, `gradlew.bat`のビルドとテスト, `mise run format`, `mise run build <ランタイム:バージョン>`, `scripts/`のPython (3.11以降) が動くことを確かめた. `mise run client`, `server`は確かめていない
- Windowsは`python3`が無いことがあるので, `python`で動かす

## ディレクトリ

- coreプログラムとそれぞれのランタイムのディレクトリがあり, 各ランタイムのディレクトリに各バージョンがある

```
.
├── docs
├── build
├── core
├── Fabric
├── Forge
└── NeoForge
```

- ソースは共有し, 各バージョンのモジュールが自分のMinecraftでコンパイルする

| ディレクトリ | あるもの |
| --- | --- |
| `core/src/main` | DiscordBridgeのコードでMinecraftを参照しない |
| `core/src/minecraft` | Minecraftを参照して,ランタイムに触れないコードとリソース. |
| `core/src/minecraft-<バージョン>` | 上のうち,そのMinecraftのバージョン以降で違うコードとリソース |
| `<ランタイム>/src` | バージョンで変わらない,ランタイムに触れるコードとリソース. |
| `<ランタイム>/<バージョン>/src` | そのバージョン以降で違う,ランタイムに触れるコードとリソース |
| `<ランタイム>/<バージョン>/gradle.properties` | そのバージョンで使うJDKとローダーのバージョン |
| `Fabric/src/test` | 共有するコードのテスト |

### 対応するバージョン

- `<ランタイム>/<バージョン>/gradle.properties`があれば,それが対応するバージョンになる.一覧はほかに書かない
  - ランタイムごとにバージョンの数が違ってよい

| キー | 意味 |
| --- | --- |
| `java-version` | 使うJDK |
| `obfuscated` | Minecraftが難読化されていれば`true`.FabricとForgeの1.21.1だけに書く |
| `fabric-loader`,`fabric-api`,`forge`,`neoforge` | ビルドに使うバージョン |
| 上の名前 + `.min` | 利用者に求める最低のバージョン.ビルドに使うバージョンと同じ形で書く.jarのメタデータに入る |

- 値の形が違うときと,`.min`がビルドに使うバージョンより新しいときは,ビルドが失敗する
- 一時的に変えて試すときは`-P`で上書きする (例: `./gradlew :Forge:26.3:build -Pforge.min=26.3-66.1.12`)

### jarの名前とバージョン

- jar名は`discordbridge-<Modのバージョン>-<ローダー>-<Minecraft>-<ローダーのバージョン>.jar` (例: `discordbridge-0.1.0-forge-26.3-66.1.12.jar`)
- jarの中の`version`は`<Modのバージョン>+<ローダー>-<Minecraft>-<ローダーのバージョン>` (例: `0.1.0+forge-26.3-66.1.12`). 名前との違いは区切りの`-`と`+`だけで,サーバーのMod一覧やログに出る
- Modのバージョンはルートの`gradle.properties`の`version`. 名前の規則は`gradle/mod.gradle.kts`だけに書く
- ローダーのバージョンは,ビルドに使うバージョン (`.min`でない) からMinecraftのバージョンを除いたもの

| ランタイム | ローダーのバージョンの部分 | 例 |
| --- | --- | --- |
| Fabric | `<Fabric Loader>-<Fabric API>`. Fabric APIの`+<Minecraft>`は除く | `0.20.1-0.169.4` |
| Forge | `<Minecraft>-`を除く | `66.1.12` |
| NeoForge | そのまま. バージョンにMinecraftを含むが,それがNeoForgeのバージョン | `26.4.0.34-beta` |

- User-Agentに使う`ModVersion`は`0.1.0`のまま. coreは全モジュールで共有するので,ローダーは入れられない
- ローダーの更新でjar名が変わるので,jarへの直のリンクは書かず,Releasesのページを案内する

### バージョンで違うコード

- バージョンのディレクトリには,1つ前のバージョンから変わったファイルだけを置く.無いファイルは,1つ前のバージョンのものを使う
  - 例: `core/src/minecraft-26.1.2`にあって`core/src/minecraft-26.3`に無いクラスは,26.3でも26.1.2のものを使う
  - 同じパスのファイルは,一番新しいバージョンのものだけをコンパイルする
- バージョンで違うコードは小さいクラスに分け,違いが始まるバージョンに同じクラス名で置く
  - 共有のディレクトリにあるファイルと同じパスには置かない.共有のコードがバージョンで変わったら,変わる所をクラスに切り出し,一番古いバージョンと変わったバージョンに置く
  - mixinは,引数の型や数が違うものだけをバージョンのディレクトリに置く
- 古いバージョンを外すときは,新しいバージョンが使い続けるファイルを次のバージョンへ移す
- IntelliJ IDEAはファイルごとの除外を取り込まないので,使われない古いバージョンのクラスも重複して見えることがある.ビルドには影響しない
  - 使われるのは,そのモジュールのバージョン以前で一番新しいバージョンのファイル
  - Gradleの`eclipse`プラグインが作る設定には除外が入る.VS Codeでの見え方は確かめていない

### 共通のこと

- mixinのクラスは`dev.sugawa.discordbridge.mixin`に置く. 設定ファイル (`discordbridge.mixins.json`) はビルド時に作るので書かない
- 共有とバージョンのディレクトリの読み込みなど,ランタイムに共通のビルドの設定は`gradle/mod.gradle.kts`に置く
- 共有するコードはJava 21の構文で書く
- 共有するコードのテストは,重複して実行しないように,Fabricの一番新しいバージョンだけで動かす
- 整形と検査は,ルートの`:spotlessCheck`と`:lint`がすべてのモジュールの`src`をまとめて見る
- ビルドの道具とライブラリのバージョンは`gradle/libs.versions.toml`に書く

## 対応バージョン

| ランタイム | 対応バージョン | 対応 |
| --- | --- | --- |
| Fabric | 26.4.1 | 対応 |
| .. | 26.4 | 対応 |
| .. | 26.3 | 対応 |
| .. | 26.2 | 対応 |
| .. | 26.1.2 | 対応 |
| .. | 1.21.1 | 対応 |
| Forge | 26.4.1 | 対応 |
| .. | 26.4 | 対応 |
| .. | 26.3 | 対応 |
| .. | 26.2 | 対応 |
| .. | 26.1.2 | 対応 |
| .. | 1.21.1 | 対応 |
| NeoForge | 26.4.1 | 対応 |
| .. | 26.4 | 対応 |
| .. | 26.3 | 対応 |
| .. | 26.2 | 対応 |
| .. | 26.1.2 | 対応 |
| .. | 1.21.1 | 対応 |

- ローダーがベータ版のバージョンは,Releasesの表に書く
- Fabric版はFabric APIが必要
- サーバー専用のModで,クライアントに入れる必要はない
- NeoForge 26.2 / 26.1.2 のサーバーは,Fabric APIを入れたクライアントが参加すると落ちることがある. NeoForge側の問題で,このModが無くても起こる. Modなしのクライアントでは,30回試して落ちなかった (条件は [#19](https://github.com/tuatmc/DiscordBridge/issues/19#issuecomment-7750016118))
- NeoForge 26.4 (26.4.0.34-betaで確認) のサーバーは,Modなしのクライアントの参加を途中で切ることがある. サーバーは落ちず,入り直せば参加できる. NeoForge側の問題で,このModが無くても12回中6回起こった ([#79](https://github.com/tuatmc/DiscordBridge/issues/79))

## 開発の流れ

- ブランチは`main`,`dev`,作業ブランチ,botのブランチを使う. デフォルトブランチは`main`
- `dev`にはいつでもリリースできるものだけを入れる. `main`に入るとReleasesのjarが更新される
- Modのバージョン (ルートの`gradle.properties`の`version`) は人が決める. 機能が変わるときだけ上げ,頼まれない限りPRでは変えない

### PRの行き先

作業ブランチは行き先のブランチから作る

| 変更 | 行き先 | マージ |
| --- | --- | --- |
| Modのコード. 一緒に変えるdocsも同じPRに入れる | `dev` | レビューしてsquash |
| Modのコードでない変更. `<ローダー>/<Minecraft>/gradle.properties`だけの変更も含む | `main` | 人がsquash |
| ローダーの更新 (`renovate/main-<ローダー>`) と新しいMinecraftのバージョン (`minecraft/<バージョン>`). botが出す | `main` | CIが通れば自動でsquash. 落ちたら人が直してsquash |
| 道具の更新 (Gradle,プラグイン,GitHub Actions. `renovate/dev-*`). botが出す | `dev` | CIが通れば自動でsquash. 落ちたら直し,自動で入らなければレビューしてsquash |
| `dev`を`main`に入れる (`dev` → `main`) | `main` | 人がmerge commit |
| `main`を`dev`に追いつかせる (`sync/YYYY-MM-DD`) | `dev` | レビューしてmerge commit |

- Modのコードでないものは,`.github/`,`scripts/`,`docs/`,`*.md`,`renovate.json`,`mise.toml`,`.git*`,`.editorconfig`. これ以外はModのコード (`core/`,各ローダーの`src`,`gradle/`,`*.gradle.kts`,ルートの`gradle.properties`,`LICENSE`など)
- Modのコードが1つでもあるPRは,`<ローダー>/<Minecraft>/gradle.properties`やdocsを一緒に変えても`dev`に出す
- `main`へのPRにModのコードがあると,CIが落ちる. 例外は,同じリポジトリの`dev`と,botのブランチ (`minecraft/`,`renovate/main-`)
- `dev`へのPRは`gh pr create --base dev`のように向き先を指定する. 指定しないと`main`に向く
- 向き先を変えたときは,閉じて開き直す. 向き先を変えただけではCIが動かず,前の向き先の結果が残る
- PRの本文に`Closes #<番号>`を書く. `dev`へのマージではIssueが自動で閉じないので,マージした人が閉じる

### botのPRの直し

ローダーの更新 (`renovate/main-<ローダー>`) と新しいMinecraftのバージョン (`minecraft/<バージョン>`) のPRが落ちたら,そのPRのブランチに直しを足して`main`に入れる. Modのコードの直しも,道具 (`gradle/libs.versions.toml`のLoom,ForgeGradle,ModDevGradle) の直しも同じ

```
git fetch origin
git switch <PRのブランチ>
(直す)
git commit
git push origin <PRのブランチ>
```

- 新しいコミットを足す. 前のコミットを直す (`--amend`など) と,Renovateが上書きする
- 人のコミットがあるブランチは,Renovateが更新しなくなり,`auto`もマージしない. 確かめて人がsquashでマージする
- 機能は変わらないので,Modのバージョンは上げない
- マージする前に,`check`のまとめ (`release.py status`) で,同じ名前のまま中身が替わるjarを確かめる
- マージすれば,次の更新は新しいPRになる. マージした後は,`main`を`dev`に追いつかせて (下),`dev`での作業と合わせる
- ローダーのPRは,同じローダーの全てのMinecraftで1つのブランチ. 直している間は,同じローダーのほかのMinecraftの更新も止まる. 長引くときは,急いで直してマージするか,PRを閉じて落ちるモジュールを`renovate.json`で止める

### `main`を`dev`に追いつかせる

`main`の今のコミットに`sync/YYYY-MM-DD`を作り,`dev`へのPRをmerge commitでマージする. squashしない. 同じ日の2つ目は`sync/YYYY-MM-DD-2`

```
git fetch origin
git push origin origin/main:refs/heads/sync/2026-12-18
gh pr create --base dev --head sync/2026-12-18 --title "mainをdevに追いつかせる (2026-12-18)" --body "merge commitでマージする"
```

- 追いつかせるのは,`dev` → `main`のPRを出す前 (必ず) と,`main`の変更が`dev`での作業に要るとき
- headを`main`にしない. `auto`が`main`にマージするたびにheadが進み,CIが承認待ちになる
- 衝突したら,同じ`sync/YYYY-MM-DD`で`origin/dev`を取り込んで直す

```
git fetch origin
git switch sync/2026-12-18
git merge origin/dev
(衝突を直す)
git commit
git push origin sync/2026-12-18
```

- 衝突しやすいのは,`.github/workflows/` (`main`は人の変更,`dev`はActionsの更新) と,モジュールの`gradle.properties` (`main`はローダーの行,`dev`は`.min`など隣の行)

### `dev`を`main`に入れる

作業がいくつか`dev`に入ったら,`main`を`dev`に追いつかせてから (上),`dev` → `main`のPRを出す. フルテストが通ったら,人がmerge commitでマージする. squashしない

## CI/CD

- GitHub ActionsでCI/CDを行う. miseは使わず,`./gradlew`で動かす
- Release にビルド済みのjarをアップロードする
- Modのランタイムの新しいバージョンがでたらrenovateでPRを作る
  - ビルドが通らなければそのrenovateが作ってきたPRのブランチで作業する

### テスト

`.github/workflows/test.yml`がPRごとに動く. 整形と検査は全てのPRで行う. ビルドとサーバーの起動の範囲は,上から順に当てはめて決める

| PR | ビルドとサーバーの起動 |
| --- | --- |
| 同じリポジトリの`dev` → `main` | 全モジュール |
| `renovate/`,`minecraft/`で始まるブランチ | 変わったモジュール |
| ほかのブランチ → `main` | 変わったモジュール |
| `gh workflow run test.yml --ref <ブランチ>` | 全モジュール |
| → `dev` (リポジトリが公開済み) | 変わったモジュール |
| → `dev` (private) | しない |

「変わったモジュール」は,向き先から分かれた所からの差を,`scripts/modules.py changed <向き先>`が次の表で合わせたもの (`gh workflow run`では向き先を`main`とする). Modのコードの境界はこの表で,`scripts/modules.py`だけに書く. Releaseで作り直すjarも同じ表で決める

| 変えたパス (上から順に) | ビルドとサーバーの起動 | Releaseのjar |
| --- | --- | --- |
| `.github/`,`scripts/`,`docs/config/` (CIとテストが読む) | 各ローダーの一番新しいモジュール | 作り直さない |
| `docs/`,`*.md`,`renovate.json`,`mise.toml`,`.git*`,`.editorconfig` | しない | 作り直さない |
| `<ローダー>/<Minecraft>/gradle.properties` | そのモジュール | そのモジュール |
| ほか (Modのコード) | 全モジュール | 全モジュール |

- `main`へのPRにModのコードがあると,`check`が落ちる ([PRの行き先](#prの行き先))
- `dev`への`.github/`,`scripts/`,`docs/config/`だけのPRには,`main`に出すよう注意が出る. `renovate/`と`sync/`のブランチには出ない
- privateの間は,`dev`へのPRをビルドしない (費用のため). 公開すると自動で「変わったモジュール」になる. 公開前の実行を再実行しても範囲は変わらないので,開き直すかコミットを足す
- 結果は`gate`だけを見ればよい. 必要なジョブが全て通ったときだけ成功する. `gate`のまとめに向き先と範囲が出る. `main`には必須のチェックが無いので,マージする人がこれを見る (向き先を変えたときは[PRの行き先](#prの行き先))
- 作業ブランチで全モジュールを確かめるときは`gh workflow run test.yml --ref <ブランチ>`
- ビルドは`.github/workflows/build.yml`がモジュールごとに並列で行う
  - jarは`jar-<ランタイム>-<バージョン>`に3日,失敗したときのログと報告は`failure-<ランタイム>-<バージョン>`に7日残る
- actionはコミットのSHAで固定し,横にバージョンを書く

botのPRは,通れば`auto`がsquashでマージし,落ちればPRにコメントする

| 向き先 | 対象 | 自動でマージする条件 | マージの後 |
| --- | --- | --- | --- |
| `main` | Renovateのローダーの更新,新しいMinecraftのバージョン (`minecraft.yml`が`gh workflow run`でテストを動かす) | 変えたのが`<ローダー>/<Minecraft>/gradle.properties`だけ (新しいMinecraftは`docs/`も) | `RELEASE_ENABLED`が`true`なら`release.yml`を動かす. 新しいMinecraftなら`minecraft.yml`も |
| `dev` | Renovateの道具の更新 | `dev` → `main`のPRが開いていない | - |

- 人が足したか直した (`--amend`も含む) コミットがあるPR,250件を超えるコミットがあるPR,条件に合わないPRは自動ではマージせず,レビューが要るとコメントする
- `dev` → `main`のPRが開いている間は`dev`へマージせず,コメントする. そのPRが入った後にレビュー担当がマージする. 開いている間に`auto`が`dev`を進めると,そのPRのテストが承認待ちになるため
- `.github/workflows/`を変えるPRも,`GITHUB_TOKEN`でマージできる (#132 で確かめた). 断られたらコメントするので,レビュー担当がマージする
- `GITHUB_TOKEN`は`.github/workflows/`を変えるコミットをpushできない. botが作るコミット (`minecraft.yml`) ではworkflowを変えない
- `GITHUB_TOKEN`でのマージではpushのworkflowが動かないので,`release.yml`は`auto`が動かす

### Renovate

MendのRenovateで依存を更新する. 設定は`renovate.json`で,読まれるのは`main`のものだけ. ローダーの更新は`main`へ,道具の更新は`dev`へPRを出す

| PR | ブランチ | 向き先 | 対象 | いつ |
| --- | --- | --- | --- | --- |
| Fabric | `renovate/main-fabric` | `main` | `Fabric/*/gradle.properties`の`fabric-api`と`fabric-loader` | Mendが動くたび |
| Forge | `renovate/main-forge` | `main` | `Forge/*/gradle.properties`の`forge` | 同上 |
| NeoForge | `renovate/main-neoforge` | `main` | `NeoForge/*/gradle.properties`の`neoforge` | 同上 |
| tools | `renovate/dev-tools` | `dev` | Gradleのプラグイン,JUnit,Night Config,整形と検査 | 毎月1日. 公開から7日たったものだけ |
| Gradle | `renovate/dev-gradle` | `dev` | Wrapper | 同上 |
| GitHub Actions | `renovate/dev-github-actions` | `dev` | actionのSHA | 同上 |

- 向き先は`baseBranchPatterns`の2つ. `matchBaseBranches`で,`main`ではローダーの4つ (Forge,NeoForge,Fabric Loader,Fabric API) のほかを,`dev`ではその4つを止める. ローダーを足すときは両方の行を直す
- Fabric API,Forge,NeoForgeは,同じMinecraftのバージョンの中だけで上げる. Fabric Loaderは全モジュールが同じ値に上がる. NeoForgeは今がベータのときだけ,ベータも候補にする
- Gradleのマネージャーは,`gradle/libs.versions.toml`の`[versions]`のうち`[libraries]`と`[plugins]`から`version.ref`で参照されるものを拾う. `palantir-java-format`は整形の設定が`[versions]`だけを読むので,拾わせるために`[libraries]`にも宣言を置く. 消すとRenovateが更新しなくなる
- `.min`の行 (利用者に求める最低のバージョン) は上げない. 最低のバージョンでCIが落ちたときだけ人が上げる
- 上げないもの: gsonとslf4j (Minecraft 1.21.1が同梱するバージョンに合わせている),`mise.toml`のJDK
- tools,Gradle,GitHub Actionsは,メジャーバージョンが上がる更新が`renovate/dev-major-tools`のように別のPRになる. ローダーは分けない
- PRのマージはテストの`auto`が行う. 落ちたときは,ローダーは[botのPRの直し](#botのprの直し),道具は同じブランチで直してレビュー担当がマージする. GitHub Actionsの更新も`auto`がマージする. `GITHUB_TOKEN`に断られたら`auto`がコメントするので,レビュー担当が`dev`へマージする
- 設定を変えたら`npx --yes --package renovate -- renovate-config-validator --strict`で確かめる

### 新しいMinecraftのバージョン

`.github/workflows/minecraft.yml`が6時間ごとに配布元を確かめ,`main`へのPR (`minecraft/<バージョン>`) を作る. すぐ確かめるときは`gh workflow run minecraft.yml`

- 足すのは,正式版のMinecraftにローダーが対応したランタイムだけ. 後から別のローダーが対応したら,マージ前ならPRを作り直し,マージ後なら新しいPRを作る
- PRは一度に1つ,一番古いバージョンから
- 変えるのは`gradle.properties`と[対応バージョン](#対応バージョン)の表だけで,`scripts/add_minecraft.py`が書く. `.min`はビルドに使うバージョンと同じ値. NeoForgeは正式版が無ければベータ版を使う
- 通れば自動で`main`に入る. 落ちたら同じブランチで直し,人が確かめて`main`に入れる ([botのPRの直し](#botのprの直し)). 人のコミットがあるブランチは作り直さない. PRが無いのにコミットが残っているときだけ実行に警告を出すので,確かめて,要るならPRを出してマージし,要らなければブランチを消す. マージ済みで残ったブランチは,先頭がマージしたコミットのままなら上書きする
- 対応しないバージョンは,PRをマージせずに閉じる. 戻すときはそのPRを開き直す
- 配布元の応答がおかしいときは,何も変えずに失敗する. 続くときは`scripts/add_minecraft.py`を手元で動かして調べる

### リリース

`main`に入るたびに,`.github/workflows/release.yml`が今のModのバージョン (ルートの`gradle.properties`の`version`) のリリースを作るか更新する. 番号は自動で上げない. リポジトリ変数`RELEASE_ENABLED`が`true` (小文字) でなければ公開しない

| 状態 | 動き |
| --- | --- |
| `version`が公開済みの一番大きいタグより小さい | 失敗する |
| `v<version>`のリリースが無い (Modのバージョンを上げた) | 新しく作り,全てのjarを載せる. 1.0.0以降はlatestにする. 前のバージョンのリリースはそのまま残り,もう更新しない |
| ある | 作り直すjarを置き換え,要らないjarを消し,本文を書き直す. タグは最初の公開のまま動かさない |

- 作り直すのは,本文の最後の行の「jarを作ったコミット」からの差を[テスト](#テスト)の表の「Releaseのjar」で合わせたモジュールと,リリースにjarが1つでないモジュール. そのコミットが読めないか,`main`の祖先でなければ全て
  - モジュールのjarは,前置き`discordbridge-<Modのバージョン>-<ローダー>-<Minecraft>-`で見分ける. 名前の残りは`gradle/mod.gradle.kts`だけが決める
  - 作り直すものも消すものも無く,Pre-releaseの印も合っていれば,何もしない (docsだけの変更など)
- 1.0.0より前のバージョンは開発版. リリースにPre-releaseの印を付け (latestにはならない),本文に開発中と書く. 1.0.0以降は印を外す. Discord Inc. と関係が無いことは常に本文に書く
- 要らないjar (消したモジュール,古いローダー,古い名前のもの) と,前の実行の残り (`next-`で始まるもの,アップロードの途中のもの) は消す
- 同じ名前のjarは,`next-<名前>`で上げてから古いものを消し,名前を変える. jarが無いのは入れ替える間だけ
- ビルドと起動の確認は,作り直すモジュールだけ行う
- 本文は毎回`scripts/release.py notes`が作り直す. 手で直さない. 本文は最後に書くので,途中で落ちても次の実行が同じものを作り直す
  - jarの表 (対応するローダー,jar名,sha256),使い方,変更の一覧,jarを作ったコミット
  - 変更の一覧は,前のタグ (今のバージョンより小さい一番大きいタグ. 無ければ今のバージョンのタグ) から後の,Modのコードを変えたコミットの1行目. merge commitは除く. `dev`に入ったPRも載る
- `main`へのPRと`minecraft/`のテストでは,`check`のまとめに`scripts/release.py status`がリリースの変わり方を書く. 「同じ名前で中身が替わるjar」は,Modのバージョンが同じまま中身が替わるjar. 要るならバージョンを上げる
  - `minecraft/`のブランチを作った後に`main`でリリースが更新されると,作ったコミットがブランチの祖先でないので「全て作り直す」と出ることがある. `main`に追いつかせてから見る
- immutable releasesは使わない. 公開した後にjarを置き換えられなくなるため

試すときと落ちたとき

- `gh workflow run release.yml --ref main -f plan-only=true`: 計画と本文をまとめに出すだけ. ビルドも公開もしない
- `-f full=true`: 全てのjarを作り直す. 本文の形 (`scripts/release_text.py`) だけを変えたときも,jarが変わるまで本文は古いままなので,これで書き直す
- `RELEASE_ENABLED`が`true`でなければ,`gh workflow run release.yml`は計画とビルドまでで公開しない. `true`のときに`main`で動かすと公開される
- 落ちたら,直して次のマージを待つか,`gh workflow run release.yml --ref main`. 本文が前のままなので,同じものを作り直す
- `main`が先に進んでいたら何もしない. 後の実行が引き継ぐ. 同時には1つずつ動く
- 新しく作るときは,同じタグのdraftを作り直す. 人が作ったものでも消える
- 手元では`python3 scripts/release.py status` (と`plan`) で計画を見られる. `gh`で今のリリースを読む. `--release <ファイル>`で,`gh release view --json tagName,isDraft,isPrerelease,body,assets`の結果を書き換えたものを渡せる. テストは`python3 -m unittest discover -s scripts` (`check`でも動く)

## ライセンス

- 本体は MIT License ([LICENSE](../../LICENSE)). 全てのjarの直下に同梱する
- Fabric版のjarが同梱 (Jar-in-Jar) する night-config は LGPL-3.0. 4つのjarの `licenses/night-config/` にLGPL-3.0とGPL-3.0の全文と告知を同梱する (元は `Fabric/licenses/night-config/`)

## 実装方針

### 名前空間

- `dev.sugawa`

### ModID

- `discordbridge`

### Config

- coreはConfigのファイルを読み込まない
  - coreにConfig管理クラスがあり,各ランタイムのコードがConfigプロバイダーを渡す
  - coreはConfigプロバイダーを通して値の取得,保存,再読み込みをする
- Forge,NeoForge
  - それぞれの標準のConfig機能でConfigプロバイダーを実装する
  - NeoForgeでは,サーバの設定をプレイヤーに送らないように,サーバ用の種類 (`SERVER`.26.3では`SYNCED`) を使わない
  - NeoForgeでは,tomlとして読めないファイルと動作中に編集されたファイルを標準の機能に作り直させず,コマンドか`reload`で読み直すまで前の値を使い続ける
  - NeoForgeでは,欠けた項目などを補うときに,未知の項目と利用者が書いたコメントは消える.元のファイルは`.bak`に残る
  - Forgeでは,標準のConfigの定義 (`ForgeConfigSpec`) でファイルを起動時とコマンドの実行時だけ読み,Forgeの管理には登録しない
    - 登録すると,動作中の編集で読み直されて書き換わり,停止時にも書き戻される.参加先のサーバにも値を変えられる
    - 欠けた項目などを補う動作はNeoForgeと同じで,元のファイルは`.bak`に残る
- Fabric
  - 標準のConfig機能がないので,Configプロバイダーを独自実装する
  - Forge系と同じディレクトリにある,同じ名前で同じ形式のtomlファイルを読み込む
  - tomlライブラリをFabric版のjarに組み込む
- 欠けた項目を補うときと権限を変えないよう,置き換えずに上書きする.書式はNight Configが整える
  - NeoForgeの標準は置き換えて書くので,登録の前に`ModConfigSpec`で直して書き,標準には直させない
  - `.bak`はForge系の標準と同じ名前で作る.NeoForgeの標準のバックアップは,Modが先に補うと動かず,privateで呼べないので自前で作る.Fabricは作らない
- どのランタイムでも,tomlとして読めないファイルは書き換えない
  - 起動時は,理由と対処を表示してDiscordBridgeを始めない.Minecraftは動き続ける.ファイルを直して`reload`すれば始まる
  - コマンドの実行時は,何も変えずにエラーを表示し,前の値を使い続ける
- 値を変えるコマンドは,保存の直前にファイルを読み直し,対象の項目だけを変えて書く
  - 手で編集した内容を消さないため.読み直したほかの値も反映する
- 書き戻すときに項目の順序を変えない
  - Night Configは標準では順序を保たないので,`TomlFormat.newConfig(LinkedHashMap::new)`で作ったConfigに読み込む

### 多言語

- 専用サーバーのjarには英語の言語ファイルしかないので,死亡メッセージや進捗名の翻訳はDiscordBridgeが持つ
- バニラの翻訳は,各バージョンのバニラのアセットの `language` の言語ファイルを,起動時と`language`が変わったときにMojangの配布元から取得して保存する
  - 取得が終わるまでと,取得できないときは en_us を使う
  - キャッシュをし, キャッシュがあれば取得せずにそれを使う
  - キャッシュはMinecraftのバージョンごとに分ける
  - `en_us.json`はサーバーのjarにあるので取得しない
- Modのアイテムなどの翻訳は,それぞれのModのjarにある`assets/*/lang/`から読み込む
  - フォルダ名はmodidと同じとは限らず,1つのjarに複数あることもある
  - jarの読み込みはランタイムに触れるので各ランタイムに置き,読み込んだ翻訳をcoreに渡す
- 翻訳が見つからないキーはen_usで表示する
- Minecraftの言語は差し替えず,Discordに送る文字列だけをこの翻訳で組み立てる
- `language`の値は,ファイル名に合わせて変換する (例: `ja-JP`は`ja_jp`)
- DiscordBridgeの通知の文は,`config`を直接書き換える
- 死亡の通知は,Minecraftの死亡メッセージ (`${deathMessage}`) をそのまま使う
- サーバコンソールに出すエラーメッセージの言語はとりあえず英語

### Discord

- APIを直接叩く.ライブラリは使わない
  - APIバージョンは v10 を使用
  - https://docs.discord.com/developers/reference
- 送信はREST API,受信はGatewayで行う
- `bot_token`か`channel_id`が空なら接続せず,設定の方法をログに出す

#### 接続

- Intentは`GUILDS`,`GUILD_MESSAGES`,`MESSAGE_CONTENT`を使う
  - `GUILDS`はチャンネル名などの取得に使う
  - `MESSAGE_CONTENT`は,利用者がDiscordのDeveloper Portalで有効にする
- 接続が切れたら再開 (Resume) し,できなければ間隔を延ばしながら接続し直す
- トークンの誤り (4004) やIntentの未許可 (4014) など,Discordが再接続しないよう定めている切断では接続し直さず,理由と対処をログに出す

#### 送信

- 順番を保って1件ずつ送る
- 429を受けたら,`Retry-After`の時間だけ待って送り直す
- 送信待ちは100件までにし,あふれたら古いものから捨ててログに出す
- サーバーが停止するときは,停止の通知を即座に送る
  - 送信が遅かったらサーバ停止メッセージを送るのを諦める(特に諦める処理はない)
  - サーバは回線がいいネットワークを使うべき
- `allowed_mentions`の`parse`を空にし,Minecraftのチャットからメンションさせない
- アイコンはhttps://api.mcheads.org/で取得
- 通知する進捗は announce_to_chat が有効なものだけにする
- サーバーに参加していない偽のプレイヤー (FakePlayer) の死亡と進捗は通知しない
  - 参加中の持ち主と同じUUIDの偽のプレイヤーが進捗を進めたときは,持ち主の達成として通知する

#### 受信

- `channel_id`のチャンネルのメッセージだけをMinecraftに送る
- 自分が送ったメッセージは,`ignore_bot`に関わらず無視する
- Discordのサーバ名,チャンネル名,ユーザ名がメッセージに含まれていればIDを送らず表示名にフォーマットする
- 添付ファイルはメッセージ分の後に`[ファイル名]`の形でファイル名だけをMinecraftのチャットに送り,URLをファイル名の部分に埋め込む
- 改行は空白に置き換え,256文字を超えた分は`…`で省略する
- `§`は装飾として解釈されるので取り除く

### その他

- Player名は DisplayName で取得する
- スレッド処理でメインスレッドを止めないようにする
  - Discordとの通信と言語ファイルの取得は別のスレッドで行い,Minecraftの操作はメインスレッドで行う
- 文字列置換例
  - Discordに送る`json`には`expandJson`,Minecraftに送る`format`には`expand`を使う
```java
/**
 * s 中の ${T} を mp.get(T) に置き換えた文字列を返す.
 * mp に無い名前や, 形式が ${英数字} でない部分はそのまま残す.
 * 置き換えた値の中にある ${T} は置き換えない.
 */
static String expand(String s, Map<String, String> mp) {
    return expand(s, mp, v -> v);
}

/**
 * expand と同じだが, 値をJSONの文字列としてエスケープしてから置き換える.
 * ${T} はJSONの文字列 ("...") の中に書く.
 */
static String expandJson(String s, Map<String, String> mp) {
    return expand(s, mp, v -> escapeJson(v));
}

private static String expand(String s, Map<String, String> mp, UnaryOperator<String> escape) {
    StringBuilder out = new StringBuilder(s.length());
    int L = s.length(), i = 0;
    while (i < L) {
        char c = s.charAt(i);
        if (c == '$' && i + 1 < L && s.charAt(i + 1) == '{') {
            int j = i + 2;
            while (j < L && isAlnum(s.charAt(j))) j++;
            if (j < L && s.charAt(j) == '}') {
                String v = mp.get(s.substring(i + 2, j));
                if (v != null) {
                    out.append(escape.apply(v));
                    i = j + 1;
                    continue;
                }
            }
            out.append(s, i, j);
            i = j;
            continue;
        }
        out.append(c);
        i++;
    }
    return out.toString();
}

private static String escapeJson(String v) {
    StringBuilder out = new StringBuilder(v.length());
    for (int i = 0; i < v.length(); i++) {
        char c = v.charAt(i);
        if (c == '"' || c == '\\') {
            out.append('\\').append(c);
        } else if (c < 0x20) {
            out.append(String.format("\\u%04x", (int) c));
        } else {
            out.append(c);
        }
    }
    return out.toString();
}

private static boolean isAlnum(char c) {
    return ('0' <= c && c <= '9') || ('a' <= c && c <= 'z') || ('A' <= c && c <= 'Z');
}
```

## Config (日本語例)

- デフォルトは英語のconfig
- リポジトリで一部言語の例を示す
   - `docs/config/ja_jp.toml`
- embeds が嫌なら json を書き換えれば,Discordの通知の文を自由に変えられる

```toml
[minecraft]
language = "ja-JP" # Discordに通知するメッセージの言語 (例: `en-US`, `ja-JP`)
op_permission = 3 # DiscordBridgeのコマンドを実行できるMinecraftのop権限のレベル (1 モデレーター, 2 ゲームマスター, 3 管理者(default), 4 サーバーオーナー)
allow_player_setup_bot_token = false # op_permissionを満たすプレイヤーが,コマンドでBotのトークンを設定,削除できるようにするか (trueにすると,プレイヤーのPCの`command_history.txt`にトークンが残る)

  [minecraft.player_join]
  # サーバーに参加したときの通知
  enabled = true # 通知するか
  json = '''
  {
    "embeds": [{
      "author": {
        "name": "${displayName} がサーバーに参加しました！",
        "icon_url": "${avatarUrl}"
      },
      "color": 3270169
    }]
  }
  '''

  [minecraft.player_leave]
  # サーバーから退出したときの通知
  enabled = true # 通知するか
  json = '''
  {
    "embeds": [{
      "author": {
        "name": "${displayName} がサーバーから退出しました！",
        "icon_url": "${avatarUrl}"
      },
      "color": 15476519
    }]
  }
  '''

  [minecraft.chat]
  # チャットメッセージの通知
  enabled = true # 通知するか
  json = '''
  {
    "embeds": [{
      "author": {
        "name": "${displayName} さん",
        "icon_url": "${avatarUrl}"
      },
      "description": "${message}"
    }]
  }
  '''

  [minecraft.advancement]
  # 進捗を達成したときの通知
  enabled = true # 通知するか
  json = '''
  {
    "embeds": [{
      "author": {
        "name": "${displayName} が進捗「${advancementTitle}」を達成しました！",
        "icon_url": "${avatarUrl}"
      },
      "color": 16116070
    }]
  }
  '''

  [minecraft.death]
    # 死亡したときの通知
    enabled = true # 通知するか
    json = '''
    {
      "embeds": [{
        "author": {
          "name": "${deathMessage}",
          "icon_url": "${avatarUrl}"
        },
        "color": 0
      }]
    }
    '''

  [minecraft.server_start]
    # サーバーが起動したときの通知
    enabled = true # 通知するか
    json = '''
    {
      "embeds": [{
        "title": "サーバーが起動しました！ :white_check_mark:",
        "color": 3270169
      }]
    }
    '''

  [minecraft.server_stop]
    # サーバーが停止したときの通知
    enabled = true # 通知するか
    json = '''
    {
      "embeds": [{
        "title": "サーバーが停止しました！ :x:",
        "color": 15476519
      }]
    }
    '''

  [minecraft.botreload]
    # DiscordBridgeの設定を再読み込みしたり,DiscordのBotのトークンを設定したときの通知
    enabled = true # 通知するか
    json = '''
    {
      "embeds": [{
        "title": "DiscordBridgeの設定を再読み込みしました！ :repeat:",
        "color": 0
      }]
    }
    '''

[discord]
bot_token = "" # DiscordのBotのトークン
channel_id = "" # Discordの通知先のチャンネルID
ignore_bot = true # DiscordのBotのメッセージを無視するか

  [discord.chat]
  enabled = true # 通知するか
  format = "<${displayName}> ${message}" # Minecraftに送るチャットのフォーマット

```

## command

- `help` と `get` 系以外はconfigの値を変更してconfigファイルにも反映する
- `help` と `get` 系以外はbotreloadの通知を送る
  - `bottoken remove` と `channel remove` は,通知を送ってから設定を消す
- `bottoken` はサーバーのコンソール (RCONを含む) からは常に実行でき,プレイヤーは`allow_player_setup_bot_token`が`true`のときだけ実行できる
  - コンソールは,実行元にエンティティがなく,権限レベルが4のもの.コマンドブロックなど,コンソールでもプレイヤーでもない実行元には許可しない
  - コンソールかプレイヤーが直接打ったものだけ.コマンドブロック,看板,functionからは,`execute as`でプレイヤーを実行元にしても,コンソールが`function`を実行しても断る (`CommandOrigin`)
    - チャット,本,ダイアログのクリックは,クライアントがプレイヤーのコマンドとして送り,打ったものと区別できないので断らない
  - プレイヤーは,ほかのコマンドと同じく`op_permission`を満たす人だけ.`false`のときは,`true`にする方法をエラーで表示する
  - `allow_player_setup_bot_token`はコマンドで変えられない.Configファイルを直接編集し,`reload`で反映する
  - `false`がデフォルトなのは,プレイヤーが打つと,クライアントの`command_history.txt`にトークンが残るため
  - トークンは,コマンドの結果にもログにも出さない
    - Minecraftの構文エラーは入力を表示するので,打ち間違いには代わりに使い方を表示する.コンソールでは全てのコマンド,プレイヤーでは`bottoken`の下だけ
    - プレイヤーのほかの打ち間違いは構文エラーのままにする.本人の画面にだけ出て,ログには出ない
    - Minecraft 26.4以降は,構文解析のときに実行元の権限しか分からない (`PermissionProviderCheck`).権限レベル4のプレイヤーはコンソールと区別できないので,ほかの打ち間違いにも使い方を表示する.コマンドを実行してよいかは,どのバージョンでも実行時に確かめる
- `reload` は手動でconfigファイルを編集したときに使う
- `help` で表示される言語はとりあえず英語

### 一覧

- `discordbridge help` DiscordBridgeのコマンド一覧を表示する
- `discordbridge help <command>` DiscordBridgeのコマンドの使い方を表示する
- `discordbridge language <language>` Discordに通知する死亡メッセージと進捗名の言語を設定する
- `discordbridge bottoken set <token>` DiscordのBotのトークンを設定する
- `discordbridge bottoken remove` DiscordのBotのトークンを削除する
- `discordbridge channel set <channel_id>` Discordの通知先のチャンネルIDを設定する
- `discordbridge channel get` Discordの通知先のチャンネルIDとチャンネル名を表示する
- `discordbridge channel remove` Discordの通知先のチャンネルIDを削除
- `discordbridge reload` DiscordBridgeの設定を再読み込みする
- `discordbridge message <type> [enable|disable]` Discordに通知するメッセージの種類を有効/無効にする
  - `discordbridge message player_join [enable|disable]` サーバーに参加したときの通知を有効/無効にする
  - `discordbridge message player_leave [enable|disable]` サーバーから退出したときの通知を有効/無効にする
  - `discordbridge message chat [enable|disable]` チャットメッセージの通知を有効/無効にする
  - `discordbridge message advancement [enable|disable]` 進捗を達成したときの通知を有効/無効にする
  - `discordbridge message death [enable|disable]` 死亡したときの通知を有効/無効にする
  - `discordbridge message botreload [enable|disable]` DiscordBridgeの設定を再読み込みしたときの通知を有効/無効にする
  - `discordbridge message server_start [enable|disable]` サーバーが起動したときの通知を有効/無効にする
  - `discordbridge message server_stop [enable|disable]` サーバーが停止したときの通知を有効/無効にする
  - `discordbridge message discordchat [enable|disable]` DiscordのチャットメッセージをMinecraftに送る通知を有効/無効にする
