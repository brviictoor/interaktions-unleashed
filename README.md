<h1 align="center">📦 Discord InteraKTions Unleashed</h1>

<p align="center">
<a href="LICENSE"><img src="https://img.shields.io/badge/license-AGPL%20v3-blue.svg" alt="LICENSE badge"></a>
</p>

**A Kotlin library for Discord bots built on [JDA](https://github.com/discord-jda/JDA), with slash commands and legacy message commands (`!ping`) sharing the same executor. Extracted from [LorittaBot](https://github.com/LorittaBot/Loritta).**

The `test-bot` module is a working example of everything below.

## Installation

The library is not published to a Maven repository yet. Include it as a Gradle subproject or build it from source.

JDA and jda-ktx come with the library, so you don't need to add them to your `build.gradle.kts`.

## Usage

```kotlin
fun main() {
    val token = System.getenv("DISCORD_TOKEN")

    val config = InteraKTionsConfig(
        token = token,
        prefix = "!",
        registerGlobally = true,
        guildsToBeRegistered = emptyList(),
        languageManager = InteraKTionsConfig.LanguageManagerConfig(
            defaultLanguageId = "en",
            languagesPath = "/languages/"
        )
    )

    val interaktions = InteraKTions(config, token)
    interaktions.interactionsListener.manager.register(PingCommand())
    interaktions.connect()
}
```

Commands are synced with Discord on startup. A command that exists on Discord but isn't registered in the bot is deleted when someone uses it (`deleteUnknownCommands`).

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

Commands also accept `metadata(key, value)`, read later with `declaration.metadata[key]`.

### Message modules

Modules run on every message, ordered by `priority` (highest first), and can stop the processing:

```kotlin
class IgnoreModule : MessageModule {
    override suspend fun onMessageReceived(context: MessageModuleContext) =
        if (context.event.message.contentRaw == "!ignore") MessageModuleResult.STOP_PROCESSING
        else MessageModuleResult.CONTINUE
}

interaktions.registerMessageModule(IgnoreModule())
```

`onAfterCommands` runs after the command dispatch and tells whether a command ran.

### Translations

Each language is a folder inside `languagesPath` with a `language.yml` and any number of string files:

```
resources/languages/
├── en/
│   ├── language.yml    # name: English, formattingLanguageId: en
│   └── strings.yml
└── pt/
    ├── language.yml    # name: Português, formattingLanguageId: pt-BR
    └── strings.yml
```

Strings use ICU syntax (`"Pong! {ping}ms"`). Command names and descriptions accept a `StringI18nData` instead of a `String`, and are sent to Discord in every language.

The i18nhelper Gradle plugin generates typed keys from these files, as configured in `test-bot/build.gradle.kts`.

Slash commands answer in the user's Discord language. Message commands use the language of the user's last interaction, then the guild's language.

## License

[AGPL v3](LICENSE), the same as Loritta.
