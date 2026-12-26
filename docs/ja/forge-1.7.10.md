# Forge 1.7.10 / GTNH

GTNHのmodern Java環境に, DiscordBridgeのチャット連携・実績・死亡・参加退出・起動停止通知を追加するモジュールです。通知テンプレート, 設定, Discord REST/Gatewayは現行版と同じcoreを使用します。

## 対象

- Minecraft 1.7.10 / Forge 10.13.4.1614
- **Java 21以降**。Java 8とJava 17は今回のjarの対象外です。
- modern Javaで起動できる環境。GTNH 2.9.3のJava 17+配布をJava 21/25で起動する構成を主対象にしています。
- GTNH以外では, [lwjgl3ify 3.1.0のサーバー手順](https://github.com/GTNewHorizons/lwjgl3ify/blob/3.1.0/README.MD#server) に従ったForge, lwjgl3ify, UniMixins構成を使用します。Forgeだけを新しいJavaで直接起動する構成ではありません。
- 専用サーバー用です。クライアントへの導入は不要で, クライアントから設定・トークンを読み出す通信は追加しません。
- Bukkit系ハイブリッドサーバーや他の旧Forge版は対象外です。

coreはJava 21のHTTP/WebSocket APIや言語機能を使います。Java 8へ対応するには通信実装も含む別の移植が必要になるため, 共通処理を維持してGTNHを優先しています。

## 導入

1. サーバーを停止し, ワールド・設定・既存のDiscord連携jarをバックアップします。
2. 他のDiscord連携modをmodsから外し, `discordbridge-<version>-forge-1.7.10-10.13.4.1614.jar`をmodsへ入れます。2つを同時に起動すると重複通知になります。
3. 起動すると `config/discordbridge-server.toml` を生成します。BotトークンとチャンネルIDが未設定ならDiscordへ接続しません。
4. サーバーを停止するか, ファイルを編集後にコンソールで`discordbridge reload`を実行します。設定の項目は現行版と共通です。

日本語テンプレートは [docs/config/ja_jp.toml](../config/ja_jp.toml) を使用できます。`minecraft.language = "ja-JP"`で実績名と死亡メッセージの翻訳を選び, `discord.bot_token`と`discord.channel_id`を設定してください。既存のトークンを公開リポジトリや配布ZIPへ含めないでください。

`discordbridge help`, `language`, `channel`, `message`, `reload`, `bottoken`の各コマンドに対応します。操作権限は共通の`op_permission`設定を参照します。トークン操作はコンソール/RCON, または明示的に許可されたプレイヤーだけが可能です。コマンドブロック等はトークンを設定できません。

旧RCONは別スレッドで動くため, コマンド処理をサーバースレッドへ移してから応答します。停止中・キュー満杯・待機時間超過では失敗を返し, 設定を複数スレッドで同時に書き換えません。

## 翻訳

- バニラは `en_US.lang` とMojangの `ja_JP.lang` などの旧形式を読みます。取得した翻訳は `discordbridge/lang/1.7.10/` にキャッシュします。
- Mod jarと開発用ディレクトリの `assets/*/lang/*.lang` も読みます。言語ファイル名の大文字・小文字を許容します。
- IC2の `ic2/lang/*.properties` など, 独自形式・配置の言語ファイルは読みません。該当する実績名には別途上書き翻訳が必要です。全Modの全実績が日本語になる保証ではありません。
- 最優先の手動翻訳は **`config/discordbridge/lang/ja_jp.lang`** に置きます。内容はUTF-8の`key=value`形式です。WindowsのUTF-8 BOMにも対応します。
- ファイルがないキーは収集済みの英語へフォールバックし, 英語もなければキー名を表示します。ネットワークからバニラの日本語を取得できなくても, Modや手動翻訳の日本語は使用します。
- Minecraft本体の言語・他プレイヤーの表示は変更しません。

手元にGTNHのtxloader形式の翻訳overlay ZIPがある場合は, 付属スクリプトで通知用の翻訳を生成できます。

```powershell
python scripts/import_legacy_translations.py "GTNH-Japanese-Overlay.zip" "S:\Minecraft\server\config\discordbridge\lang\ja_jp.lang"
```

`load`を名前順に結合した後, `forceload`を優先します。既存ファイルを置き換えるときは`--replace`を指定し, 元ファイルは日時付き`.bak`へ保存します。これは通知用の統合表であり, txloader自体をサーバーへ導入する必要はありません。Forge設定形式の`GregTech_ja_JP.lang` (`languagefile { S:... }`) は通常の.langではないため, このスクリプトでは取り込みません。

翻訳を配置・編集したらDiscordBridgeを再読み込みするか, サーバーを再起動してください。

## 1.7.10固有の動作

- 現行版の`minecraft.advancement`と`${advancementTitle}`を, 旧実績にもそのまま使用します。
- 対象はForgeの実績イベントです。BetterQuestingのクエスト達成通知は追加しません。
- 既に解除済みの実績と, 親実績が未解除で実際には取得できない実績を通知しません。
- 次のサーバーティックで実際の取得を確認し, 後からキャンセルされた実績と同時の重複イベントを通知しません。`announce-player-achievements=false`も尊重します。
- FakePlayerやサーバーに参加していないプレイヤーのイベントは通知しません。今回の1.7.10版では, FakePlayerのUUIDが参加中の所有者と同じ場合も除外します。
- Modが既に英語の文字列へ変換した固有名は翻訳キーが残っていないため再翻訳できません。翻訳キーを持つ実績タイトルや死亡文を翻訳します。
- Discordから届いたメッセージはキューを経由し, Minecraftのサーバースレッドから表示します。添付リンクも表示します。
- Gson, SLF4J, Night Configはjar内部の専用パッケージへ移し, 1.7.10や他modの同名ライブラリとの競合を避けます。ログはサーバーのLog4jへ送ります。

## ビルドと検証

ビルド自体はJDK 25でGradleを動かし, JDK 21を`JDK_21`で指定します。

```powershell
.\gradlew.bat :core:test :config-file:test :Forge:1.7.10:build
python -m unittest discover -s scripts
python scripts/server_check.py Forge:1.7.10 --accept-eula
```

最後のコマンドは固定版のForge/lwjgl3ify/UniMixinsで隔離した最小サーバーを作り, 実際のreobfuscate済みjarの起動・コマンド・停止を検証します。localhostの空きポートと新規ワールドを使い, Discord認証情報は設定しません。GTNH固有のmodとの組み合わせは, 別途GTNHの開発用コピーでも確認してください。

MinecraftのEULAに同意した場合だけ`--accept-eula`を指定してください。Night Configのライセンス・同梱物の告知はjar内の`licenses/night-config/`にあります。

開発用の実サーバーで翻訳とSRG名の呼出しを確認する場合は, `:Forge:1.7.10:reobfSmokeProbeJar`で別の検証jarを作れます。`Forge/1.7.10/build/smoke-test/`の`-dev`でないjarを隔離環境だけに入れ, 日本語キャッシュが作成された後にコンソールで`discordbridgeprobe`を実行します。`NOT_READY`なら数秒後に再実行し, `PASS COMPLETE`を確認します。このprobeは配布modへ含めず, Discord通信や実プレイヤーのイベントを発生させません。
