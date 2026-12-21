package net.perfectdreams.interaktions.commands

import net.dv8tion.jda.api.JDA
import net.perfectdreams.interaktions.InteraKTions
import net.dv8tion.jda.api.entities.User
import net.perfectdreams.i18nhelper.core.I18nContext
import dev.minn.jda.ktx.messages.InlineMessage
import net.dv8tion.jda.api.utils.messages.MessageCreateData
import net.perfectdreams.interaktions.InteractionMessage

/**
 * A context related to commands
 */
interface CommandContext {
    val jda: JDA
    val interaktions: InteraKTions
    val user: User
    val i18nContext: I18nContext
    val rootDeclaration: SlashCommandDeclaration
    val commandDeclaration: SlashCommandDeclaration

    suspend fun reply(ephemeral: Boolean, builder: suspend InlineMessage<MessageCreateData>.() -> Unit): InteractionMessage
}
