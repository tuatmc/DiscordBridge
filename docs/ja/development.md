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
| `core/src/minecraft-<バージョン>` | 上のうち,Minecraftのバージョンで違うコードとリソース.どのバージョンにも同じクラス名で置く |
| `<ランタイム>/src` | バージョンで変わらない,ランタイムに触れるコードとリソース. |
| `<ランタイム>/<バージョン>/src` | バージョンで違う,ランタイムに触れるコード |

- バージョンで違うコードは小さいクラスに分け,中身が同じバージョンがあってもそれぞれに置く
  - mixinは,引数の型や数が違うものだけを各バージョンに置く
- 上の共有のディレクトリの読み込みなど,ランタイムに共通のビルドの設定は`gradle/mod.gradle.kts`に置く
- 共有するコードはJava 21の構文で書く
- 共有するコードのテストは,重複して実行しないように`Fabric/26.3`だけに置く
- 整形と検査は,ファイルがある`core`,ランタイム,バージョンのモジュールで1回だけ行う
- Minecraft,Fabric API,Fabric Loader,Forge,NeoForgeの版は`gradle/libs.versions.toml`にバージョンごとに書く

## 対応バージョン

| ランタイム | 対応バージョン | 対応 |
| --- | --- | --- |
| Fabric | 26.3 | 予定 |
| .. | 26.2 | 予定 |
| .. | 26.1.2 | 予定 |
| .. | 1.21.1 | 予定 |
| Forge | 26.3 | 予定 |
| .. | 26.2 | 予定 |
| .. | 26.1.2 | 予定 |
| .. | 1.21.1 | 予定 |
| NeoForge | 26.3 | 予定 |
| .. | 26.2 | 予定 |
| .. | 26.1.2 | 予定 |
| .. | 1.21.1 | 予定 |

- Fabric版はFabric APIが必要

## CI/CD

- GitHub ActionsでCI/CDを行う
- リンターも行う
- ビルドはGitHub Actionsで行う
  - Release にビルド済みのjarをアップロードする
- Modのランタイムの新しいバージョンがでたらrenovateでPRを作る
  - ビルドが通らなければそのrenovateが作ってきたPRのブランチで作業する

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
  - coreはConfigプロバイダーを通して値を取得する
- Forge,NeoForge
  - それぞれの標準のConfig機能でConfigプロバイダーを実装する
  - NeoForgeでは,サーバの設定をプレイヤーに送らないように,サーバ用の種類 (`SERVER`.26.3では`SYNCED`) を使わない
  - NeoForgeでは,tomlとして読めないファイルと動作中に編集されたファイルを標準の機能に作り直させず,起動時に読んだ値を使い続ける
  - NeoForgeでは,欠けた項目などを補うときに,未知の項目と利用者が書いたコメントは消える.元のファイルは`.bak`に残る
  - Forgeでは,標準のConfigの定義 (`ForgeConfigSpec`) でファイルを1回だけ読み,Forgeの管理には登録しない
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
  - サーバは,理由と対処を表示してDiscordBridgeを始めない.Minecraftは動き続ける
  - クライアントは,エラーをログに出してデフォルトの値を使う

### 多言語

- 専用サーバーのjarには英語の言語ファイルしかないので,死亡メッセージや進捗名の翻訳はDiscordBridgeが持つ
- バニラの翻訳は,各バージョンのバニラのアセット(`例: ja_jp.json`)を`core/src/minecraft-<バージョン>`にコピーする
  - `en_us.json`はサーバーのjarにあるのでコピーしない
  - language の言語ファイルを初回起動時にMojangの配布元から取得して保存する
    - 取得できなければ en_us を使う
    - キャッシュをし, 起動時にキャッシュがあればそれを使う
- Modのアイテムなどの翻訳は,それぞれのModのjarにある`assets/<modid>/lang/`から読み込む
  - jarの読み込みはランタイムに触れるので各ランタイムに置き,読み込んだ翻訳をcoreに渡す
- 翻訳が見つからないキーはen_usで表示する
- Minecraftの言語は差し替えず,Discordに送る文字列だけをこの翻訳で組み立てる

### その他

- Player名は DisplayName で取得する
- DiscordにはAPIを直接叩く.ライブラリは使わない
  - APIバージョンは v10 を使用
  - https://docs.discord.com/developers/reference
- スレッド処理でメインスレッドを止めないようにする
- 自分が送ったメッセージは無視する
- Discordに送るときは`allowed_mentions`の`parse`を空にし,Minecraftのチャットからメンションさせない
- アイコンはhttps://api.mcheads.org/で取得
- Discordに通知する進捗は announce_to_chat が有効なものだけにする
- Discordのサーバ名,チャンネル名,ユーザ名がメッセージに含まれていればIDを送らず表示名にフォーマットする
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

## Config (default)

```toml
[minecraft]
language = "en-US" # Discordに通知するメッセージの言語
op_permission = 3 # DiscordBridgeのコマンドを実行できるMinecraftのop権限のレベル (0 全員, 1 モデレーター, 2 ゲームマスター, 3 管理者(default), 4 サーバーオーナー)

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
        "description": "${deathMessage}",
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
        "title": "サーバーが起動しました！ :white_check_mark:"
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
        "title": "サーバーが停止しました！ :x:"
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
        "author": {
          "name": "DiscordBridgeの設定を再読み込みしました！",
          "icon_url": "${avatarUrl}"
        },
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

- `help` 以外はconfigの値を変更してconfigファイルにも反映する
- `help` 以外はbotreloadの通知を送る
- `reload` は手動でconfigファイルを編集したときに使う

### 一覧

- `discordbridge help` DiscordBridgeのコマンド一覧を表示する
- `discordbridge help <command>` DiscordBridgeのコマンドの使い方を表示する
- `discordbridge language <language>` Discordに通知するメッセージの言語を設定する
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
