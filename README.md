<h1 align="center">📦 Discord InteraKTions Unleashed</h1>

<p align="center">
<a href="LICENSE"><img src="https://img.shields.io/badge/license-AGPL%20v3-blue.svg" alt="LICENSE badge"></a>
</p>

**A Kotlin library for Discord bots built on [JDA](https://github.com/discord-jda/JDA), with slash commands and legacy message commands (`!ping`) sharing the same executor. Made by [MrPowerGamerBR](https://github.com/MrPowerGamerBR).**

The `test-bot` module is a working example of everything below.

## Installation

The library is published on the PerfectDreams repository. Add it to your bot's `build.gradle.kts`:

```kotlin
repositories {
    mavenCentral()
    maven("https://repo.perfectdreams.net")
}

dependencies {
    implementation("me.hechfx:interaktions-unleashed:2.0.2-SNAPSHOT")
}
```

Requires JDK 21 or newer. To try unreleased changes, run `./gradlew publishToMavenLocal` in a clone of this repository and add `mavenLocal()` to your repositories.

JDA and jda-ktx come with the library, so you don't need to add them to your `build.gradle.kts`.

## Usage

```kotlin
fun main() {
    val interaktions = InteraKTions {
        token = System.getenv("DISCORD_TOKEN")

        commands {
            guildIds = setOf(123456789012345678)
            registerGlobally = true
        }

        messageCommands {
            prefix = "!"
        }
    }

    interaktions.register(PingCommand())
    interaktions.connect()
}
```

The settings can also come from a HOCON file, see [HOCON configuration](#hocon-configuration).

Commands are synced with Discord on startup. A command that exists on Discord but isn't registered in the bot is deleted when someone uses it (`commands { deleteUnknownCommands = false }` turns this off).

### Where commands are registered

| `guildIds` | `registerGlobally` | Commands are registered |
|---|---|---|
| empty | not set | globally |
| filled | not set | in those guilds |
| filled | `true` | globally and in those guilds |
| empty | `false` | only in guilds added with `registerInGuild` |

Global commands already work in every server that adds the bot. Discord shows a command twice in guilds that have it registered both globally and in the guild.

To register in new guilds while the bot is running:

```kotlin
jda.listener<GuildJoinEvent> { event ->
    interaktions.registerInGuild(event.guild)
}
```

`registerInGuild` only keeps the guild in memory. Save the ID and include it in `guildIds` on startup to keep its commands synced after a restart. `unregisterFromGuild` deletes the bot's commands from a guild.

### Configuration

| Block | Settings |
|---|---|
| `languages { }` | `defaultLanguageId` (`"en"`), `path` (`"/languages/"`) |
| `commands { }` | `guildIds`, `registerGlobally`, `deleteUnknownCommands` |
| `messageCommands { }` | `enabled`, `prefix`, `prefix { event -> }` for per guild prefixes, `language { event -> }` |
| `messages { }` | `error`, `expiredInteraction`, `missingBotPermissions`, `unknownCommand`, `subcommandRequired`, `wrongUser` |
| `jda { }` | Changes to the `JDABuilder` used by `connect()`, such as intents and cache flags |

Message commands need the privileged Message Content intent, enabled on the Discord Developer Portal.

### HOCON configuration

If you'd rather keep the settings in a file, `InteraKTionsConfig.fromHocon` reads them from HOCON:

```kotlin
val interaktions = InteraKTions(InteraKTionsConfig.fromHocon(File("interaktions.conf")))
interaktions.register(PingCommand())
interaktions.connect()
```

Every key is optional. This file lists all of them with their defaults:

```hocon
# interaktions.conf

# Reads the DISCORD_TOKEN environment variable, if it exists
token = ${?DISCORD_TOKEN}

languages {
    default-language-id = "en"
    path = "/languages/"
}

commands {
    guild-ids = []
    # Registers globally in addition to guild-ids. Defaults to true if guild-ids is empty, false otherwise
    register-globally = true
    delete-unknown-commands = true
}

message-commands {
    enabled = true
    prefix = "!"
}

messages {
    error = "Something went wrong while executing this command!"
    expired-interaction = "This interaction has expired! Run the command again."
    missing-bot-permissions = "I don't have the permissions needed to do this: {permissions}"
    unknown-command = "This command doesn't exist anymore!"
    subcommand-required = "This command needs a subcommand: {subcommands}"
    wrong-user = "Only {user} can use this!"
}
```

Messages from HOCON are the same in every language; to translate them, set them in code with the `messages { }` block. The `prefix { }`, `language { }` and `jda { }` blocks only exist in code, and can be combined with a HOCON file:

```kotlin
val config = InteraKTionsConfig.fromHocon(File("interaktions.conf")).apply {
    messageCommands {
        prefix { event -> prefixes[event.guild?.idLong] ?: "!" }
    }
}
```

### Using your own JDA or ShardManager

Skip `connect()` and add the listeners yourself:

```kotlin
val interaktions = InteraKTions { messageCommands { prefix = "!" } }
interaktions.register(PingCommand())

DefaultShardManagerBuilder.createLight(token, interaktions.requiredIntents)
    .addEventListeners(*interaktions.eventListeners.toTypedArray())
    .build()
```

Each shard syncs the commands of its own guilds.

### Commands

```kotlin
class PingCommand : SlashCommandDeclarationWrapper {
    override fun command() = slashCommand("ping", "Checks if the bot is alive", UUID.fromString("6f0d3a52-58a4-4c43-9e0b-1f0c6c2a8b11")) {
        enableLegacyMessageSupport = true
        alternativeLegacyLabels.add("pong")
        executor = PingExecutor()
    }

    class PingExecutor : SlashCommandExecutor(), LegacyMessageCommandExecutor {
        override suspend fun execute(context: UnleashedContext, args: SlashCommandArguments) {
            context.reply(false, "🏓 Pong!")
        }

        override suspend fun convertToInteractionsArguments(context: LegacyMessageCommandContext, args: List<String>) =
            LegacyMessageCommandExecutor.NO_ARGS
    }
}
```

`/ping`, `!ping` and `!pong` all run `PingExecutor`. Options are declared in an `ApplicationCommandOptions` class, and `convertToInteractionsArguments` turns the message words into those options.

Commands also accept `metadata(key, value)`. Inside an executor, read it with `context.commandMetadata[key]`. `interaktions.slashCommands` lists every registered command, which is enough for a help command.

### Message modules

Modules run on every message, ordered by `priority` (highest first), and can stop the processing:

```kotlin
class IgnoreModule : MessageModule {
    override suspend fun onMessageReceived(context: MessageModuleContext) =
        if (context.event.message.contentRaw == "!ignore") MessageModuleResult.STOP_PROCESSING
        else MessageModuleResult.CONTINUE
}

interaktions.registerModule(IgnoreModule())
```

`onAfterCommands` runs after the command dispatch and tells whether a command ran. `context.prefix` holds the prefix of the message.

### Translations

Each language is a folder inside `languages { path }` with a `language.yml` and any number of string files:

```
resources/languages/
├── en/
│   ├── language.yml    # name: English, formattingLanguageId: en
│   └── strings.yml
└── pt/
    ├── language.yml    # name: Português, formattingLanguageId: pt-BR
    └── strings.yml
```

A language folder named after the language (`es`) serves every Discord locale of that language (`es-ES`, `es-419`). A folder named after the full locale (`es-419`) takes precedence.

Strings use ICU syntax (`"Pong! {ping}ms"`). Command names and descriptions accept a `StringI18nData` instead of a `String`, and are sent to Discord in every language.

The i18nhelper Gradle plugin generates typed keys from these files, as configured in `test-bot/build.gradle.kts`.

Slash commands answer in the user's Discord language. Message commands use the language of the user's last interaction, then the guild's language.

## License

[AGPL v3](LICENSE).
