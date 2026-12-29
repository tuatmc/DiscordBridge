# Development

[日本語](../ja/development.md)

How the mod works inside is in [howtowork.md](howtowork.md).

## Development environment

- Set it up with [mise](https://mise.jdx.dev/getting-started.html)
  - The tasks also have `run_windows`, so they run on Windows

```
mise install
mise run setup
mise run server <runtime:version> [oldest|newest]
mise run format
mise run build [runtime:version]
mise run test
mise run raise <a|b|c> <target>... <changelog>
```

- `mise install` installs the JDKs of `mise.toml`, and `mise run setup` downloads what the core needs
  - JDK 25 runs Gradle. JDK 21 compiles the code, also that for Java 8, and JDK 25 the modules that support Minecraft 26.1 or later. JDK 8, 16 and 17 run Minecraft 1.20.4 and earlier in development, and JDK 8 and 17 the tests of `core/java8`
  - Run `mise install` again after `mise.toml` has changed. If one of the JDKs is missing, `JDK8`, `JDK16`, `JDK17` and `JDK21` are all empty
- Write `<runtime:version>` like the directories (example: `mise run server Fabric:26.4`)
- `server` runs with the oldest Minecraft and loader of the module, or with the newest ones if you add `newest`
  - Both use the world in `<runtime>/<version>/runs/main/server`. After `newest`, delete its `world` before you run the oldest one, because Minecraft cannot go back to an older version
  - Forge up to 1.20.4: the mixins work only in the jar, because their names are changed there. Chat and advancements are missing in this server where they come from mixins, and Forge 1.17.1 does not connect to Discord at all. Test these with the jar
  - Does not start: `Forge:1.20.6 oldest` (Forge 50.0.0 fails before any mod loads) and `Fabric:1.19 newest` (a mixin target has another name there). Both jars work
- `mise run build` builds everything and prepares every Minecraft, which takes long. Build only the module that you changed instead
  - With a module, it builds only this one and does not check the format
- There is no task for a client, because the mod does nothing there. Join with a normal client

### Without mise

- Set `JAVA_HOME` to a JDK 25, and `JDK8`, `JDK16`, `JDK17` and `JDK21` to these JDKs

```
./gradlew build
./gradlew :Fabric:26.4:build
./gradlew -p core check
```

- On Windows, use `gradlew.bat`, and `python` instead of `python3` for the scripts

## Directories

- A module builds one jar. Its name is the oldest Minecraft version that the jar supports
- The sources are shared, and each module compiles them with its own Minecraft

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

- There are two cores: `core/java8` for Minecraft 1.20.4 and earlier, and `core/java21` for 1.20.5 and later. What is the same in both is only once in `core/shared`

| Directory | What belongs there |
| --- | --- |
| `core/shared/src/main` | Code of both cores that does not touch Minecraft. It is not a Gradle project: each core compiles it |
| `core/<core>/src/main` | Code of one core that does not touch Minecraft, such as the connections and, for `java8`, the format of the old language files |
| `core/<core>/src/minecraft` | Code that touches Minecraft but no loader |
| `core/<core>/src/minecraft-<version>` | The part of it that differs between Minecraft versions |
| `<runtime>/<core>/src/main` | Code that touches the loader, and its resources |
| `<runtime>/<core>/src/main-<version>` | The part of it that differs between versions. Before 1.19, it also has the code that touches Minecraft, because the class names differ between the loaders |
| `<runtime>/<module>/src/main` | Files of a single module |
| `<runtime>/<module>/gradle.properties` | The [declaration](#declaration-of-a-module) of the module |
| `Forge/java8/declaration` | Template of the constants for `@Mod` up to 1.12.2 |
| `core/shared/src/test`, `core/<core>/src/test` | Tests that do not need Minecraft |
| `Fabric/java21/src/test` | Tests that need Minecraft. Only the newest Fabric module runs them, so that they do not run twice |
| `gradle/mod.gradle.kts` | Build settings of all modules |
| `gradle/libs.versions.toml` | Versions of the build tools and libraries |

- A module reads the folder without a version, and the newest folder with a version that is not newer than the module. Example: `Forge/1.21.11` reads `main` and `main-1.21.6` of `Forge/java21`
  - Only one folder with a version is read. So it needs every class that differs in some version, also those that are the same as in the folder before it. Keep such classes small
  - A folder with a version must have the name of a module that reads it. Otherwise the build fails
- `core/shared` and `core/java8` use only the syntax and the API of Java 8, `core/java21` those of Java 21
- The code for Minecraft is compiled for the Java of the oldest Minecraft of the module: 8 before 1.17, 16 for 1.17, 17 for 1.18 to 1.20.4 and 21 from 1.20.5
- Names of Minecraft: the Forge modules 1.7.10 to 1.14.2 and 1.16.1 are built with those of MCP (`mappings`), all others with those of Mojang. `Forge/1.14.4` has the methods and fields of Mojang, but the class names are still those of Forge
- Put the mixins into `dev.sugawa.discordnotify.mixin`. The build creates their config (`discordnotify.mixins.json`), so do not write it
- The tests of `core/java8` run on Java 8 and 17, those of `core/java21` on Java 21
- `:spotlessCheck` and `:lint` check all sources at once
- The tests of the scripts: `python3 -m unittest discover -s scripts/tests`, with `JAVA_HOME` set to a JDK

## Declaration of a module

- The `gradle.properties` of a module declares its jar. The directory of this file is the module, so nothing else has to be changed to add one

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

| Key | Meaning |
| --- | --- |
| `version` | Version of the jar |
| `changelog` | What changed in this version, for players |
| `core` | `java8` or `java21` |
| `minecraftRange` | Minecraft versions of the jar. It starts with the name of the module |
| `loaderRange` | Versions of the loader |
| `fabricApiRange` | Versions of Fabric API (Fabric only) |
| `neoForgeRange` | Versions of NeoForge for Minecraft 1.20.1 that load the Forge jar (only `Forge/1.19.1`) |
| `newestMinecraft`, `newestLoader`, `newestFabricApi` | The newest version that was checked. Needed if and only if the range has no last version |
| `oldestBuildableMinecraft`, `oldestBuildableLoader`, `oldestBuildableFabricApi` | The version to build with, if the build tools cannot prepare the start of the range |
| `mappings` | Names of Minecraft to build with (Forge). Those of Mojang if omitted |
| `mixinLevel` | The `compatibilityLevel` of the mixins, if it is not the Java version |

- The ranges go into the metadata of the jar, so the loader refuses other versions. The `newest...` keys are only for CI and do not go into the jar
- The jar is built with the start of the ranges. `-Pend=newest` compiles the code with the newest versions, to find what they changed
- End `minecraftRange` with `]` if the next release needs another jar, or in 26.x with `)` before the version that does, so that bugfix releases are included
- Only the newest module of each loader has no upper limit (`[26.4,)`), because its jar may also work with the next Minecraft
- `loaderRange` has an end only for loaders that are no longer developed for these versions
- Minecraft snapshots are not supported. Betas of a loader for a release are

## Versions and names of the jars

- The name of a jar is `discordnotify-<module>-<version>-<runtime>.jar`. Example: `discordnotify-26.4-2.0.0-fabric.jar`
- Each jar has its own version `a.b.c`. People decide it, and no workflow changes it
  - `a`: The core was rewritten. `core/java8` starts with 1 and `core/java21` with 2
  - `b`: A new feature
  - `c`: A bug fix, or a change of what the jar supports
- `mise run raise` raises one number, sets the lower ones to 0 and writes the changelog

```
mise run raise c java8 java21 "Fix the reconnect after a lost connection."
mise run raise b Forge:1.20.6 Fabric:26.4 "Add a command to test the connection."
```

- Raise every jar that changes for its users before you open the PR from `dev` to `main`. After a change of `core/shared`, these are all: `java8 java21`
  - A PR to `main` shows a notice for each module whose jar can change although its version stays. To see them locally: `./scripts/minecraft/changed.py --unraised <base> <head>`

## Adding a new Minecraft version

- The newest jars have no upper limit, so they start on a new Minecraft. If they work there, no new jar is needed, and the file on CurseForge only gets the new version. A module is added only if they do not work
  - Do not choose code by the Minecraft version at run time. The compiler could not check it
- When a loader supports a new release, `.github/workflows/new-minecraft.yml` checks it. It looks every 6 hours and opens a draft PR from `minecraft/<runtime>/<version>` to `main`
  - The PR changes only the `newest...` keys of one module, so the jar and its version stay the same
  - Fabric needs a Fabric API for the release and uses the newest stable loader. Forge uses the newest build. NeoForge uses the newest release, or the newest beta if there is none
- If the checks pass, it is merged into `main` by itself, and Release runs
- If a jar fails in the game or the code does not compile, the PR stays, and an issue says what to do. For other failures, such as a download, there is no issue: open the failed run of the workflow and press "Re-run failed jobs"
  - A person who fixes the PR has to press "Ready for review" before merging it
- While there is a PR for a release, also a closed one, it is not proposed again, and newer releases of the same range wait for it

### Adding a module

When the newest jar cannot support the new Minecraft, a person adds a module.

1. Undo the automatic commit in the branch of the PR with `git revert HEAD`
2. End `minecraftRange` of the module that does not work before the new version (`[26.4,26.5)`), and raise its `c`. Example: `mise run raise c Fabric:26.4 "Support Minecraft 26.4.x only."`
3. Run `./scripts/minecraft/update.py <runtime> <version> --new-module`. It copies the module before it. The new one has no upper limit, and its version is `a.b.0` with the same `a.b`
4. If the code differs, add folders for the version, such as `Fabric/java21/src/main-26.5`. Start with a copy of the folder that the module before it reads (see [Directories](#directories))
5. The start of `loaderRange` and `fabricApiRange` is what the script found. Lower it if older ones work
6. Add the module to the tables in both `usage.md`

- The script only works for modules with `newestMinecraft`. The others have a fixed last Minecraft. To split one of them by hand
  - Copy its directory, name it after the first Minecraft of the new jar, and write its `minecraftRange`, `version` and `changelog`, and the start of `loaderRange` and, on Fabric, of `fabricApiRange`
  - Remove the `oldestBuildable...` keys from the copy, because they replace the new start. Set them again only if the build tools cannot prepare it
  - End `minecraftRange` of the old module before that version, and `loaderRange` too if it has an end. If it has `newestLoader` and `newestFabricApi`, set them to the newest ones for its new last Minecraft. Raise its `c`
  - Keep `neoForgeRange` only in the module with 1.20.1
- If one jar can support the whole range after a change of the code, that is better. Fix it in the branch of the PR and raise `c`
- To look for new versions and to change the files locally (Python 3.12 or later, and for `detect.py` a `gh` that is logged in):

```
./scripts/minecraft/detect.py
./scripts/minecraft/update.py NeoForge 26.4.2
./scripts/minecraft/update.py Fabric 26.5 --new-module
```

## Check in the real game

- `scripts/compatibility/check.py` plays with a jar: a real server with the mod, a real client without it, and a fake Discord

```
mise run build Forge:26.4
./scripts/compatibility/check.py Forge/26.4/build/libs/*.jar Forge:26.4 oldest newest
./scripts/compatibility/check.py Fabric/1.19/build/libs/*.jar Fabric:1.19 1.20.1
./scripts/compatibility/check.py Fabric/1.19/build/libs/*.jar Fabric:1.19 1.20.1:0.20.1:0.92.13+1.20.1
```

- `oldest` and `newest` are the ends of the ranges. A Minecraft version inside the range is checked with its newest loader, unless you name the loader and, on Fabric, the Fabric API
  - On Fabric, `oldest` also uses the newest loader. `Forge/1.19.1` is also checked with NeoForge for 1.20.1
- It checks
  - start, stop, joining, leaving, chat, death and advancements with their notifications
  - the commands in the console and in the game
  - messages from Discord with an attachment, and that the own messages are ignored
  - the download of a language
  - resuming after a lost connection
  - that the mod logs no warning or error, the token is in no log, no other address is contacted, and no thread of the mod is left
- It does not check the real Discord, many players at once, or other mods
- The games are downloaded first. Then they run in a sandbox without a network
- The server starts with `eula=true`. Use the script only if you agree to the [Minecraft EULA](https://aka.ms/MinecraftEULA)
- It exits with 1 if the jar failed, and with 75 if a download failed three times
- Logs and screenshots are in `build/compatibility/results`. The games stay in `build/compatibility` for the next time and take several GB. Delete them when you are done
- It needs Linux on x86_64, Python 3.12 or later, `bubblewrap`, `xvfb`, `openssl`, `libxtst6`, `xrandr` and Mesa. No window appears

## Branches and CI/CD

- `main` is what is released, and `dev` is where features are developed. `main` is the default branch

| Change | Branch from, PR to | Merge |
| --- | --- | --- |
| Everything that can change a jar (`core/`, `Fabric/`, `Forge/`, `NeoForge/`, `gradle/`, `*.gradle.kts`, `licenses/`), with its docs | `dev` | After a review |
| `dev` into `main` | `main` | A maintainer, with a merge commit |
| New loaders and Minecraft versions (Renovate, `new-minecraft.yml`) | `main` | By itself if CI passes. Otherwise a person fixes the branch and merges |
| Everything else (`.github/`, `scripts/`, `docs/`, `*.md`, `renovate.json`, `mise.toml`) | `main` | A maintainer |

- `gh pr create` goes to `main` unless you add `--base dev`
  - If you change the target of a PR, close it and open it again. The change alone does not run CI, and the old result stays
- Write `Closes #<number>` into the PR to `main`, because a merge into `dev` closes no issue. The PR from `dev` to `main` lists them all
- Never delete `dev`, and do not squash the PR from `dev` to `main`
- Every push to `main` is merged into `dev` by Release. If that fails
  - With a conflict: merge `main` into a branch from `dev` and open a PR to `dev`. If both raised a `version`, keep the higher one
  - With HTTP 403: do it with your own token that can change workflows (`gh api 'repos/{owner}/{repo}/merges' -f base=dev -f head=main`)
- Actions are pinned to the hash of a commit, with the version next to it

### Checks of a PR

- `ci.yml` always checks the format, the sources, the tests of the core and of the scripts
- The job `uploads` shows in the summary which jars Release will upload because of the PR. It fails if a version was raised without a new changelog
- Only the modules that the change can affect are built (`scripts/minecraft/changed.py`)

| Changed files | Modules |
| --- | --- |
| `<runtime>/<module>/` | This one |
| `<runtime>/<core>/` | Those of the runtime with this core |
| Other files in `<runtime>/` | Those of the runtime |
| `core/<core>/`, without the tests | Those with this core |
| `docs/`, `config/`, `scripts/` (not `compatibility/`), `.github/` (not `build.yml` and `actions/`), `icon/` (not `icon.png`), tests of the core, `*.md`, `renovate.json`, `mise.toml` | None |
| Everything else, such as `core/shared/`, `gradle/` and `scripts/compatibility/` | All |

- To see them locally: `./scripts/minecraft/changed.py <base> <head>`
- `build.yml` has one job for each module, such as `Forge:26.4`. The jobs come from the declarations
  - It builds the jar and compiles the code with the newest versions. If the classes differ, the jar may fail with the newest versions, so there is a notice
  - Then it plays with the oldest and the newest versions (see [Check in the real game](#check-in-the-real-game))
  - The jar is uploaded as `jar-<runtime>-<module>` only if everything passed. If the check failed, the logs are in `check-failed-<runtime>-<module>` for 7 days
- What Forge has prepared is cached on `main` only, because it takes minutes for each module

### New loaders

- Renovate raises `newestLoader` and `newestFabricApi` in one PR for each loader. The jar stays the same. If CI passes, Renovate merges the PR by itself
  - It never updates or merges a branch with a commit of a person. Merge that one by hand
  - It does not update the build tools, the actions and the JDKs. A person does that
  - After a change of `renovate.json`: `npx --yes --package renovate -- renovate-config-validator --strict`
- `new-loaders.yml` checks once a day the new loaders for all other Minecraft versions inside the ranges. It changes nothing, and opens an issue if a jar fails
  - What passed is recorded in the artifact `checked-versions` for 90 days. A new version of a jar is checked with everything again
- Each failure is reported once. There is one open issue for each jar, and further failures become comments
- GitHub stops scheduled workflows after 60 days without activity in the repository. Turn them on again under Actions

## Publishing on CurseForge

- To publish a change, raise the version and the changelog of the jars (`mise run raise`), and merge `dev` into `main`. There is nothing else to do
- `release.yml` runs for each push to `main`. It builds and checks all jars. If all passed, it uploads those whose version was raised
  - It includes the jars of earlier runs that failed before the job "Plan the uploads". After a failed upload, no later run takes over the jars (see [If an upload fails](#if-an-upload-fails))
  - Before the first upload, it checks that CurseForge accepts the token and knows every version and loader. If anything is wrong, nothing is sent
- A file gets all Minecraft releases of its range up to the newest checked one, its loader, and `Server`. Fabric jars require Fabric API
  - `Forge/1.19.1` gets no NeoForge tag, although it also runs on NeoForge for 1.20.1. So the description of the project has to say that
- The artifacts of a run stay for 30 days. Until then, "Re-run failed jobs" works

### Settings

Do this once, before the first merge of `dev` into `main`, in this order.

1. Create the project on CurseForge (Minecraft, Mods), and note its project ID
2. Create a token at <https://authors.curseforge.com/#/settings/api-tokens>
3. Create the environment `curseforge` under Settings > Environments of the repository. Under "Deployment branches and tags", allow only the branch `main`. Do not require reviewers
4. Add to this environment the secret `CURSEFORGE_TOKEN` with the token
5. Add to this environment the variable `CURSEFORGE_PROJECT_ID` with the project ID. The scripts cannot know whether it is the right project, so compare it
6. Merge `dev` into `main` with a merge commit

- If something is missing in the first run, nothing is sent, and no later run uploads these jars by itself. Fix it and press "Re-run failed jobs" within 30 days, or upload them by hand with `java8 java21`

### If an upload fails

- The first jar that is not stored stops the others. Look at the answer of CurseForge in the step "Send the jar", fix the cause and press "Re-run failed jobs". Only the missing jars are sent
- If a build or a check failed, re-run the run of the newest commit of `main`, or push a fix. The next run uploads the jars
- To upload missing jars by hand, run Release on `main` and write them into `jars`, such as `Forge:26.4 Fabric:26.4`, or `java8 java21` for all. Look at the "Files" tab on CurseForge first
- If the job "Look for unclear uploads" is red, it is not known whether CurseForge has the jar, for example after a timeout. No re-run sends it again. Look at the "Files" tab
  - If the jar is there, add its ID as `file` to its entry in `uploads.json`
  - If it is still missing after some minutes, upload it by hand
- To upload a file again that was deleted on CurseForge, remove its entry in `uploads.json` and upload it by hand
- An older version is never sent after a newer one

### Records

CurseForge does not list the files of a project to the uploads, so the branch `curseforge-files` has these files. Never delete it.

| File | Content of an entry, which has the name of the module directory |
| --- | --- |
| `uploads.json` | The last version that was sent. Until CurseForge has confirmed it: `version`, `sent` (the time) and `before` (the entry before it). After that: `version` and `file` (its ID) |
| `files.json` | The file of a jar with an open range: `version`, `file`, `minecraft` (the versions it is marked with) and `commit` (what it was built from) |

### Adding Minecraft versions to a published file

- `add-minecraft-versions.yml` runs every 6 hours. If `main` declares a newer Minecraft for a published jar, it adds the version to the file. It builds nothing
- It is red until the jars with an open range are uploaded for the first time
- If you change the versions of a file on the website, change `minecraft` in `files.json` too
- It never removes a version

| Error | What to do |
| --- | --- |
| The file ID is not known | Upload the jar first. If it is uploaded, enter it in `files.json` |
| The code changed after the upload | Raise `c` of the jar. If the change does not matter for Minecraft, set `commit` as the error says |
| CurseForge did not confirm the version | If the website shows it, add it to `minecraft` in `files.json` |
| CurseForge still does not list the version | Wait. If it stays, ask the support of CurseForge |

## License

- The mod has the MIT License ([LICENSE](../../LICENSE)). It is in every jar
- The jars contain Night Config, which has the LGPL-3.0, except those for Forge and NeoForge with `core/java21`, which use the one of the loader. Its licenses and a notice are in `licenses/night-config/` of these jars. They come from [licenses](../../licenses)
  - Fabric jars contain it unchanged (Jar-in-Jar)
  - Forge and NeoForge jars with `core/java8` contain its classes, moved to `dev.sugawa.discordnotify.library.nightconfig`

## Implementation policy

### Namespace

- `dev.sugawa`

### ModID

- `discordnotify`

### Texts

- Logs, exceptions, the help of the commands and the comments of the config are in English
- Comments in the code, Javadoc, commit messages, issues and PRs are in English
- Log with Log4j, because old versions of Minecraft have no SLF4J. Pass values as parameters
- Change `docs/en` and `docs/ja` together
- After a change of the config items, also change the examples of all languages in [`docs/config`](../config). [`en_us`](../config/en_us/discordnotify-server.toml) is the file that Forge with `core/java21` creates
- To add a language to the examples
  - Copy `docs/config/en_us` to a directory with the name of the language file of Minecraft, such as `ko_kr`, and set `language` (`ko-KR`)
  - Translate the comments and the texts of the notifications, with the terms of that language file. Do not assume the gender of a player
  - Add it to the tables in both `usage.md`. `ConfigExamplesTest` finds it by itself

### Config

- The core does not read the config file
  - It has the items (`ConfigItems`) and gets a config provider from each runtime
  - It reads, saves and reloads the values through this provider
- All jars read the same file `config/discordnotify-server.toml` with the same format
- Fabric, and all runtimes with `core/java8`
  - They share one provider in `core/shared` (`TomlConfigProvider`). Fabric has no config of its own, and that of Forge differs too much in old versions
  - The TOML library is a part of the jar
  - It only adds missing items. Unknown items, comments and invalid values stay in the file. There is no `.bak`
- Forge and NeoForge with `core/java21`
  - Their provider uses the config definition of the loader (`ForgeConfigSpec`, `ModConfigSpec`)
  - A correction removes unknown items and the comments of the user. The file from before stays as `.bak`, with the names that these loaders use
  - Forge, and NeoForge before 1.21.11: the file is read only at the start and by commands, and is not registered with the loader. The loader would read and write it again after each edit and at the stop, and a server that is joined could change its values
  - NeoForge from 1.21.11: it is registered with the type `STARTUP`. Do not use the type for servers (`SERVER`, from 26.3 `SYNCED`), because it sends the values to the players
    - The mod corrects and writes the file before it registers it, because NeoForge would replace the file. For the same reason, NeoForge does not get to correct a file that cannot be read or that is edited while the server runs
    - It makes the `.bak` itself, because that of NeoForge is private and does nothing if the mod corrects first
- Write into the existing file instead of replacing it, so that its permissions stay
- Never change a file that cannot be read as TOML
  - At the start, show the reason and what to do, and do not start DiscordNotify. Minecraft goes on. After the file is fixed, `reload` starts it
  - In a command, change nothing, show an error and keep the values from before
- A command that changes a value reads the file again just before it saves, and changes only this item
  - Otherwise it would undo what was edited by hand. The other values that it read are used too
- Keep the order of the items
  - Night Config does not keep it by default, so read into a config with a `LinkedHashMap`. The Night Config of the first Forge and NeoForge with `core/java21` loses it anyway, so these write the items in the order of `ConfigItems`

### Languages

- The jar of the server has only the English language file, so DiscordNotify gets the translations of the death messages and the names of advancements itself
- Those of Minecraft are downloaded from Mojang for the Minecraft version of the server, at the start and when `language` changes
  - English is used until they are there, and if they cannot be downloaded
  - They are cached for each Minecraft version. A cached file is not downloaded again
  - `en_us` is not downloaded, because it is in the jar of the server
- Those of mods come from `assets/*/lang/` in their jars
  - The name of the folder can differ from the ModID, and a jar can have several
  - Reading the jars touches the loader, so it is in each runtime, which gives the translations to the core
- A key without a translation is shown in English
- The language of Minecraft itself is not changed. Only the texts for Discord are built with these translations
- `language` is changed into the name of the file. Example: `ja-JP` becomes `ja_jp`
- The texts of the notifications are in the config and not translated
- The death notification uses the death message of Minecraft as it is (`${deathMessage}`)
- Messages in the console are in English for now

### Discord

- Use the API directly, without a library
  - Version 10 of the API: <https://docs.discord.com/developers/reference>
- Send over the REST API and receive over the Gateway
- If `bot_token` or `channel_id` is empty, do not connect, and log how to set it

#### Connection

- Use the intents `GUILDS`, `GUILD_MESSAGES` and `MESSAGE_CONTENT`
  - `GUILDS` is for the names of channels and roles
  - The user turns on `MESSAGE_CONTENT` in the Developer Portal
- Resume after a lost connection. If that is not possible, connect again with growing delays
- After a close that forbids to reconnect, such as a wrong token (4004) or an intent that is not allowed (4014), do not connect again, and log the reason and what to do

#### Sending

- Send one message at a time and keep the order
- After a 429, wait for `Retry-After` and send again
- After a server error of Discord or without an answer, try again up to 3 times. A nonce keeps Discord from showing the message twice
- Keep at most 100 waiting messages. If there are more, drop the oldest one and log it
- When the server stops, send its notification at once
  - If that is too slow, the message is lost. Nothing waits for it
  - The server should have a good connection
- Leave `parse` of `allowed_mentions` empty, so that the chat of Minecraft cannot mention anyone
- Get the pictures of players from `https://api.mcheads.org/head/<name>`
- Send only advancements that Minecraft announces in the chat (`announce_to_chat`). Before 1.12, send achievements instead
- Do not send deaths and advancements of fake players, who are not on the server
  - If a fake player with the UUID of an owner who is online makes an advancement, send it as that of the owner

#### Receiving

- Send only messages of the channel `channel_id` to Minecraft
- Always ignore the own messages, whatever `ignore_bot` is
- Show users, roles, channels and emoji in a message with their names, not with their IDs
- Show an attachment only as `[file name]` after the message, with the URL as a link
- Replace line breaks by spaces, and cut everything after 256 characters with `…`
- Remove `§`, because Minecraft takes it as formatting

### Other

- Get the name of a player from its DisplayName
- Do not block the main thread
  - Talk to Discord and download languages in other threads, and touch Minecraft only in the main thread
- Replace the variables with `Placeholders`: `expandJson` for the `json` for Discord, and `expand` for the `format` for Minecraft
  - Unknown names and everything that is not `${letters and digits}` stay as they are
  - `${...}` inside of a value is not replaced
  - `expandJson` escapes the values for a JSON string, so the variables belong between its quotes

### Commands

The list for users is in [usage.md](usage.md#commands).

- All commands that change a value also write it into the config file
- They then send the `botreload` notification. `reload` does so too
  - `bottoken remove` and `channel remove` send it before they remove the value
- `bottoken` always works in the server console and over RCON. Players can use it only if `allow_player_setup_bot_token` is `true`
  - The console is a source without an entity and with permission level 4. Sources that are neither the console nor a player are refused
  - Only what the console or a player typed counts. Command blocks, signs and functions are refused, also when they use `execute as` with a player or when the console runs the `function` (`CommandOrigin`)
    - A click in the chat, a book or a dialog cannot be told apart from a typed command, so it is not refused
  - Players also need `op_permission`, as for the other commands. If the setting is `false`, an error says how to change it
  - No command changes `allow_player_setup_bot_token`. It has to be edited in the file
  - It is `false` by default, because the token stays in `command_history.txt` of the client
  - The token is never shown in a result or a log
    - A syntax error of Minecraft shows the input, so the usage is shown instead: for all commands in the console, and for `bottoken` with players
    - Other mistakes of players stay syntax errors. Only the player sees them, and they are not logged
    - From Minecraft 26.4, only the permission is known while a command is parsed (`PermissionProviderCheck`). A player with level 4 cannot be told apart from the console there, so they get the usage for other mistakes too. Whether a command may run is always checked when it runs
    - Up to Minecraft 1.12.2, commands have no syntax tree, so the usage is always shown
- `reload` is for config files that were edited by hand
- `message <type>` without `enable` or `disable` only shows the setting
- The texts of `help` are in English for now
