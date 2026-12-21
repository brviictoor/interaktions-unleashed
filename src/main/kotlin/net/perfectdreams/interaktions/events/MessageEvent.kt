package net.perfectdreams.interaktions.events

import net.dv8tion.jda.api.JDA
import net.dv8tion.jda.api.entities.*
import net.dv8tion.jda.api.entities.channel.ChannelType
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel

class MessageEvent(
    val author: User,
    val member: Member?,
    val message: Message,
    val messageId: String,
    val guild: Guild?,
    val channel: MessageChannel,
    val textChannel: TextChannel?
) {
	val jda: JDA get() = author.jda

	fun isFromType(type: ChannelType): Boolean {
		return this.channel.type == type
	}
}
