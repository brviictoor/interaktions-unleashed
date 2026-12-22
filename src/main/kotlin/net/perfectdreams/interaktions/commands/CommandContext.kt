package net.perfectdreams.interaktions.commands

import net.dv8tion.jda.api.JDA
import net.perfectdreams.interaktions.InteraKTions
import net.dv8tion.jda.api.entities.User
import net.perfectdreams.i18nhelper.core.I18nContext
import dev.minn.jda.ktx.messages.InlineMessage
import net.dv8tion.jda.api.utils.messages.MessageCreateData
import net.perfectdreams.interaktions.InteractionMessage
import net.perfectdreams.interaktions.UnleashedContext
import net.perfectdreams.interaktions.commands.api.CommandMetadata

/**
 * A context related to commands, both application commands and legacy message commands
 */
public interface CommandContext {
    public val jda: JDA
    public val interaktions: InteraKTions
    public val user: User
    public val i18nContext: I18nContext
    /**
     * The top level command, the same as [commandDeclaration] when the command has no subcommands
     */
    public val rootDeclaration: ExecutableApplicationCommandDeclaration

    /**
     * The command or subcommand being executed
     */
    public val commandDeclaration: ExecutableApplicationCommandDeclaration

    public suspend fun reply(ephemeral: Boolean, builder: suspend InlineMessage<MessageCreateData>.() -> Unit): InteractionMessage
}


/**
 * The metadata of the command being executed, empty when this context does not come from a command
 */
public val UnleashedContext.commandMetadata: CommandMetadata
    get() = (this as? CommandContext)?.commandDeclaration?.metadata ?: CommandMetadata.EMPTY
