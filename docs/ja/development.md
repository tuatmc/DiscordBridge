# 開発

[English](../en/development.md)

Modの中の仕組みは [howtowork.md](howtowork.md) を参照.

## 開発環境

- [mise](https://mise.jdx.dev/getting-started.html) で整える
  - Windowsでも実行できるように`run_windows`を使う

```
mise install
mise run setup
mise run server <runtime:version> [oldest|newest]
mise run format
mise run build [runtime:version]
mise run test
mise run raise <a|b|c> <target>... <changelog>
```

- `mise install`は`mise.toml`のJDKを入れ,`mise run setup`はcoreに要るものをダウンロードする
  - JDK 25でGradleを動かす.JDK 21でJava 8用も含めてコンパイルし,Minecraft 26.1以降に対応するモジュールはJDK 25でコンパイルする.JDK 8,16,17で開発時のMinecraft 1.20.4以前を動かし,JDK 8と17で`core/java8`のテストを動かす
  - `mise.toml`が変わったら`mise install`をもう一度実行する.JDKが1つでも足りないと,`JDK8`,`JDK16`,`JDK17`,`JDK21`が全て空になる
- `<runtime:version>`はディレクトリ名と同じ綴りで指定する (例: `mise run server Fabric:26.4`)
- `server`は,そのモジュールの最も古いMinecraftとローダーで動く.`newest`を付けると最も新しいもので動く
  - どちらも`<ランタイム>/<バージョン>/runs/main/server`のワールドを使う.Minecraftは古いバージョンに戻れないので,`newest`の後に最も古いもので動かすときは,`world`を消す
  - Forgeの1.20.4以前: mixinの中の名前はjarを作るときに変わるので,mixinはjarでだけ動く.mixinで取るチャットと進捗は,このサーバーでは通知されない.Forge 1.17.1はDiscordにもつながない.これらはjarで確かめる
  - 起動しないもの: `Forge:1.20.6 oldest` (Forge 50.0.0がModを読む前に落ちる),`Fabric:1.19 newest` (mixinの対象の名前が違う).どちらもjarは動く
- `mise run build`は,全てをビルドし,全てのMinecraftを準備するので,時間がかかる.代わりに,変えたモジュールだけをビルドする
  - モジュールを指定すると,それだけをビルドし,整形の検査はしない
- クライアントではこのModは何もしないので,クライアントのタスクは無い.普通のクライアントで参加する

### miseなし

- `JAVA_HOME`にJDK 25を,`JDK8`,`JDK16`,`JDK17`,`JDK21`にそれぞれのJDKを指定する

```
./gradlew build
./gradlew :Fabric:26.4:build
./gradlew -p core check
```

- Windowsでは`gradlew.bat`を使い,スクリプトは`python3`の代わりに`python`で動かす

## ディレクトリ

- モジュールは1つのjarを作る.名前は,そのjarが対応する最も古いMinecraftのバージョンにする
- ソースは共有し,各モジュールが自分のMinecraftでコンパイルする

```
.
├── docs
├── core
│   ├── shared
│   ├── java8
│   └── java21
├── Fabric
├── Forge
└── NeoForge
```

- coreは2つある.Minecraft 1.20.4以前は`core/java8`,1.20.5以降は`core/java21`を使う.両方で同じものは`core/shared`に1回だけ置く

| ディレクトリ | 置くもの |
| --- | --- |
| `core/shared/src/main` | 両方のcoreで同じ,Minecraftに触れないコード.Gradleのプロジェクトではなく,それぞれのcoreがコンパイルする |
| `core/<core>/src/main` | 片方のcoreの,Minecraftに触れないコード.通信や,`java8`では古い言語ファイルの形式など |
| `core/<core>/src/minecraft` | Minecraftに触れ,ローダーに触れないコード |
| `core/<core>/src/minecraft-<バージョン>` | 上のうち,Minecraftのバージョンで違うもの |
| `<ランタイム>/<core>/src/main` | ローダーに触れるコードとリソース |
| `<ランタイム>/<core>/src/main-<バージョン>` | 上のうち,バージョンで違うもの.1.19より前はローダーでMinecraftのクラス名が違うので,Minecraftに触れるコードもここに置く |
| `<ランタイム>/<モジュール>/src/main` | 1つのモジュールだけのファイル |
| `<ランタイム>/<モジュール>/gradle.properties` | モジュールの[宣言](#モジュールの宣言) |
| `Forge/java8/declaration` | 1.12.2までの`@Mod`で使う定数のテンプレート |
| `core/shared/src/test`,`core/<core>/src/test` | Minecraftの要らないテスト |
| `Fabric/java21/src/test` | Minecraftの要るテスト.重複しないように,最も新しいFabricのモジュールだけで動かす |
| `gradle/mod.gradle.kts` | 全てのモジュールに共通のビルドの設定 |
| `gradle/libs.versions.toml` | ビルドの道具とライブラリのバージョン |

- モジュールは,バージョンの付かないフォルダと,自分より新しくない中で最も新しいバージョンのフォルダを読む.例: `Forge/1.21.11`は`Forge/java21`の`main`と`main-1.21.6`を読む
  - バージョンの付くフォルダは1つしか読まない.どこかのバージョンで違うクラスは,前のフォルダと同じものも全て置く.そのようなクラスは小さくする
  - バージョンの付くフォルダの名前は,それを読むモジュールの名前にする.違うとビルドが失敗する
- `core/shared`と`core/java8`ではJava 8の構文とAPIだけを使う.`core/java21`ではJava 21のものを使う
- Minecraftに触れるコードは,モジュールの最も古いMinecraftのJava用にコンパイルする.1.17より前は8,1.17は16,1.18から1.20.4は17,1.20.5からは21
- Minecraftの名前は,Forgeの1.7.10から1.14.2までと1.16.1のモジュールではMCPのもの (`mappings`),ほかではMojangのものを使う.`Forge/1.14.4`では,メソッドとフィールドはMojangの名前だが,クラスはForgeの名前のまま
- mixinは`dev.sugawa.discordnotify.mixin`に置く.設定ファイル (`discordnotify.mixins.json`) はビルド時に作るので書かない
- `core/java8`のテストはJava 8と17で,`core/java21`のテストはJava 21で動かす
- `:spotlessCheck`と`:lint`は全てのソースをまとめて見る
- スクリプトのテスト: `JAVA_HOME`にJDKを指定し,`python3 -m unittest discover -s scripts/tests`

## モジュールの宣言

- モジュールの`gradle.properties`でjarを宣言する.このファイルのあるディレクトリがモジュールになるので,足すときに他のファイルは直さない

```properties
# Fabric/26.1/gradle.properties
version=2.0.0
changelog=First release on CurseForge.
core=java21
minecraftRange=[26.1,26.4)
newestMinecraft=26.3
loaderRange=[0.18.4,)
newestLoader=0.20.1
fabricApiRange=[0.144.0+26.1,)
newestFabricApi=0.170.0+26.3
```

| キー | 意味 |
| --- | --- |
| `version` | jarのバージョン |
| `changelog` | このバージョンで変わったこと.利用者向けに書く |
| `core` | `java8`か`java21` |
| `minecraftRange` | jarが対応するMinecraft.モジュールの名前から始める |
| `loaderRange` | ローダーのバージョン |
| `fabricApiRange` | Fabric APIのバージョン (Fabricだけ) |
| `neoForgeRange` | Forge用のjarを読むMinecraft 1.20.1用のNeoForgeのバージョン (`Forge/1.19.1`だけ) |
| `newestMinecraft`,`newestLoader`,`newestFabricApi` | 確かめた最も新しいバージョン.範囲に最後のバージョンが無いときだけ書き,そのときは必ず書く |
| `oldestBuildableMinecraft`,`oldestBuildableLoader`,`oldestBuildableFabricApi` | ビルドの道具が範囲の始まりを準備できないときに,代わりにビルドに使うバージョン |
| `mappings` | ビルドに使うMinecraftの名前 (Forge).書かなければMojangのもの |
| `mixinLevel` | Javaのバージョンと違うときの,mixinの`compatibilityLevel` |

- 範囲はjarのメタデータに入り,ローダーはほかのバージョンを断る.`newest...`のキーはCIが使うだけで,jarには入らない
- jarは範囲の始まりでビルドする.`-Pend=newest`は最も新しいバージョンでコードをコンパイルし,そこで変わったものを見つける
- `minecraftRange`は,次のリリースに別のjarが要るなら`]`で終える.26.xでは,別のjarが要るバージョンを`)`で終え,修正リリースを含める
- 上限を付けないのは,各ローダーの最も新しいモジュールだけ (`[26.4,)`).次のMinecraftでもjarが動くかもしれないため
- `loaderRange`に終わりを付けるのは,そのバージョン用の開発が終わったローダーだけ
- Minecraftのスナップショットには対応しない.正式リリース用のローダーはベータも含めて対応する

## バージョンとjarの名前

- jarの名前は`discordnotify-<モジュール>-<version>-<ランタイム>.jar`.例: `discordnotify-26.4-2.0.0-fabric.jar`
- jarごとにバージョン`a.b.c`を持ち,人が決める.workflowは変えない
  - `a`: coreの作り直し.`core/java8`は1から,`core/java21`は2から始める
  - `b`: 機能の追加
  - `c`: バグの修正か,対応するものの変更
- `mise run raise`は1つを上げ,それより下を0にし,changelogを書く

```
mise run raise c java8 java21 "Fix the reconnect after a lost connection."
mise run raise b Forge:1.20.6 Fabric:26.4 "Add a command to test the connection."
```

- `dev`から`main`へのPRを出す前に,利用者にとって変わる全てのjarのバージョンを上げる.`core/shared`を変えたら全て (`java8 java21`)
  - `main`へのPRでは,バージョンがそのままでjarが変わりうるモジュールごとに通知を出す.手元では`./scripts/minecraft/changed.py --unraised <base> <head>`で確かめられる

## 新しいMinecraftのバージョンの追加

- 最も新しいjarには上限が無いので,新しいMinecraftでも起動する.動けば新しいjarは要らず,CurseForgeのファイルにバージョンを足すだけにする.動かないときだけモジュールを足す
  - 実行時にMinecraftのバージョンでコードを選ばない.コンパイラが検査できないため
- ローダーが新しいリリースに対応すると,`.github/workflows/new-minecraft.yml`が確かめる.6時間ごとに調べ,`minecraft/<ランタイム>/<バージョン>`のブランチから`main`へ下書きのPRを出す
  - PRが変えるのは1つのモジュールの`newest...`のキーだけなので,jarもそのバージョンも変わらない
  - Fabricは,そのリリース用のFabric APIが出てからで,最も新しい安定したローダーを使う.Forgeは最も新しいビルドを使う.NeoForgeは最も新しい正式リリースを使い,無ければ最も新しいベータを使う
- 確認に通ると,自動で`main`にマージし,Releaseが動く
- jarがゲームで不合格か,コードをコンパイルできなければ,PRが残り,することを書いたIssueができる.ダウンロードなど,ほかの失敗ではIssueを作らない.失敗したworkflowの実行を開き,「Re-run failed jobs」を押す
  - 人がPRを直したときは,マージする前に「Ready for review」を押す
- あるリリースのPRがあれば (閉じたものも含む),もう一度は出さない.同じ範囲のより新しいリリースも,それを待つ

### モジュールの追加

最も新しいjarを新しいMinecraftに対応させられないときは,人がモジュールを足す.

1. PRのブランチで,自動のコミットを`git revert HEAD`で取り消す
2. 動かないモジュールの`minecraftRange`を新しいバージョンの前で終え (`[26.4,26.5)`),`c`を上げる.例: `mise run raise c Fabric:26.4 "Support Minecraft 26.4.x only."`
3. `./scripts/minecraft/update.py <ランタイム> <バージョン> --new-module`を実行する.1つ前のモジュールをコピーする.新しいモジュールには上限が無く,バージョンは同じ`a.b`の`a.b.0`になる
4. コードが違うなら,`Fabric/java21/src/main-26.5`のようなバージョンの付くフォルダを足す.1つ前のモジュールが読むフォルダのコピーから始める (「[ディレクトリ](#ディレクトリ)」を参照)
5. `loaderRange`と`fabricApiRange`の始まりは,スクリプトが見つけたものになる.より古いものでも動くなら下げる
6. 両方の`usage.md`の表にモジュールを足す

- スクリプトが使えるのは,`newestMinecraft`のあるモジュールだけ.ほかは最後のMinecraftが決まっているので,手で分ける
  - ディレクトリをコピーし,新しいjarの最初のMinecraftを名前にし,`minecraftRange`,`version`,`changelog`と,`loaderRange`の始まりを書く.Fabricでは`fabricApiRange`の始まりも書く
  - コピーから`oldestBuildable...`のキーを消す.残すと,新しい始まりの代わりに使われるため.ビルドの道具が新しい始まりを準備できないときだけ,書き直す
  - 元のモジュールの`minecraftRange`を,そのバージョンの前で終える.`loaderRange`に終わりがあれば,それも変える.`newestLoader`と`newestFabricApi`があれば,新しい最後のMinecraft用の最も新しいものにする.`c`を上げる
  - `neoForgeRange`は,1.20.1を含むモジュールだけに残す
- コードを直せば1つのjarで範囲の全てに対応できるなら,そのほうがよい.PRのブランチで直し,`c`を上げる
- 手元でも,新しいバージョンを調べ,ファイルを書き換えられる (Python 3.12以降.`detect.py`には,ログインした`gh`も要る):

```
./scripts/minecraft/detect.py
./scripts/minecraft/update.py NeoForge 26.4.2
./scripts/minecraft/update.py Fabric 26.5 --new-module
```

## 実際のゲームでの確認

- `scripts/compatibility/check.py`は,jarを実際のゲームで確かめる.Modを入れた本物のサーバー,Modの無い本物のクライアント,偽のDiscordを使う

```
mise run build Forge:26.4
./scripts/compatibility/check.py Forge/26.4/build/libs/*.jar Forge:26.4 oldest newest
./scripts/compatibility/check.py Fabric/1.19/build/libs/*.jar Fabric:1.19 1.20.1
./scripts/compatibility/check.py Fabric/1.19/build/libs/*.jar Fabric:1.19 1.20.1:0.20.1:0.92.13+1.20.1
```

- `oldest`と`newest`は範囲の両端.範囲の中のMinecraftのバージョンは,その最も新しいローダーで確かめる.ローダー (FabricではFabric APIも) を指定することもできる
  - Fabricの`oldest`では,最も新しいローダーも使う.`Forge/1.19.1`は1.20.1用のNeoForgeでも確かめる
- 確かめること
  - 起動,停止,参加,退出,チャット,死亡,進捗と,それぞれの通知
  - コンソールとゲームの中のコマンド
  - 添付ファイルのあるDiscordのメッセージと,自分のメッセージを無視すること
  - 言語のダウンロード
  - 接続が切れた後の再開
  - Modの警告とエラーがログに無いこと,トークンがどのログにも無いこと,ほかのアドレスにつながないこと,Modのスレッドが残らないこと
- 確かめないこと: 本物のDiscord,多くのプレイヤー,ほかのMod
- ゲームは先にダウンロードし,その後,ネットワークの無いサンドボックスで動かす
- サーバーは`eula=true`で起動する.[MinecraftのEULA](https://aka.ms/MinecraftEULA)に同意する場合だけ使う
- jarが不合格なら1,ダウンロードに3回失敗したら75で終わる
- ログとスクリーンショットは`build/compatibility/results`にある.ゲームは次に使うために`build/compatibility`に残り,数GBになる.終わったら消す
- x86_64のLinux,Python 3.12以降,`bubblewrap`,`xvfb`,`openssl`,`libxtst6`,`xrandr`,Mesaが要る.ウィンドウは出ない

## ブランチとCI/CD

- `main`はリリースするもの,`dev`は開発中の機能.デフォルトブランチは`main`

| 変更 | 元のブランチとPRの行き先 | マージ |
| --- | --- | --- |
| jarを変えうるもの (`core/`,`Fabric/`,`Forge/`,`NeoForge/`,`gradle/`,`*.gradle.kts`,`licenses/`) と,そのdocs | `dev` | レビューの後 |
| `dev`を`main`に入れる | `main` | メンテナーがmerge commitで |
| 新しいローダーとMinecraftのバージョン (Renovate,`new-minecraft.yml`) | `main` | CIが通れば自動.落ちたら,人がブランチを直してマージする |
| ほかの全て (`.github/`,`scripts/`,`docs/`,`*.md`,`renovate.json`,`mise.toml`) | `main` | メンテナー |

- `gh pr create`は,`--base dev`を付けなければ`main`に向く
  - PRの向き先を変えたら,閉じて開き直す.変えただけではCIが動かず,前の結果が残る
- `dev`へのマージではIssueが閉じないので,`Closes #<番号>`は`main`へのPRに書く.`dev`から`main`へのPRにまとめて書く
- `dev`は消さない.`dev`から`main`へのPRはsquashしない
- `main`へのpushごとに,Releaseが`main`を`dev`にマージする.失敗したときは
  - 競合: `dev`から作ったブランチに`main`をマージし,`dev`へPRを出す.両方が`version`を上げていたら,高いほうを残す
  - HTTP 403: workflowを変更できる自分のトークンで行う (`gh api 'repos/{owner}/{repo}/merges' -f base=dev -f head=main`)
- actionはコミットのハッシュで固定し,横にバージョンを書く

### PRの確認

- `ci.yml`は,整形,ソースの検査,coreのテスト,スクリプトのテストをいつも行う
- job `uploads`は,そのPRによってReleaseが上げるjarを実行のサマリーに出す.バージョンを上げたのにchangelogが前のままなら失敗する
- 変更が影響しうるモジュールだけをビルドする (`scripts/minecraft/changed.py`)

| 変えたファイル | モジュール |
| --- | --- |
| `<ランタイム>/<モジュール>/` | そのモジュール |
| `<ランタイム>/<core>/` | そのランタイムとcoreのもの |
| `<ランタイム>/`のほかのファイル | そのランタイムのもの |
| `core/<core>/` (テストを除く) | そのcoreのもの |
| `docs/`,`config/`,`scripts/` (`compatibility/`を除く),`.github/` (`build.yml`と`actions/`を除く),`icon/` (`icon.png`を除く),coreのテスト,`*.md`,`renovate.json`,`mise.toml` | 無し |
| `core/shared/`,`gradle/`,`scripts/compatibility/`など,ほかの全て | 全て |

- 手元では`./scripts/minecraft/changed.py <base> <head>`で確かめられる
- `build.yml`は,`Forge:26.4`のようなjobをモジュールごとに動かす.jobの一覧は宣言から作る
  - jarをビルドし,最も新しいバージョンでコードをコンパイルする.クラスが違えば,最も新しいバージョンでjarが動かないかもしれないので,通知を出す
  - その後,最も古いバージョンと最も新しいバージョンのゲームで確かめる (「[実際のゲームでの確認](#実際のゲームでの確認)」を参照)
  - 全て通ったときだけ,jarを`jar-<ランタイム>-<モジュール>`に上げる.不合格なら,ログが`check-failed-<ランタイム>-<モジュール>`に7日残る
- Forgeの準備はモジュールごとに数分かかるので,結果を保存する.保存するのは`main`だけ

### 新しいローダー

- Renovateが,`newestLoader`と`newestFabricApi`をローダーごとに1つのPRで上げる.jarは変わらない.CIが通れば,Renovateが自動でマージする
  - 人のコミットがあるブランチは,更新もマージもしない.手でマージする
  - ビルドの道具,action,JDKは上げない.人が上げる
  - `renovate.json`を変えたら,`npx --yes --package renovate -- renovate-config-validator --strict`で確かめる
- `new-loaders.yml`は,範囲の中のほかのMinecraftのバージョン用の新しいローダーを,1日1回確かめる.何も変えず,jarが不合格ならIssueを作る
  - 合格したものは,artifactの`checked-versions`に90日残る.jarのバージョンを上げると,全てを確かめ直す
- 同じ失敗は1回だけ知らせる.開いているIssueはjarごとに1つで,ほかの失敗はコメントで足す
- GitHubは,リポジトリに60日間動きが無いと,定期実行のworkflowを止める.Actionsでもう一度有効にする

## CurseForgeへの公開

- 変更を公開するには,jarのバージョンをchangelogと一緒に上げ (`mise run raise`),`dev`を`main`にマージする.ほかにすることは無い
- `release.yml`は,`main`へのpushごとに動く.全てのjarをビルドして確かめ,全て合格すると,バージョンを上げたものをCurseForgeに上げる
  - 前の実行がjob「Plan the uploads」より前に失敗していれば,そのjarも含む.上げるのに失敗したjarは,後の実行が引き継がない (「[上げるのに失敗したとき](#上げるのに失敗したとき)」を参照)
  - 最初の1つを上げる前に,CurseForgeがトークンを受け付け,全てのバージョンとローダーを知っていることを確かめる.1つでもおかしければ,何も送らない
- ファイルには,範囲のうち確かめた最も新しいものまでの全てのMinecraftのリリース,ローダー,`Server`を付ける.FabricのjarはFabric APIを必須にする
  - `Forge/1.19.1`は1.20.1用のNeoForgeでも動くが,NeoForgeを付けない.プロジェクトの説明に書く
- 実行のartifactは30日残る.それまでは「Re-run failed jobs」が使える

### 設定

最初に`dev`を`main`にマージする前に,この順で1回だけ行う.

1. CurseForgeでプロジェクトを作り (Minecraft,Mods),プロジェクトIDを控える
2. <https://authors.curseforge.com/#/settings/api-tokens> でトークンを作る
3. リポジトリのSettings > Environmentsで`curseforge`を作る.「Deployment branches and tags」で`main`ブランチだけを許す.レビューは必須にしない
4. この環境に,secretの`CURSEFORGE_TOKEN`としてトークンを足す
5. この環境に,variableの`CURSEFORGE_PROJECT_ID`としてプロジェクトIDを足す.正しいプロジェクトかはスクリプトには分からないので,見比べる
6. `dev`を`main`にmerge commitでマージする

- 最初の実行で何かが足りなければ,何も送らず,後の実行もこれらのjarを自分では上げない.直してから,30日以内に「Re-run failed jobs」を押すか,`java8 java21`で手で上げる

### 上げるのに失敗したとき

- 保存されなかった最初のjarで,残りも止まる.「Send the jar」でCurseForgeの答えを見て,原因を直し,「Re-run failed jobs」を押す.足りないjarだけを送る
- ビルドか確認に失敗したら,`main`の最も新しいコミットの実行をやり直すか,直したものをpushする.次の実行が上げる
- 足りないjarを手で上げるには,`main`でReleaseを動かし,`jars`に`Forge:26.4 Fabric:26.4`のように書く.全てなら`java8 java21`.先にCurseForgeの「Files」タブを見る
- job「Look for unclear uploads」が赤いときは,タイムアウトの後など,CurseForgeがjarを持っているか分からない.やり直しても送らない.「Files」タブを見る
  - jarがあれば,そのIDを`uploads.json`の項目に`file`として足す
  - 数分たっても無ければ,手で上げる
- CurseForgeで消したファイルをもう一度上げるには,`uploads.json`からその項目を消し,手で上げる
- 新しいバージョンの後に,古いバージョンを送ることは無い

### 記録

アップロード用のAPIではプロジェクトのファイルの一覧を取れないので,ブランチ`curseforge-files`に次のファイルを置く.このブランチは消さない.

| ファイル | モジュールのディレクトリごとの中身 |
| --- | --- |
| `uploads.json` | 最後に送ったバージョン.CurseForgeが保存したと答えるまでは,`version`,送った時刻 (`sent`),1つ前の項目 (`before`).その後は,`version`とファイルのID (`file`) |
| `files.json` | 範囲がまだ広がりうるjarのファイル.`version`,`file`,付いているMinecraftのバージョン (`minecraft`),ビルドしたコミット (`commit`) |

### 公開済みのファイルにMinecraftのバージョンを足す

- `add-minecraft-versions.yml`は6時間ごとに動く.公開済みのjarの新しいMinecraftが`main`で宣言されていれば,ファイルにそのバージョンを足す.ビルドはしない
- 範囲がまだ広がりうるjarを初めて上げるまでは,失敗し続ける
- サイトでファイルのバージョンを変えたら,`files.json`の`minecraft`も変える
- バージョンを外すことは無い

| エラー | すること |
| --- | --- |
| The file ID is not known | 先にjarを上げる.上げてあれば,`files.json`に書く |
| The code changed after the upload | jarの`c`を上げる.Minecraftに関係の無い変更なら,エラーのとおりに`commit`を変える |
| CurseForge did not confirm the version | サイトに出ていれば,`files.json`の`minecraft`に足す |
| CurseForge still does not list the version | 待つ.続くなら,CurseForgeのサポートに聞く |

## ライセンス

- 本体は MIT License ([LICENSE](../../LICENSE)).全てのjarに入れる
- jarが含む Night Config は LGPL-3.0.`core/java21`のForge用とNeoForge用だけはローダーのものを使い,含まない.含むjarの`licenses/night-config/`に,ライセンスの全文と告知を入れる (元は [licenses](../../licenses))
  - Fabric用のjarは,変えずに含む (Jar-in-Jar)
  - `core/java8`のForge用とNeoForge用のjarは,クラスを`dev.sugawa.discordnotify.library.nightconfig`に移して含む

## 実装方針

### 名前空間

- `dev.sugawa`

### ModID

- `discordnotify`

### 文言

- ログ,例外,コマンドのヘルプ,設定ファイルのコメントは英語で書く
- コードのコメント,Javadoc,コミットメッセージ,Issue,PRは英語で書く
- 古いMinecraftにはSLF4Jが無いので,Log4jでログを出す.値は引数で渡す
- `docs/en`と`docs/ja`は一緒に変える
- Configの項目を変えたら,[`docs/config`](../config) にある全ての言語の例も変える.[`en_us`](../config/en_us/discordnotify-server.toml) は,`core/java21`のForgeが作るファイルと同じにする
- 例に言語を足すとき
  - `docs/config/en_us`を,Minecraftの言語ファイルの名前 (例: `ko_kr`) のディレクトリにコピーし,`language`を変える (例: `ko-KR`)
  - コメントと通知の文を,その言語ファイルの用語で翻訳する.プレイヤーの性別を決めつけない
  - 両方の`usage.md`の表に足す.`ConfigExamplesTest`は自動で見つける

### Config

- coreはConfigのファイルを読み込まない
  - coreに項目の一覧 (`ConfigItems`) があり,各ランタイムのコードがConfigプロバイダーを渡す
  - coreはConfigプロバイダーを通して値の取得,保存,再読み込みをする
- どのjarも,同じ`config/discordnotify-server.toml`を同じ形式で読む
- Fabricと,`core/java8`の全てのランタイム
  - `core/shared`の1つのプロバイダー (`TomlConfigProvider`) を使う.Fabricには標準のConfig機能が無く,古いForgeのものはバージョンによって違いすぎるため
  - tomlライブラリをjarに組み込む
  - 欠けた項目を補うだけにする.未知の項目,コメント,正しくない値はファイルに残す.`.bak`は作らない
- `core/java21`のForge,NeoForge
  - それぞれの標準のConfigの定義 (`ForgeConfigSpec`,`ModConfigSpec`) でConfigプロバイダーを実装する
  - 直すときに,未知の項目と利用者が書いたコメントは消える.元のファイルは,標準と同じ名前の`.bak`に残る
  - Forgeと1.21.11より前のNeoForgeでは,ファイルを起動時とコマンドの実行時だけ読み,ローダーの管理には登録しない.登録すると,動作中の編集で読み直されて書き換わり,停止時にも書き戻される.参加先のサーバーにも値を変えられる
  - 1.21.11以降のNeoForgeでは,`STARTUP`の種類で登録する.サーバーの設定をプレイヤーに送らないように,サーバー用の種類 (`SERVER`.26.3以降では`SYNCED`) を使わない
    - NeoForgeの標準はファイルを置き換えるので,登録の前にModが直して書く.読めないファイルと動作中に編集されたファイルも,標準には直させない
    - NeoForgeの標準の`.bak`は,Modが先に直すと動かず,privateで呼べないので自前で作る
- 権限を変えないよう,ファイルを置き換えずに上書きする
- tomlとして読めないファイルは書き換えない
  - 起動時は,理由と対処を表示してDiscordNotifyを始めない.Minecraftは動き続ける.ファイルを直して`reload`すれば始まる
  - コマンドの実行時は,何も変えずにエラーを表示し,前の値を使い続ける
- 値を変えるコマンドは,保存の直前にファイルを読み直し,対象の項目だけを変えて書く
  - 手で編集した内容を消さないため.読み直したほかの値も反映する
- 項目の順序を変えない
  - Night Configは標準では順序を保たないので,`LinkedHashMap`を使うConfigに読み込む.`core/java21`の最初のForgeとNeoForgeのNight Configはそれでも順序を失うので,これらでは`ConfigItems`の順に書く

### 多言語

- 専用サーバーのjarには英語の言語ファイルしかないので,死亡メッセージや進捗名の翻訳はDiscordNotifyが持つ
- バニラの翻訳は,サーバーのMinecraftのバージョンのものを,起動時と`language`が変わったときにMojangの配布元から取得して保存する
  - 取得が終わるまでと,取得できないときは英語を使う
  - キャッシュはMinecraftのバージョンごとに分け,あれば取得せずにそれを使う
  - `en_us`はサーバーのjarにあるので取得しない
- Modのアイテムなどの翻訳は,それぞれのModのjarにある`assets/*/lang/`から読み込む
  - フォルダ名はModIDと同じとは限らず,1つのjarに複数あることもある
  - jarの読み込みはローダーに触れるので各ランタイムに置き,読み込んだ翻訳をcoreに渡す
- 翻訳が見つからないキーは英語で表示する
- Minecraftの言語は差し替えず,Discordに送る文字列だけをこの翻訳で組み立てる
- `language`の値は,ファイル名に合わせて変換する (例: `ja-JP`は`ja_jp`)
- DiscordNotifyの通知の文は翻訳しない.`config`を直接書き換える
- 死亡の通知は,Minecraftの死亡メッセージ (`${deathMessage}`) をそのまま使う
- サーバーのコンソールに出すメッセージの言語はとりあえず英語

### Discord

- APIを直接叩く.ライブラリは使わない
  - APIバージョンは v10 を使う: <https://docs.discord.com/developers/reference>
- 送信はREST API,受信はGatewayで行う
- `bot_token`か`channel_id`が空なら接続せず,設定の方法をログに出す

#### 接続

- Intentは`GUILDS`,`GUILD_MESSAGES`,`MESSAGE_CONTENT`を使う
  - `GUILDS`はチャンネル名とロール名の取得に使う
  - `MESSAGE_CONTENT`は,利用者がDiscordのDeveloper Portalで有効にする
- 接続が切れたら再開 (Resume) し,できなければ間隔を延ばしながら接続し直す
- トークンの誤り (4004) やIntentの未許可 (4014) など,Discordが再接続しないよう定めている切断では接続し直さず,理由と対処をログに出す

#### 送信

- 順番を保って1件ずつ送る
- 429を受けたら,`Retry-After`の時間だけ待って送り直す
- Discordのサーバーのエラーと応答が無いときは,3回まで送り直す.nonceを付け,2回表示されないようにする
- 送信待ちは100件までにし,あふれたら古いものから捨ててログに出す
- サーバーが停止するときは,停止の通知を即座に送る
  - 送信が遅かったらサーバー停止メッセージを送るのを諦める (特に諦める処理はない)
  - サーバーは回線がいいネットワークを使うべき
- `allowed_mentions`の`parse`を空にし,Minecraftのチャットからメンションさせない
- アイコンは`https://api.mcheads.org/head/<名前>`で取得する
- 通知する進捗は`announce_to_chat`が有効なものだけにする.1.12より前では,代わりに実績を通知する
- サーバーに参加していない偽のプレイヤー (FakePlayer) の死亡と進捗は通知しない
  - 参加中の持ち主と同じUUIDの偽のプレイヤーが進捗を進めたときは,持ち主の達成として通知する

#### 受信

- `channel_id`のチャンネルのメッセージだけをMinecraftに送る
- 自分が送ったメッセージは,`ignore_bot`に関わらず無視する
- ユーザ,ロール,チャンネル,絵文字がメッセージに含まれていれば,IDを送らず表示名にする
- 添付ファイルはメッセージ分の後に`[ファイル名]`の形でファイル名だけを送り,URLをファイル名の部分に埋め込む
- 改行は空白に置き換え,256文字を超えた分は`…`で省略する
- `§`は装飾として解釈されるので取り除く

### その他

- Player名は DisplayName で取得する
- スレッド処理でメインスレッドを止めないようにする
  - Discordとの通信と言語ファイルの取得は別のスレッドで行い,Minecraftの操作はメインスレッドで行う
- 変数は`Placeholders`で置き換える.Discordに送る`json`には`expandJson`,Minecraftに送る`format`には`expand`を使う
  - 無い名前や,形式が`${英数字}`でない部分はそのまま残す
  - 置き換えた値の中にある`${...}`は置き換えない
  - `expandJson`は値をJSONの文字列としてエスケープするので,変数はJSONの引用符の中に書く

### コマンド

利用者向けの一覧は [usage.md](usage.md#コマンド) を参照.

- 値を変えるコマンドは,configファイルにも反映する
- その後,`botreload`の通知を送る.`reload`も送る
  - `bottoken remove`と`channel remove`は,通知を送ってから設定を消す
- `bottoken`はサーバーのコンソール (RCONを含む) からは常に実行でき,プレイヤーは`allow_player_setup_bot_token`が`true`のときだけ実行できる
  - コンソールは,実行元にエンティティがなく,権限レベルが4のもの.コンソールでもプレイヤーでもない実行元には許可しない
  - コンソールかプレイヤーが直接打ったものだけ.コマンドブロック,看板,functionからは,`execute as`でプレイヤーを実行元にしても,コンソールが`function`を実行しても断る (`CommandOrigin`)
    - チャット,本,ダイアログのクリックは,打ったものと区別できないので断らない
  - プレイヤーは,ほかのコマンドと同じく`op_permission`を満たす人だけ.`false`のときは,`true`にする方法をエラーで表示する
  - `allow_player_setup_bot_token`はコマンドで変えられない.ファイルを直接編集する
  - `false`がデフォルトなのは,プレイヤーが打つと,クライアントの`command_history.txt`にトークンが残るため
  - トークンは,コマンドの結果にもログにも出さない
    - Minecraftの構文エラーは入力を表示するので,打ち間違いには代わりに使い方を表示する.コンソールでは全てのコマンド,プレイヤーでは`bottoken`の下だけ
    - プレイヤーのほかの打ち間違いは構文エラーのままにする.本人の画面にだけ出て,ログには出ない
    - Minecraft 26.4以降は,構文解析のときに実行元の権限しか分からない (`PermissionProviderCheck`).権限レベル4のプレイヤーはコンソールと区別できないので,ほかの打ち間違いにも使い方を表示する.コマンドを実行してよいかは,どのバージョンでも実行時に確かめる
    - Minecraft 1.12.2以前のコマンドには構文の木が無いので,いつも使い方を表示する
- `reload`は手動でconfigファイルを編集したときに使う
- `message <type>`は,`enable`も`disable`も付けなければ,設定を表示するだけ
- `help`で表示される言語はとりあえず英語
