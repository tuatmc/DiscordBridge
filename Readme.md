# DiscordNotify

This mod sends notifications to Discord for Minecraft server events, including server startup, player joins, achievements, deaths, and chat messages.

This is a server-side mod; no installation is required on the client side.

Achievement and death notifications support multiple languages, which can be configured in the settings.

Message formatting can be customized via JSON in the configuration file. For detailed information on formatting, please refer to the [Discord API Reference](https://docs.discord.com/developers/resources/message#create-message).

# Discord Bot Setup

1. Create an application in the [Discord Developer Portal](https://discord.com/developers/applications).
2. "Bot" page: turn on **Message Content Intent**, then press "Reset Token" and copy the token.
3. "OAuth2" page: select the scope `bot` and the permissions `View Channels`, `Send Messages`, `Embed Links`. Open the generated URL to add the bot to your server.
4. Run these in the Minecraft server console or edit the server config file to set the bot token and channel ID:

   ```
   /discordnotify bottoken set <token>
   /discordnotify channel set <channel_id>
   ```

# Setup and Usage

- You can configure the mod by editing the server config or by using commands.

## By server config

- Edit `config/discordnotify-server.toml`
- Other sample language config files

| language |
| --- |
| [English](https://github.com/tuatmc/DiscordNotify/tree/main/docs/config/en_us/discordnotify-server.toml) |
| [中文 (简体)](https://github.com/tuatmc/DiscordNotify/tree/main/docs/config/zh_cn/discordnotify-server.toml) |
| [Español](https://github.com/tuatmc/DiscordNotify/tree/main/docs/config/es_es/discordnotify-server.toml) |
| [Português](https://github.com/tuatmc/DiscordNotify/tree/main/docs/config/pt_br/discordnotify-server.toml) |
| [Русский](https://github.com/tuatmc/DiscordNotify/tree/main/docs/config/ru_ru/discordnotify-server.toml) |
| [Deutsch](https://github.com/tuatmc/DiscordNotify/tree/main/docs/config/de_de/discordnotify-server.toml) |
| [日本語](https://github.com/tuatmc/DiscordNotify/tree/main/docs/config/ja_jp/discordnotify-server.toml) |
| [Français](https://github.com/tuatmc/DiscordNotify/tree/main/docs/config/fr_fr/discordnotify-server.toml) |

## By command

- you need operator permission to use the command.
- `/discordnotify reload`
  - Reload the configuration file.
- `/discordnotify language <language>`
  - Change the language of death messages and advancement names.
  - `<language>` is the language code, such as `en_US`, `ja_JP`, etc.
- `/discordnotify channel set <channel_id>`
  - Set the Discord channel ID to send notifications.
  - `<channel_id>` is the ID of the Discord channel.
  - You can get the channel ID by enabling Developer Mode in Discord and right-clicking the channel to copy its ID.
- `/discordnotify channel <get|remove>`
  - Get or remove the Discord channel ID.
  - `get`: Get the current Discord channel ID.
  - `remove`: Remove the current Discord channel ID.
- `/discordnotify message <type> [enable|disable]`
  - Enable or disable notifications for a specific event type.
- `/discordnotify bottoken set <token>`
  - Set the Discord bot token.
  - Players can use this only if minecraft.allow_player_setup_bot_token is true. The server console can always use it.
  - Be aware that the token may remain in the `command_history.txt` file on the player's PC.
- `/discordnotify bottoken remove`
  - Remove the Discord bot token.
- `/discordnotify help [command]`
  - Show help information for the mod or a specific command.

# License

[MIT](LICENSE)

DiscordNotify is unofficial. It is not affiliated with Discord Inc. or Mojang.
