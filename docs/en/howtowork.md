# How it works

[日本語](../ja/howtowork.md)

The rules behind it are in [development.md](development.md#implementation-policy).

## Architecture

```mermaid
flowchart LR
    subgraph server[Minecraft server]
        game[Minecraft]
        subgraph mod[DiscordNotify]
            loader[Events of the loader and mixins]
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
    service -->|chat| bridge --> game
    service --- config --- file
    service --- language -->|language files| mojang
```

| Part | Where | What it does |
| --- | --- | --- |
| Events and mixins | `<runtime>/` | Notice what happens in the game |
| `MinecraftBridge` | `core/<core>/src/minecraft*`, for old versions `<runtime>/java8/src/main-*` | Turns players and texts of Minecraft into plain values, and back |
| `BridgeService` | `core/shared` | Starts, stops and connects everything. Has the settings that are in use |
| `MessageSender` | `core/shared` | Sends the notifications one after the other |
| `GatewayClient` | `core/shared` | Keeps the connection over which the messages arrive |
| `LanguageService` | `core/shared` | Loads the translations |
| `ConfigProvider` | An interface in `core/shared` | Reads and writes the config file |
| `Transport` | An interface in `core/shared` | HTTP and WebSocket. `core/java21` uses `java.net.http`. `core/java8` has its own on sockets, because Java 8 has no WebSocket |

- `core/shared` knows neither Minecraft nor a loader, so the tests of the core run without them
- The mod only starts on a dedicated server. Clients are not asked whether they have it

## Start and stop

```mermaid
stateDiagram-v2
    [*] --> Loading: The server starts
    Loading --> Loaded: Config read
    Loading --> Broken: Config cannot be read
    Broken --> Running: reload
    Loaded --> Running: The server has started
    Running --> Running: A command or reload changes the settings
    Running --> [*]: The server stops
    Loaded --> [*]: The server stops
    Broken --> [*]: The server stops
```

- Loading: reads the config and starts to load the language
- Running: connects to the Gateway and sends `server_start`. If the token or the channel is missing, it only logs how to set them
- After a change of the settings, it connects again only if the token has changed or the connection was given up. Then it sends `botreload`
- Stop: closes the Gateway, drops the waiting messages and sends `server_stop` at once in a thread of its own. Minecraft does not wait for it
- All these steps lock `BridgeService`, because commands over RCON come in another thread

## Minecraft to Discord

```mermaid
sequenceDiagram
    participant M as Minecraft (main thread)
    participant B as BridgeService
    participant S as DiscordNotify-Sender
    participant D as Discord

    M->>B: Event
    B->>B: Translate, fill in the variables, cut to the limits
    B->>S: Queue (at most 100)
    B-->>M: Returns at once
    S->>D: POST /channels/{id}/messages
    alt Success
        D-->>S: 200
    else Too many requests
        D-->>S: 429, Retry-After
        S->>D: The same message after the wait
    else Server error, or no answer in 15 s
        S->>D: The same message after 1, 2 and 4 s
    else Refused
        D-->>S: 400, 403, 404
        S->>S: Log and drop it
    end
```

- Each message has a `nonce` with `enforce_nonce`. If the first try arrived after all, Discord does not show the second one
- `allowed_mentions` is replaced in every message, also if the JSON of the config has one

### Where the events come from

Events are read last, so that other mods can cancel or change them before. A mixin is used where the loader has no event, or where the event has moved or also comes for other things.

| Loader | Start and stop | Join and leave | Chat | Advancements | Deaths |
| --- | --- | --- | --- | --- | --- |
| Forge 1.7.10 – 1.11.2 | Event | Event | Event | Event for achievements | Event |
| Forge 1.12, 1.12.1 | Event | Event | Event | None | Event |
| Forge 1.12.2 – 1.16.5 | Event | Event | Event | Event | Event |
| Forge 1.17.1 – 1.18.2 | Mixin | Event | Event | Event | Event |
| Forge 1.19 – 1.20.4 | Event | Event | Mixins | Mixins | Event |
| Forge 1.20.6 and later | Event | Event | Event | Event | Event |
| NeoForge | Event | Event | Event | Event | Event |
| Fabric 1.14 – 1.15.2 | Mixins | Mixins | Mixins | Mixins | Mixin |
| Fabric 1.16 – 1.20.4 | Event | Mixins | Mixins | Mixins | Mixin |
| Fabric 1.20.5 and later | Event | Mixins | Event | Mixin | Mixin |

- NeoForge 1.20.1 is like Forge 1.19 – 1.20.4, because it is the same jar
- Forge up to 1.11.2 reports an achievement each time. It is sent only if the player does not have it yet and has the one that it needs
- Where chat and advancements come from two mixins in `core/java8`, the first one marks the player and the second one takes the text deeper in the same call (`MarkedCall`). It compares the stack traces, because the first one does not see how the call ends when another mod cancels it or throws an exception. This also leaves out commands such as `/say`

### Chat that another mod has changed

Up to Minecraft 1.18.2, the event has the whole line, as the players see it.

| Line | Sent to Discord |
| --- | --- |
| Cancelled or removed | Nothing |
| The usual form (`chat.type.text` with a name and a text, and nothing after it) | The text, as the other mod left it |
| Any other form | The whole line |

So Discord never gets text that the players did not see. From 1.19, the text is separate from the name, and it is sent as the other mod left it. Only Forge for 1.19 ignores the text that a mod sets in `ServerChatEvent`, so the players and Discord both get the original.

On Fabric 1.14 to 1.18.2, the text is taken from the next message to all players after the mark in `handleChat`. If another mod sends one of its own there before the chat line, or after it has cancelled the chat line, that message is sent as the chat. The stack trace does not tell it from a chat line that a mod has replaced.

### Texts

```mermaid
flowchart LR
    A[Text component of Minecraft] --> B{Translatable?}
    B -->|No| E[Plain text]
    B -->|Yes| C{Key in the chosen language?}
    C -->|Yes| D[Fill in the arguments] --> E
    C -->|No| F{Key in English?}
    F -->|Yes| D
    F -->|No| G[Fallback text or the key] --> E
```

## Discord to Minecraft

```mermaid
flowchart TB
    A((MESSAGE_CREATE)) --> B{discord.chat.enabled, this channel, a message or a reply}
    B -->|No| Z((Ignore))
    B -->|Yes| C{Own message}
    C -->|Yes| Z
    C -->|No| D{Bot or webhook, and ignore_bot}
    D -->|Yes| Z
    D -->|No| E[Replace mentions, emoji, times and links by names] --> F[Remove line breaks and control characters, cut to 256 characters] --> G[Fill in discord.chat.format, add the attachments] --> H((Main thread: show it to all players))
```

- The names come from the events `GUILD_CREATE` and others, and from the message itself, so nothing is requested for them
- An ID that is not known stays as it is
- The name of the author is the nickname in the Discord server, else the global name, else the user name
- Times are shown in UTC, because the time zone of the players is not known

## Connection to the Gateway

```mermaid
stateDiagram-v2
    [*] --> Opening
    Opening --> Greeted: Hello
    Greeted --> Connected: READY or RESUMED
    Opening --> Waiting: Failed, or no Hello in 30 s
    Greeted --> Waiting: Lost
    Connected --> Waiting: Lost
    Waiting --> Opening: After 1 s to 2 min
    Opening --> GivenUp: Close code that forbids to reconnect
    Greeted --> GivenUp: Close code that forbids to reconnect
    Connected --> GivenUp: Close code that forbids to reconnect
    GivenUp --> [*]
    Connected --> [*]: The server stops or the token changes
```

- After Hello, it sends Resume if it has a session, else Identify
- The wait starts with 1 s and doubles up to 2 min. It starts again with 1 s after a connection that lasted 10 min. So even if every try fails, the daily limit of Identify is not reached
- If the resume address does not answer, the normal one is tried next
- If Discord does not confirm a heartbeat before the next one, the connection counts as lost
- It gives up after the close codes 4004 and 4010 to 4014. The log says what to do. `reload` tries again

## Languages

```mermaid
flowchart TB
    A((Start, or another language)) --> B[Use English from the jar of the server] --> C{In discordnotify/lang?}
    C -->|Yes| F[Read it]
    C -->|No| D[Download it from Mojang and check the SHA-1] --> E{Success?}
    E -->|Yes| S[Save it] --> F
    E -->|No| G[Stay with English and log it. reload tries again]
    F --> H[Add the language files of the mods] --> I((Use it))
```

- The files are in `discordnotify/lang/<Minecraft version>/`
- Up to Minecraft 1.12.2, language files are `.lang` instead of `.json`

## Threads

| Thread | Work |
| --- | --- |
| Main thread of Minecraft | Reads events and shows messages. Never waits for the network |
| `DiscordNotify-Sender` | Sends the notifications |
| `DiscordNotify-Gateway` | Everything of the Gateway, in order |
| `DiscordNotify-GatewayAddress` | Asks for the address of the Gateway |
| `DiscordNotify-Language` | Loads the languages |
| `DiscordNotify-Http`, `DiscordNotify-WebSocket`, `DiscordNotify-WebSocket-Send` | Connections of `core/java8` |

- All of them are daemon threads, so they do not keep the server running
- Messages reach the main thread through the task queue of the server. Minecraft 1.7.10 has none, so the mod has its own there and empties it at the end of each tick

## Commands

- `core/shared` has the commands and their answers (`CommandService`), without Minecraft. The Minecraft side only registers them and shows the answers
- From Minecraft 1.13, they are registered with Brigadier. An extra argument catches unexpected input, so that a mistyped token does not appear in a syntax error
- Up to 1.12.2, the mod splits the input itself and offers the completions

## Limits

- Messages that were sent while the server was off or the connection was lost for long do not appear later in Minecraft
- Notifications that wait when the server stops are lost, except `server_stop`
- Edited and deleted messages do not change what was already sent
- It works with one channel. Threads of the channel do not count
