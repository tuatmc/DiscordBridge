# How to use

[日本語](../ja/usage.md)

DiscordNotify is a mod for Minecraft servers. It connects the chat of the server with a channel of Discord.

- Minecraft to Discord: chat, players who join and leave, advancements, deaths, start and stop of the server
- Discord to Minecraft: the messages of the channel

See [howtowork.md](howtowork.md) for how it works.

## Choose the jar

Go to the table of your loader ([Forge](#forge), [NeoForge](#neoforge), [Fabric](#fabric)) and find the Minecraft version of your server. The file name of the jar is in the last column. The jars are at the place that the [Readme](../../Readme.md#download) names.

- `<version>` is the version of this mod, such as `1.0.0`. It can differ between the jars. Use the newest one
- `.x` means every release that starts with that number. Example: 26.1.x is 26.1, 26.1.1 and 26.1.2
- The jar in the last row of each table has no upper limit. It may also start on Minecraft versions newer than those it was tested with. If it does not work there, wait for a new jar
- Your loader must be the minimum version or newer. Betas count too
- Not supported: Minecraft versions that are not in the table, snapshots, and singleplayer worlds, also when they are opened to LAN

### Forge

| Minecraft | Minimum Forge | Jar |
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
| 26.4 or later | 67.0.0 | `discordnotify-26.4-<version>-forge.jar` |

### NeoForge

| Minecraft | Minimum NeoForge | Jar |
| --- | --- | --- |
| 1.20.1 | 47.1.60 | `discordnotify-1.19.1-<version>-forge.jar` |
| 1.20.2 – 1.20.4 | 20.2.63-beta | `discordnotify-1.20.2-<version>-neoforge.jar` |
| 1.20.5 – 1.21.10 | 20.5.0-beta | `discordnotify-1.20.5-<version>-neoforge.jar` |
| 1.21.11 – 26.3.x | 21.11.0-beta | `discordnotify-1.21.11-<version>-neoforge.jar` |
| 26.4 or later | 26.4.0.0-beta | `discordnotify-26.4-<version>-neoforge.jar` |

- NeoForge for 1.20.1 uses the jar for Forge

### Fabric

| Minecraft | Minimum Fabric Loader | Minimum Fabric API | Jar |
| --- | --- | --- | --- |
| 1.14 – 1.15.2 | 0.13.0 | 0.2.7+build.127 | `discordnotify-1.14-<version>-fabric.jar` |
| 1.16 – 1.18.2 | 0.13.0 | 0.14.0+build.371-1.16 | `discordnotify-1.16-<version>-fabric.jar` |
| 1.19 – 1.20.4 | 0.14.6 | 0.55.1+1.19 | `discordnotify-1.19-<version>-fabric.jar` |
| 1.20.5 – 1.21.10 | 0.15.10 | 0.97.5+1.20.5 | `discordnotify-1.20.5-<version>-fabric.jar` |
| 1.21.11 | 0.17.3 | 0.139.4+1.21.11 | `discordnotify-1.21.11-<version>-fabric.jar` |
| 26.1.x – 26.3.x | 0.18.4 | 0.144.0+26.1 | `discordnotify-26.1-<version>-fabric.jar` |
| 26.4 or later | 0.20.0 | 0.169.2+26.4 | `discordnotify-26.4-<version>-fabric.jar` |

- Use the Fabric API for your Minecraft version

### Java

The mod needs no other Java than the one for your Minecraft version.

| Minecraft | Java |
| --- | --- |
| 1.16.5 and earlier | 8. Use a current update of it, because old ones do not know the certificates of Discord and Mojang. The servers of 1.7.10 to 1.11.2 also run on Java 7, but the mod does not |
| 1.17 – 1.17.1 | 16 |
| 1.18 – 1.20.4 | 17 |
| 1.20.5 – 1.21.11 | 21 |
| 26.1 or later | 25 |

## What is missing on old versions

| Minecraft | Difference |
| --- | --- |
| 1.7.10 – 1.11.2 | There are no advancements yet. New achievements are sent as the `advancement` notification |
| 1.12, 1.12.1 | Advancements are not sent. The settings of `advancement` do nothing |
| 1.7.10 – 1.12.2 | The commands have no colors while you type them. Tab works |

## Installation

| Where | What |
| --- | --- |
| Server | The jar in the `mods` folder. For Fabric also [Fabric API](https://modrinth.com/mod/fabric-api) |
| Players | Nothing. Only on Forge 1.7.10 they need Forge, but not this mod |

The jar does nothing on a client.

## Set up

### 1. Create the bot

1. Open the [Discord Developer Portal](https://discord.com/developers/applications) and create an application with "New Application"
2. On the "Bot" page, turn on "Message Content Intent". Without it, the bot cannot connect
3. On the same page, press "Reset Token" and copy the token. It is shown only once. Whoever has it can control the bot, so do not show it to anyone
4. On the "OAuth2" page, select the scope `bot` in the "OAuth2 URL Generator", and then these permissions
   - View Channels
   - Send Messages
   - Embed Links
5. Open the generated URL and add the bot to your Discord server
6. If the channel is private, add the bot to it

### 2. Get the channel ID

1. In the settings of Discord, open "Advanced" and turn on "Developer Mode"
2. Right-click the channel and select "Copy Channel ID"

### 3. Set up the server

1. Start the server with the mod. It creates `config/discordnotify-server.toml` and logs `Not connected to Discord.`
2. Type this in the server console

```
discordnotify bottoken set <token>
discordnotify channel set <channel_id>
```

3. `Connected to Discord` appears in the log, and the channel gets a notification
4. To get the death messages and the names of advancements in another language, set it. Example: `discordnotify language ja-JP`

- You can also write the values into the [config file](#config) and then run `discordnotify reload`
- The other texts of the notifications are in the config file. To have them in another language, use one of the [examples](#examples-in-eight-languages)

## Commands

In the console without `/`, in the game with `/`. In the game, you need the permission level of `op_permission`.

| Command | Description |
| --- | --- |
| `discordnotify help [command]` | Shows all commands, or how to use one |
| `discordnotify language <language>` | Sets the language of the death messages and the names of advancements |
| `discordnotify bottoken set <token>` | Sets the bot token |
| `discordnotify bottoken remove` | Removes the bot token |
| `discordnotify channel set <channel_id>` | Sets the channel |
| `discordnotify channel get` | Shows the ID and the name of the channel |
| `discordnotify channel remove` | Removes the channel |
| `discordnotify reload` | Reads the config file again. Use it after you have edited the file |
| `discordnotify message <type> [enable\|disable]` | Turns a type of message on or off. Without `enable` or `disable`, it shows the setting |

- Types of `message`: `player_join`, `player_leave`, `chat`, `advancement`, `death`, `server_start`, `server_stop`, `botreload`, `discordchat`. `discordchat` is the chat from Discord to Minecraft
- The commands write their changes into the config file
- `bottoken` always works in the server console and over RCON. Players can use it only if `allow_player_setup_bot_token` is `true`. It never works from command blocks, signs and functions
- Each change sends the `botreload` notification to Discord

## Config

The file is `config/discordnotify-server.toml` in the folder of the server. Run `discordnotify reload` after you have edited it. The [English example](../config/en_us/discordnotify-server.toml) has the default values.

| Name | Default | Description |
| --- | --- | --- |
| `minecraft.language` | `"en-US"` | Language of the death messages and the names of advancements in Discord. Write it like the name of a language file of Minecraft, such as `ja-JP` or `ja_jp`. If Minecraft does not have it, English is used |
| `minecraft.op_permission` | `3` | Permission level that the commands need (1: moderator, 2: gamemaster, 3: admin, 4: owner) |
| `minecraft.allow_player_setup_bot_token` | `false` | Whether players with `op_permission` can use `bottoken`. If they do, the token stays in `command_history.txt` on their PC |
| `minecraft.<type>.enabled` | `true` | Whether to send this notification |
| `minecraft.<type>.json` | An embed | The message, as described below |
| `discord.bot_token` | `""` | The bot token |
| `discord.channel_id` | `""` | The ID of the channel |
| `discord.ignore_bot` | `true` | Whether to ignore the messages of other bots and webhooks. The own messages are always ignored |
| `discord.chat.enabled` | `true` | Whether to send the messages of Discord to Minecraft |
| `discord.chat.format` | `"<${displayName}> ${message}"` | How they look in Minecraft |

### Examples in eight languages

Each file is a complete config with the default values. `language`, the texts of the notifications and the comments are in its language.

| Language | File |
| --- | --- |
| English | [`en_us`](../config/en_us/discordnotify-server.toml) |
| Simplified Chinese (简体中文) | [`zh_cn`](../config/zh_cn/discordnotify-server.toml) |
| Spanish (Español) | [`es_es`](../config/es_es/discordnotify-server.toml) |
| Brazilian Portuguese (Português) | [`pt_br`](../config/pt_br/discordnotify-server.toml) |
| Russian (Русский) | [`ru_ru`](../config/ru_ru/discordnotify-server.toml) |
| German (Deutsch) | [`de_de`](../config/de_de/discordnotify-server.toml) |
| Japanese (日本語) | [`ja_jp`](../config/ja_jp/discordnotify-server.toml) |
| French (Français) | [`fr_fr`](../config/fr_fr/discordnotify-server.toml) |

1. If the server already has `config/discordnotify-server.toml`, note its `bot_token` and `channel_id`, and what else you have changed. The example replaces this file
2. Copy the example to `config/discordnotify-server.toml` in the folder of the server
3. Write `bot_token` and `channel_id` into it
4. Start the server, or run `discordnotify reload` if it is running

- On Forge and NeoForge for Minecraft 1.20.5 and later, the comments become English as soon as the file is read. The texts of the notifications stay

### Notifications

`json` is the body of ["Create Message"](https://docs.discord.com/developers/resources/message#create-message) of the Discord API. You can change it freely, for example to plain text:

```toml
[minecraft.chat]
enabled = true
json = '''
{ "content": "**${displayName}**: ${message}" }
'''
```

| Type | Sent when | Variables |
| --- | --- | --- |
| `player_join` | A player joins | `${displayName}`, `${avatarUrl}` |
| `player_leave` | A player leaves | `${displayName}`, `${avatarUrl}` |
| `chat` | A player writes in the chat | `${displayName}`, `${avatarUrl}`, `${message}` |
| `advancement` | A player makes an advancement that Minecraft announces in the chat | `${displayName}`, `${avatarUrl}`, `${advancementTitle}` |
| `death` | A player dies | `${displayName}`, `${avatarUrl}`, `${deathMessage}` |
| `server_start` | The server has started | None |
| `server_stop` | The server stops | None |
| `botreload` | A command has changed or reloaded the settings | None |

- `${avatarUrl}` is the URL of a picture of the head of the player, `https://api.mcheads.org/head/<name>`
- Write the variables between the quotes of the JSON. Quotes and line breaks in their values are escaped
- Text that is longer than Discord allows is cut and ends with `…`
- Nobody is mentioned, whatever the JSON or the chat says
- `/say`, `/me`, `/tell` and `/teammsg` are not sent

### Messages from Discord

- Only messages and replies of the channel are sent to Minecraft
- Mentions, channels and custom emoji appear with their names
- A line break becomes a space, and everything after 256 characters is cut
- An attachment appears as `[file name]` after the message. Click it to open the file

### The file

- Save it as UTF-8 without BOM
- On Forge and NeoForge for Minecraft 1.20.5 and 1.20.6, do not write emoji as `\UXXXXXXXX`, because it is read as another character. Write the emoji itself
- If it cannot be read, it is not changed. At the start of the server, DiscordNotify then does not start, but Minecraft does. After an edit, the settings from before stay in use. The log says what to fix
- Missing items are added with their default values
- An invalid value is replaced by the default, and the log says so
- What happens to the rest depends on the jar

| Jar | Your own comments and unknown items | Backup |
| --- | --- | --- |
| Fabric. Forge and NeoForge for Minecraft 1.20.4 and earlier | Stay. An invalid value stays in the file too | None |
| Forge and NeoForge for Minecraft 1.20.5 and later | Are removed when the file is corrected or a command changes it | The file from before is kept as `discordnotify-server-1.toml.bak`. Up to 5 are kept, and 1 is the newest |

## Common errors

They are in the server log.

| Log | What to do |
| --- | --- |
| `Not connected to Discord.` | The bot token or the channel ID is missing. The line says how to set it |
| `... the bot token is incorrect (code 4004)` | Copy the token again and set it with `discordnotify bottoken set <token>` |
| `... the Message Content Intent is not enabled for the bot (code 4014)` | Turn it on (see [Create the bot](#1-create-the-bot)) and run `discordnotify reload` |
| `Dropped a message rejected by Discord: HTTP 403 ...` | The bot cannot see the channel or write there. Check its permissions |
| `Dropped a message rejected by Discord: HTTP 404 ...` | The channel ID is wrong, or the channel was deleted |
| `The ... notification was not sent: ... is invalid` | The JSON has an error. The line says where |
| `DiscordNotify did not start.` | The config file cannot be read. Fix it, then run `discordnotify reload` |
| `Could not download the language ...` | The server cannot reach Mojang. Texts are in English until `discordnotify reload` succeeds |
| `Reconnecting in ... s` | The connection to Discord was lost. Nothing to do if `Connected to Discord` follows |

- If the server has to use an HTTP proxy, start Java with `-Dhttps.proxyHost=<host> -Dhttps.proxyPort=<port>`. Proxies that need a password are not supported

### Problems of Minecraft and the loaders

These also happen without this mod.

| Version | Problem | What to do |
| --- | --- | --- |
| Forge 1.7.10 | Players without Forge cannot join | Players install Forge |
| Forge 11.14.0.1296 (1.8), 33.0.0 (1.16.2), 50.0.0 (1.20.6), 56.0.0 (1.21.6) | Players without Forge are disconnected | Use a newer Forge |
| Forge 12.18.0.2001 (1.10.2), 38.0.0 (1.18) | The server does not start | Use a newer Forge |
| Forge 51.0.33 (1.21), 53.0.0 (1.21.3), 59.0.0 (1.21.9) | The process of the server may not end after `stop` | When the log shows that the worlds are saved, end the process by hand |
| NeoForge for 26.1.2 and 26.2 | The server may crash when a player with Fabric API joins ([details](https://github.com/tuatmc/DiscordNotify/issues/19#issuecomment-7750016118)) | Players join without Fabric API |
| NeoForge for 26.4 | A player without mods may be disconnected while joining ([details](https://github.com/tuatmc/DiscordNotify/issues/79)) | Join again |
| Fabric Loader 0.18.4 with Fabric API 0.144.0+26.1 | The log has a Mixin warning about `JAVA_25` | Nothing |

## Other mods

- If a mod removes a chat message or prevents a death, nothing is sent
- If a mod changes a chat message, the changed text is sent. Up to Minecraft 1.18.2, a line with another form than `<name> text`, or with text added to it, is sent whole, so the name can appear twice
  - Forge for 1.19 ignores such a change itself, so the players and Discord both get the original text
  - Fabric for 1.14 to 1.18.2: if a mod sends a message of its own to all players while it handles a chat message, that one can be sent to Discord as the chat of the player
- The names of items and mobs of mods are translated with the language files of these mods. Up to Minecraft 1.12.2, translations that a mod adds in its code are not found
- Deaths and advancements of fake players, such as those of machines, are not sent. If the owner of the machine is online, the advancement counts as theirs

## Privacy

The server connects to these addresses. Players do not connect to anything because of this mod, unless they open an attachment.

| Address | What is sent |
| --- | --- |
| `discord.com`, `*.discord.gg` | The notifications and the bot token. Everyone who can read the channel sees the names, the chat, deaths and advancements of the players, so tell them |
| `piston-meta.mojang.com`, `resources.download.minecraft.net` | Nothing about the players. The language file is downloaded once and stored in `discordnotify/lang` |

- Discord itself loads the pictures of the heads from `api.mcheads.org`, so that site gets the names of the players
- The bot token is in the config file in plain text. The mod never writes it into the log. If someone else has seen it, reset it in the Developer Portal

## Not tested

- A real Discord bot. All checks in the game use a stand-in for Discord
- Many players at the same time
- Combinations with other mods, except Fabric API
