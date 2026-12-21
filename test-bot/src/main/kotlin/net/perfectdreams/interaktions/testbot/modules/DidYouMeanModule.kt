package net.perfectdreams.interaktions.testbot.modules

import net.perfectdreams.interaktions.commands.UnleashedCommandManager
import net.perfectdreams.interaktions.modules.MessageModule
import net.perfectdreams.interaktions.modules.MessageModuleContext
import net.perfectdreams.interaktions.modules.MessageModuleResult
import net.perfectdreams.interaktions.testbot.i18n.I18nKeysData
import org.apache.commons.text.similarity.LevenshteinDistance

/**
 * Suggests the closest command when a prefixed message did not run any command
 */
class DidYouMeanModule(private val manager: UnleashedCommandManager) : MessageModule {
    override val priority = -100

    override suspend fun onAfterCommands(context: MessageModuleContext, commandDispatched: Boolean): MessageModuleResult {
        if (commandDispatched)
            return MessageModuleResult.CONTINUE

        val prefix = context.interaktions.config.prefix
        val content = context.event.message.contentRaw
        if (!content.startsWith(prefix) || !context.event.channel.canTalk())
            return MessageModuleResult.CONTINUE

        val label = content.removePrefix(prefix).substringBefore(" ").lowercase()
        if (label.isBlank())
            return MessageModuleResult.CONTINUE

        val nearest = manager.legacyCommandPathToDeclarations.keys
            .map { it to LevenshteinDistance.getDefaultInstance().apply(label, it) }
            .minByOrNull { it.second }
            ?.takeIf { it.second < 4 }
            ?.first

        val response = if (nearest != null)
            context.i18nContext.get(I18nKeysData.Messages.DidYouMean("$prefix$label", "$prefix$nearest"))
        else
            context.i18nContext.get(I18nKeysData.Messages.UnknownMessageCommand("$prefix$label"))

        context.event.channel.sendMessage("🤷 $response").queue()
        return MessageModuleResult.CONTINUE
    }
}
