# 仕組み

[English](../en/howtowork.md)

元になる方針は [development.md](development.md#実装方針) を参照.

## アーキテクチャ

```mermaid
flowchart LR
    subgraph server[Minecraftのサーバー]
        game[Minecraft]
        subgraph mod[DiscordNotify]
            loader[ローダーのイベントとmixin]
            bridge[MinecraftBridge]
            service[BridgeService]
            sender[MessageSender]
            gateway[GatewayClient]
            language[LanguageService]
            config[ConfigProvider]
        end
    end
    discord[Discord]
    mojang[Mojang]
    file[(discordnotify-server.toml)]

    game --> loader --> bridge --> service
    service --> sender -->|REST| discord
    discord -->|Gateway| gateway --> service
    service -->|チャット| bridge --> game
    service --- config --- file
    service --- language -->|言語ファイル| mojang
```

| 部品 | 場所 | すること |
| --- | --- | --- |
| イベントとmixin | `<ランタイム>/` | ゲームで起きたことを知る |
| `MinecraftBridge` | `core/<core>/src/minecraft*`.古いバージョンでは`<ランタイム>/java8/src/main-*` | Minecraftのプレイヤーと文を,ただの値に変える.逆も行う |
| `BridgeService` | `core/shared` | 全体の開始と停止を行い,部品をつなぐ.使っている設定を持つ |
| `MessageSender` | `core/shared` | 通知を1件ずつ送る |
| `GatewayClient` | `core/shared` | メッセージを受け取る接続を保つ |
| `LanguageService` | `core/shared` | 翻訳を読み込む |
| `ConfigProvider` | `core/shared`のインターフェース | 設定ファイルを読み書きする |
| `Transport` | `core/shared`のインターフェース | HTTPとWebSocket.`core/java21`は`java.net.http`を使う.Java 8にはWebSocketが無いので,`core/java8`はソケットで自前で実装する |

- `core/shared`はMinecraftもローダーも知らないので,coreのテストはどちらも無しで動く
- 専用サーバーでだけ動く.クライアントにModがあるかは確かめない

## 開始と停止

```mermaid
stateDiagram-v2
    [*] --> Loading: サーバーの起動
    Loading --> Loaded: 設定を読めた
    Loading --> Broken: 設定を読めない
    Broken --> Running: reload
    Loaded --> Running: サーバーの起動が終わった
    Running --> Running: コマンドかreloadで設定が変わった
    Running --> [*]: サーバーの停止
    Loaded --> [*]: サーバーの停止
    Broken --> [*]: サーバーの停止
```

- Loading: 設定を読み,言語の読み込みを始める
- Running: Gatewayに接続し,`server_start`を送る.トークンかチャンネルが無ければ,設定の方法をログに出すだけにする
- 設定が変わったときに接続し直すのは,トークンが変わったか,接続を諦めていたときだけ.その後`botreload`を送る
- 停止: Gatewayを閉じ,送信待ちを捨て,専用のスレッドで`server_stop`を即座に送る.Minecraftはこれを待たない
- RCONのコマンドは別のスレッドから来るので,これらは全て`BridgeService`をロックして行う

## MinecraftからDiscordへ

```mermaid
sequenceDiagram
    participant M as Minecraft (メインスレッド)
    participant B as BridgeService
    participant S as DiscordNotify-Sender
    participant D as Discord

    M->>B: イベント
    B->>B: 翻訳し,変数を埋め,上限で切る
    B->>S: 送信待ちに入れる (100件まで)
    B-->>M: すぐに戻る
    S->>D: POST /channels/{id}/messages
    alt 成功
        D-->>S: 200
    else 送りすぎ
        D-->>S: 429, Retry-After
        S->>D: 待ってから同じメッセージ
    else サーバーのエラーか,15秒応答が無い
        S->>D: 1, 2, 4秒後に同じメッセージ
    else 拒否
        D-->>S: 400, 403, 404
        S->>S: ログに出して捨てる
    end
```

- どのメッセージにも`nonce`と`enforce_nonce`を付ける.最初の送信が実は届いていても,Discordは2つ目を表示しない
- `allowed_mentions`は,設定のJSONにあっても必ず置き換える

### イベントの取り方

ほかのModが先に取り消したり変えたりできるように,イベントは最後に読む.ローダーにイベントが無いか,移動したか,ほかのことでも呼ばれるときは,mixinを使う.

| ローダー | 起動と停止 | 参加と退出 | チャット | 進捗 | 死亡 |
| --- | --- | --- | --- | --- | --- |
| Forge 1.7.10 – 1.11.2 | イベント | イベント | イベント | 実績のイベント | イベント |
| Forge 1.12,1.12.1 | イベント | イベント | イベント | 無し | イベント |
| Forge 1.12.2 – 1.16.5 | イベント | イベント | イベント | イベント | イベント |
| Forge 1.17.1 – 1.18.2 | mixin | イベント | イベント | イベント | イベント |
| Forge 1.19 – 1.20.4 | イベント | イベント | mixin | mixin | イベント |
| Forge 1.20.6以降 | イベント | イベント | イベント | イベント | イベント |
| NeoForge | イベント | イベント | イベント | イベント | イベント |
| Fabric 1.14 – 1.15.2 | mixin | mixin | mixin | mixin | mixin |
| Fabric 1.16 – 1.20.4 | イベント | mixin | mixin | mixin | mixin |
| Fabric 1.20.5以降 | イベント | mixin | イベント | mixin | mixin |

- 1.20.1用のNeoForgeはForge 1.19 – 1.20.4と同じ.jarが同じため
- 1.11.2までのForgeは,実績を毎回知らせる.まだ持っていなくて,前提の実績を持つときだけ送る
- `core/java8`でチャットと進捗を2つのmixinで取るときは,1つ目がプレイヤーに印を付け,同じ呼び出しの中で2つ目が文を取る (`MarkedCall`).ほかのModが取り消すか例外を投げると,呼び出しの終わりが1つ目には分からないので,スタックトレースを比べる.これで`/say`などのコマンドも除ける

### ほかのModが変えたチャット

Minecraft 1.18.2までのイベントは,プレイヤーが見る行を全て持つ.

| 行 | Discordに送るもの |
| --- | --- |
| 取り消されたか,消された | 無し |
| 普通の形 (`chat.type.text`に名前と文だけ.後ろに何も足されていない) | ほかのModが変えた後の文 |
| ほかの形 | 行の全て |

これで,プレイヤーが見ていない文はDiscordに届かない.1.19からは文が名前と分かれているので,ほかのModが変えた後の文を送る.1.19用のForgeだけは,Modが`ServerChatEvent`に入れた文を無視するので,プレイヤーにもDiscordにも元の文が届く.

Fabric 1.14から1.18.2では,`handleChat`で印を付けた後,最初に全員へ送られるメッセージから文を取る.ほかのModがチャットの行より前か,行を取り消した後に自分のメッセージを全員に送ると,それをチャットとして送る.スタックトレースでは,Modが置き換えた行と区別できない.

### 文

```mermaid
flowchart LR
    A[Minecraftの文のcomponent] --> B{翻訳できるか}
    B -->|No| E[ただの文字列]
    B -->|Yes| C{選んだ言語にキーがあるか}
    C -->|Yes| D[引数を埋める] --> E
    C -->|No| F{英語にキーがあるか}
    F -->|Yes| D
    F -->|No| G[代わりの文かキー] --> E
```

## DiscordからMinecraftへ

```mermaid
flowchart TB
    A((MESSAGE_CREATE)) --> B{discord.chat.enabledで,設定したチャンネルの,メッセージか返信か}
    B -->|No| Z((無視))
    B -->|Yes| C{自分のメッセージか}
    C -->|Yes| Z
    C -->|No| D{BotかWebhookで,ignore_botか}
    D -->|Yes| Z
    D -->|No| E[メンション,絵文字,時刻,リンクを名前に変える] --> F[改行と制御文字を除き,256文字で切る] --> G[discord.chat.formatを埋め,添付ファイルを足す] --> H((メインスレッドで全プレイヤーに表示))
```

- 名前は`GUILD_CREATE`などのイベントと,メッセージ自体から取る.名前のためにAPIは呼ばない
- 分からないIDはそのまま残す
- 書いた人の名前は,Discordのサーバーでのニックネーム,グローバル名,ユーザー名の順に探す
- プレイヤーのタイムゾーンは分からないので,時刻はUTCで表示する

## Gatewayへの接続

```mermaid
stateDiagram-v2
    [*] --> Opening
    Opening --> Greeted: Hello
    Greeted --> Connected: READYかRESUMED
    Opening --> Waiting: 失敗か,30秒Helloが無い
    Greeted --> Waiting: 切断
    Connected --> Waiting: 切断
    Waiting --> Opening: 1秒から2分待つ
    Opening --> GivenUp: 再接続が禁じられた切断
    Greeted --> GivenUp: 再接続が禁じられた切断
    Connected --> GivenUp: 再接続が禁じられた切断
    GivenUp --> [*]
    Connected --> [*]: サーバーの停止かトークンの変更
```

- Helloの後,セッションがあればResumeを,無ければIdentifyを送る
- 待ち時間は1秒から倍に増やし,最大2分にする.10分つながっていれば1秒に戻す.失敗が続いても,1日のIdentifyの上限には届かない
- 再開用のアドレスから応答が無ければ,次は普通のアドレスを使う
- 次のheartbeatまでにDiscordが前のものに答えなければ,切れたとみなす
- 4004と,4010から4014で切られたら諦める.対処はログに出る.`reload`でもう一度試す

## 言語

```mermaid
flowchart TB
    A((起動か,言語の変更)) --> B[サーバーのjarの英語を使う] --> C{discordnotify/langにあるか}
    C -->|Yes| F[読む]
    C -->|No| D[Mojangから取得し,SHA-1を確かめる] --> E{成功したか}
    E -->|Yes| S[保存する] --> F
    E -->|No| G[英語のままにし,ログに出す.reloadでもう一度試す]
    F --> H[Modの言語ファイルを足す] --> I((使う))
```

- ファイルは`discordnotify/lang/<Minecraftのバージョン>/`にある
- Minecraft 1.12.2までの言語ファイルは,`.json`ではなく`.lang`

## スレッド

| スレッド | 仕事 |
| --- | --- |
| Minecraftのメインスレッド | イベントを読み,メッセージを表示する.ネットワークを待たない |
| `DiscordNotify-Sender` | 通知を送る |
| `DiscordNotify-Gateway` | Gatewayの仕事を順に全て行う |
| `DiscordNotify-GatewayAddress` | Gatewayのアドレスを聞く |
| `DiscordNotify-Language` | 言語を読み込む |
| `DiscordNotify-Http`,`DiscordNotify-WebSocket`,`DiscordNotify-WebSocket-Send` | `core/java8`の通信 |

- 全てデーモンスレッドなので,サーバーの終了を妨げない
- メッセージは,サーバーのタスクのキューを通してメインスレッドに渡す.Minecraft 1.7.10にはキューが無いので,Modが自前で持ち,tickの終わりごとに空にする

## コマンド

- コマンドとその答えは`core/shared`にあり (`CommandService`),Minecraftに触れない.Minecraft側は登録と表示だけを行う
- Minecraft 1.13からはBrigadierで登録する.打ち間違えたトークンが構文エラーに出ないように,想定外の入力を受ける引数を足す
- 1.12.2までは,Modが自分で入力を分け,補完を出す

## 制限

- サーバーが止まっている間と,接続が長く切れている間のメッセージは,後からMinecraftに出ない
- サーバーの停止時に送信待ちだった通知は,`server_stop`のほかは失われる
- 編集や削除をしても,既に送ったものは変わらない
- 使えるチャンネルは1つ.そのチャンネルのスレッドは含まない
