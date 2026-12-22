package net.perfectdreams.interaktions.events

import net.dv8tion.jda.api.JDA
import net.dv8tion.jda.api.entities.*
import net.dv8tion.jda.api.entities.channel.ChannelType
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel

public class MessageEvent(
    public val author: User,
    public val member: Member?,
    public val message: Message,
    public val messageId: String,
    public val guild: Guild?,
    public val channel: MessageChannel,
    public val textChannel: TextChannel?
) {
	public val jda: JDA get() = author.jda

	public fun isFromType(type: ChannelType): Boolean {
		return this.channel.type == type
	}
}
