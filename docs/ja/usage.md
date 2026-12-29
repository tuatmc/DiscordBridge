# 使い方

[English](../en/usage.md)

DiscordNotifyは,Minecraftのサーバーに入れるModです.サーバーのチャットとDiscordのチャンネルをつなぎます.

- MinecraftからDiscordへ: チャット,入退出,進捗,死亡,サーバーの起動と停止
- DiscordからMinecraftへ: チャンネルのメッセージ

動作の仕組みは [howtowork.md](howtowork.md) を参照してください.

## jarを選ぶ

使うローダー ([Forge](#forge),[NeoForge](#neoforge),[Fabric](#fabric)) の表で,サーバーのMinecraftのバージョンの行を探します.jarのファイル名は最後の列にあります.jarの置き場所は [Readme](../../Readme.md#download) に書いてあります.

- `<version>` はこのModのバージョン (`1.0.0` など) です.jarごとに違うことがあります.最も新しいものを使ってください
- `.x` は,その数字で始まる全てのリリースを表します.例: 26.1.xは26.1,26.1.1,26.1.2
- 各表の最後の行のjarには上限がありません.確認したものより新しいMinecraftでも起動することがあります.動かなければ,新しいjarを待ってください
- ローダーは最低バージョンかそれより新しいものが必要です.ベータも数えます
- 対応しないもの: 表に無いMinecraftのバージョン,スナップショット,シングルプレイのワールド (LANに公開したものも含む)

### Forge

| Minecraft | Forgeの最低バージョン | jar |
| --- | --- | --- |
| 1.7.10 | 10.13.2.1300 | `discordnotify-1.7.10-<version>-forge.jar` |
| 1.8 – 1.8.9 | 11.14.0.1296 | `discordnotify-1.8-<version>-forge.jar` |
| 1.9 – 1.11.2 | 12.16.0.1805 | `discordnotify-1.9-<version>-forge.jar` |
| 1.12 – 1.12.1 | 14.21.0.2320 | `discordnotify-1.12-<version>-forge.jar` |
| 1.12.2 | 14.23.1.2560 | `discordnotify-1.12.2-<version>-forge.jar` |
| 1.13.2 | 25.0.107 | `discordnotify-1.13.2-<version>-forge.jar` |
| 1.14.2 – 1.14.3 | 26.0.13 | `discordnotify-1.14.2-<version>-forge.jar` |
| 1.14.4 – 1.15.2 | 28.0.45 | `discordnotify-1.14.4-<version>-forge.jar` |
| 1.16.1 – 1.16.5 | 32.0.68 | `discordnotify-1.16.1-<version>-forge.jar` |
| 1.17.1 – 1.18.2 | 37.0.68 | `discordnotify-1.17.1-<version>-forge.jar` |
| 1.19 | 41.0.1 | `discordnotify-1.19-<version>-forge.jar` |
| 1.19.1 – 1.20.4 | 42.0.0 | `discordnotify-1.19.1-<version>-forge.jar` |
| 1.20.6 – 1.21.5 | 50.0.0 | `discordnotify-1.20.6-<version>-forge.jar` |
| 1.21.6 – 1.21.10 | 56.0.0 | `discordnotify-1.21.6-<version>-forge.jar` |
| 1.21.11 | 61.0.0 | `discordnotify-1.21.11-<version>-forge.jar` |
| 26.1.x – 26.3.x | 62.0.0 | `discordnotify-26.1-<version>-forge.jar` |
| 26.4以降 | 67.0.0 | `discordnotify-26.4-<version>-forge.jar` |

### NeoForge

| Minecraft | NeoForgeの最低バージョン | jar |
| --- | --- | --- |
| 1.20.1 | 47.1.60 | `discordnotify-1.19.1-<version>-forge.jar` |
| 1.20.2 – 1.20.4 | 20.2.63-beta | `discordnotify-1.20.2-<version>-neoforge.jar` |
| 1.20.5 – 1.21.10 | 20.5.0-beta | `discordnotify-1.20.5-<version>-neoforge.jar` |
| 1.21.11 – 26.3.x | 21.11.0-beta | `discordnotify-1.21.11-<version>-neoforge.jar` |
| 26.4以降 | 26.4.0.0-beta | `discordnotify-26.4-<version>-neoforge.jar` |

- 1.20.1用のNeoForgeでは,Forge用のjarを使います

### Fabric

| Minecraft | Fabric Loaderの最低バージョン | Fabric APIの最低バージョン | jar |
| --- | --- | --- | --- |
| 1.14 – 1.15.2 | 0.13.0 | 0.2.7+build.127 | `discordnotify-1.14-<version>-fabric.jar` |
| 1.16 – 1.18.2 | 0.13.0 | 0.14.0+build.371-1.16 | `discordnotify-1.16-<version>-fabric.jar` |
| 1.19 – 1.20.4 | 0.14.6 | 0.55.1+1.19 | `discordnotify-1.19-<version>-fabric.jar` |
| 1.20.5 – 1.21.10 | 0.15.10 | 0.97.5+1.20.5 | `discordnotify-1.20.5-<version>-fabric.jar` |
| 1.21.11 | 0.17.3 | 0.139.4+1.21.11 | `discordnotify-1.21.11-<version>-fabric.jar` |
| 26.1.x – 26.3.x | 0.18.4 | 0.144.0+26.1 | `discordnotify-26.1-<version>-fabric.jar` |
| 26.4以降 | 0.20.0 | 0.169.2+26.4 | `discordnotify-26.4-<version>-fabric.jar` |

- Fabric APIは,使うMinecraftのバージョン用のものを入れます

### Java

Minecraftのバージョンに合うJavaがあれば,ほかのJavaは要りません.

| Minecraft | Java |
| --- | --- |
| 1.16.5以前 | 8.新しいアップデートを使ってください.古いものはDiscordやMojangの証明書を知らないためです.1.7.10から1.11.2のサーバーはJava 7でも動きますが,このModは動きません |
| 1.17 – 1.17.1 | 16 |
| 1.18 – 1.20.4 | 17 |
| 1.20.5 – 1.21.11 | 21 |
| 26.1以降 | 25 |

## 古いバージョンに無いもの

| Minecraft | 違い |
| --- | --- |
| 1.7.10 – 1.11.2 | まだ進捗がありません.新しく達成した実績を `advancement` の通知で送ります |
| 1.12,1.12.1 | 進捗を通知しません.`advancement` の設定は働きません |
| 1.7.10 – 1.12.2 | コマンドを入力している間,色が付きません.Tabでの補完はできます |

## 導入

| 入れる場所 | 入れるもの |
| --- | --- |
| サーバー | `mods` フォルダにjar.Fabricでは [Fabric API](https://modrinth.com/mod/fabric-api) も |
| プレイヤー | 何も要りません.Forge 1.7.10だけは,プレイヤーにもForgeが要ります (このModは要りません) |

クライアントにjarを入れても,何も起こりません.

## 設定する

### 1. Botを作る

1. [Discord Developer Portal](https://discord.com/developers/applications) を開き,「New Application」でアプリケーションを作ります
2. 「Bot」のページで「Message Content Intent」を有効にします.有効にしないと,Botは接続できません
3. 同じページで「Reset Token」を押し,トークンをコピーします.表示されるのは1回だけです.トークンを持つ人はBotを操作できるので,誰にも見せないでください
4. 「OAuth2」のページの「OAuth2 URL Generator」でスコープの `bot` を選び,次の権限を選びます
   - View Channels
   - Send Messages
   - Embed Links
5. できたURLを開き,BotをDiscordのサーバーに追加します
6. プライベートチャンネルを使うなら,そのチャンネルにBotを追加します

### 2. チャンネルIDを調べる

1. Discordの設定の「詳細設定」で「開発者モード」を有効にします
2. チャンネルを右クリックし,「チャンネルIDをコピー」を選びます

### 3. サーバーを設定する

1. Modを入れてサーバーを起動します.`config/discordnotify-server.toml` ができ,ログに `Not connected to Discord.` と出ます
2. サーバーのコンソールで次のコマンドを実行します

```
discordnotify bottoken set <token>
discordnotify channel set <channel_id>
```

3. ログに `Connected to Discord` と出て,チャンネルに通知が届きます
4. 死亡メッセージと進捗名を日本語にするには,`discordnotify language ja-JP` を実行します

- [設定ファイル](#設定ファイル) に値を書いて `discordnotify reload` を実行してもかまいません
- 通知のほかの文は設定ファイルにあります.日本語にするには,[例](#8つの言語の例) の日本語のファイルを使ってください

## コマンド

コンソールでは `/` を付けず,ゲームの中では `/` を付けます.ゲームの中では `op_permission` の権限レベルが要ります.

| コマンド | 説明 |
| --- | --- |
| `discordnotify help [command]` | コマンドの一覧か,1つの使い方を表示する |
| `discordnotify language <language>` | 死亡メッセージと進捗名の言語を設定する |
| `discordnotify bottoken set <token>` | Botのトークンを設定する |
| `discordnotify bottoken remove` | Botのトークンを削除する |
| `discordnotify channel set <channel_id>` | チャンネルを設定する |
| `discordnotify channel get` | チャンネルのIDと名前を表示する |
| `discordnotify channel remove` | チャンネルの設定を削除する |
| `discordnotify reload` | 設定ファイルを読み直す.ファイルを編集した後に使う |
| `discordnotify message <type> [enable\|disable]` | メッセージの種類ごとに,有効か無効にする.`enable` も `disable` も付けなければ,今の設定を表示する |

- `message` の種類: `player_join`,`player_leave`,`chat`,`advancement`,`death`,`server_start`,`server_stop`,`botreload`,`discordchat`.`discordchat` はDiscordからMinecraftへのチャットです
- コマンドでの変更は,設定ファイルにも書かれます
- `bottoken` は,サーバーのコンソールとRCONではいつも使えます.プレイヤーは `allow_player_setup_bot_token` が `true` のときだけ使えます.コマンドブロック,看板,functionからは使えません
- 設定を変えると,そのたびに `botreload` の通知がDiscordに届きます

## 設定ファイル

サーバーのフォルダの `config/discordnotify-server.toml` です.編集したら `discordnotify reload` を実行してください.デフォルトの値は [英語の例](../config/en_us/discordnotify-server.toml) にあります.

| 名前 | デフォルト | 説明 |
| --- | --- | --- |
| `minecraft.language` | `"en-US"` | Discordに送る死亡メッセージと進捗名の言語.`ja-JP` や `ja_jp` のように,Minecraftの言語ファイルの名前で書く.Minecraftに無い言語なら英語になる |
| `minecraft.op_permission` | `3` | コマンドに要る権限レベル (1: モデレーター,2: ゲームマスター,3: 管理者,4: サーバーオーナー) |
| `minecraft.allow_player_setup_bot_token` | `false` | `op_permission` を満たすプレイヤーが `bottoken` を使えるか.使うと,プレイヤーのPCの `command_history.txt` にトークンが残る |
| `minecraft.<type>.enabled` | `true` | この通知を送るか |
| `minecraft.<type>.json` | 埋め込み | 送るメッセージ.下を参照 |
| `discord.bot_token` | `""` | Botのトークン |
| `discord.channel_id` | `""` | チャンネルのID |
| `discord.ignore_bot` | `true` | ほかのBotとWebhookのメッセージを無視するか.自分のメッセージはいつも無視する |
| `discord.chat.enabled` | `true` | DiscordのメッセージをMinecraftに送るか |
| `discord.chat.format` | `"<${displayName}> ${message}"` | Minecraftでの表示の形 |

### 8つの言語の例

どのファイルも,デフォルトの値が全て書かれた設定ファイルです.`language`,通知の文,コメントがその言語になっています.

| 言語 | ファイル |
| --- | --- |
| 英語 (English) | [`en_us`](../config/en_us/discordnotify-server.toml) |
| 簡体字中国語 (简体中文) | [`zh_cn`](../config/zh_cn/discordnotify-server.toml) |
| スペイン語 (Español) | [`es_es`](../config/es_es/discordnotify-server.toml) |
| ブラジルポルトガル語 (Português) | [`pt_br`](../config/pt_br/discordnotify-server.toml) |
| ロシア語 (Русский) | [`ru_ru`](../config/ru_ru/discordnotify-server.toml) |
| ドイツ語 (Deutsch) | [`de_de`](../config/de_de/discordnotify-server.toml) |
| 日本語 | [`ja_jp`](../config/ja_jp/discordnotify-server.toml) |
| フランス語 (Français) | [`fr_fr`](../config/fr_fr/discordnotify-server.toml) |

1. サーバーに `config/discordnotify-server.toml` がもうあれば,`bot_token` と `channel_id`,ほかに変えた値を控えます.このファイルは例に置き換わります
2. 例を,サーバーのフォルダの `config/discordnotify-server.toml` にコピーします
3. `bot_token` と `channel_id` を書きます
4. サーバーを起動します.動いていれば,`discordnotify reload` を実行します

- Minecraft 1.20.5以降のForgeとNeoForgeでは,ファイルを読んだときにコメントが英語になります.通知の文は変わりません

### 通知

`json` はDiscordのAPIの [「Create Message」](https://docs.discord.com/developers/resources/message#create-message) の本文です.自由に変えられます.例えば,埋め込みをやめて文だけにできます.

```toml
[minecraft.chat]
enabled = true
json = '''
{ "content": "**${displayName}**: ${message}" }
'''
```

| 種類 | 送るとき | 使える変数 |
| --- | --- | --- |
| `player_join` | プレイヤーが参加した | `${displayName}`,`${avatarUrl}` |
| `player_leave` | プレイヤーが退出した | `${displayName}`,`${avatarUrl}` |
| `chat` | プレイヤーがチャットに書いた | `${displayName}`,`${avatarUrl}`,`${message}` |
| `advancement` | Minecraftがチャットで知らせる進捗を,プレイヤーが達成した | `${displayName}`,`${avatarUrl}`,`${advancementTitle}` |
| `death` | プレイヤーが死亡した | `${displayName}`,`${avatarUrl}`,`${deathMessage}` |
| `server_start` | サーバーが起動した | 無し |
| `server_stop` | サーバーが停止する | 無し |
| `botreload` | コマンドが設定を変えたか,読み直した | 無し |

- `${avatarUrl}` はプレイヤーの頭の画像のURL (`https://api.mcheads.org/head/<名前>`) です
- 変数はJSONの引用符の中に書きます.値の中の引用符と改行はエスケープされます
- Discordの上限より長い文は切られ,最後が `…` になります
- JSONやチャットに何を書いても,誰にもメンションしません
- `/say`,`/me`,`/tell`,`/teammsg` は送りません

### Discordからのメッセージ

- Minecraftに送るのは,設定したチャンネルのメッセージと返信だけです
- メンション,チャンネル,カスタム絵文字は名前で表示します
- 改行は空白になり,256文字を超えた分は切られます
- 添付ファイルは,メッセージの後に `[ファイル名]` と表示します.クリックすると開けます

### ファイルの扱い

- UTF-8 (BOM無し) で保存してください
- Minecraft 1.20.5と1.20.6のForgeとNeoForgeでは,絵文字を `\UXXXXXXXX` の形で書かないでください.違う文字として読まれます.絵文字をそのまま書いてください
- 読めないファイルは書き換えません.サーバーの起動時なら,DiscordNotifyだけが始まらず,Minecraftは動きます.編集した後なら,前の設定を使い続けます.直す所はログに出ます
- 欠けた項目は,デフォルトの値で補います
- 正しくない値は,デフォルトの値に置き換えて使い,ログに出します
- そのほかの扱いは,jarによって違います

| jar | 自分で書いたコメントと未知の項目 | バックアップ |
| --- | --- | --- |
| Fabric用.Minecraft 1.20.4以前のForge用とNeoForge用 | 残る.正しくない値もファイルに残る | 無し |
| Minecraft 1.20.5以降のForge用とNeoForge用 | ファイルを直すときと,コマンドで値を変えるときに消える | 前のファイルが `discordnotify-server-1.toml.bak` に残る.5つまで残り,1が最も新しい |

## よくあるエラー

サーバーのログに出ます.

| ログ | すること |
| --- | --- |
| `Not connected to Discord.` | BotのトークンかチャンネルIDがありません.設定の方法が同じ行に出ます |
| `... the bot token is incorrect (code 4004)` | トークンをもう一度コピーし,`discordnotify bottoken set <token>` で設定します |
| `... the Message Content Intent is not enabled for the bot (code 4014)` | 有効にし (「[Botを作る](#1-botを作る)」を参照),`discordnotify reload` を実行します |
| `Dropped a message rejected by Discord: HTTP 403 ...` | Botがチャンネルを見られないか,書き込めません.Botの権限を確かめます |
| `Dropped a message rejected by Discord: HTTP 404 ...` | チャンネルIDが違うか,チャンネルが消されています |
| `The ... notification was not sent: ... is invalid` | JSONに誤りがあります.場所が同じ行に出ます |
| `DiscordNotify did not start.` | 設定ファイルが読めません.直して `discordnotify reload` を実行します |
| `Could not download the language ...` | サーバーからMojangにつながりません.`discordnotify reload` が成功するまで英語になります |
| `Reconnecting in ... s` | Discordとの接続が切れました.後で `Connected to Discord` と出れば,何もしなくてかまいません |

- サーバーがHTTPプロキシを通すなら,Javaに `-Dhttps.proxyHost=<host> -Dhttps.proxyPort=<port>` を付けて起動します.パスワードの要るプロキシには対応しません

### Minecraftとローダーの問題

このModが無くても起こります.

| バージョン | 問題 | すること |
| --- | --- | --- |
| Forge 1.7.10 | Forgeの無いプレイヤーが参加できない | プレイヤーもForgeを入れる |
| Forge 11.14.0.1296 (1.8),33.0.0 (1.16.2),50.0.0 (1.20.6),56.0.0 (1.21.6) | Forgeの無いプレイヤーが切断される | より新しいForgeを使う |
| Forge 12.18.0.2001 (1.10.2),38.0.0 (1.18) | サーバーが起動しない | より新しいForgeを使う |
| Forge 51.0.33 (1.21),53.0.0 (1.21.3),59.0.0 (1.21.9) | `stop` の後,サーバーのプロセスが終わらないことがある | ワールドの保存がログに出た後,プロセスを手で終わらせる |
| 26.1.2と26.2のNeoForge | Fabric APIを入れたプレイヤーが参加すると,サーバーが落ちることがある ([詳細](https://github.com/tuatmc/DiscordNotify/issues/19#issuecomment-7750016118)) | Fabric APIを外して参加する |
| 26.4のNeoForge | Modの無いプレイヤーが,参加の途中で切断されることがある ([詳細](https://github.com/tuatmc/DiscordNotify/issues/79)) | もう一度参加する |
| Fabric Loader 0.18.4とFabric API 0.144.0+26.1 | ログに `JAVA_25` についてのMixinの警告が出る | 何もしなくてよい |

## ほかのMod

- ほかのModがチャットを消したか,死亡を防いだときは,何も送りません
- ほかのModがチャットを変えたときは,変えた後の文を送ります.Minecraft 1.18.2以前で,行の形が `<名前> 文` でなくなったか,文が足されたときは,行を全て送るので,名前が2回出ることがあります
  - 1.19用のForgeは,この変更をForge自身が無視するので,プレイヤーにもDiscordにも元の文が届きます
  - 1.14から1.18.2のFabricで,ほかのModがチャットの処理中に自分のメッセージを全員に送ると,それがプレイヤーのチャットとしてDiscordに送られることがあります
- Modのアイテムやモブの名前は,そのModの言語ファイルで翻訳します.Minecraft 1.12.2以前では,Modがコードの中で足した翻訳は見つかりません
- 機械などが使う偽のプレイヤーの死亡と進捗は送りません.持ち主が参加していれば,その進捗は持ち主のものとして送ります

## プライバシー

サーバーは次のアドレスにつなぎます.添付ファイルを開くとき以外,プレイヤーがこのModのためにどこかへつなぐことはありません.

| アドレス | 送るもの |
| --- | --- |
| `discord.com`,`*.discord.gg` | 通知とBotのトークン.プレイヤーの名前,チャット,死亡,進捗は,チャンネルを読める人全てに見えます.プレイヤーに伝えてください |
| `piston-meta.mojang.com`,`resources.download.minecraft.net` | プレイヤーについては何も送りません.言語ファイルを1回だけ取得し,`discordnotify/lang` に保存します |

- 頭の画像は,Discordが `api.mcheads.org` から読み込みます.そのため,このサイトにプレイヤーの名前が伝わります
- Botのトークンは,設定ファイルに暗号化せずに書かれます.このModがログに出すことはありません.ほかの人に見られたら,Developer Portalでリセットしてください

## 確かめていないこと

- 本物のDiscordのBot.ゲームでの確認は,全てDiscordの代わりのものを使っています
- 多くのプレイヤーが同時に参加しているとき
- Fabric API以外のModとの組み合わせ
