package net.perfectdreams.interaktions.testbot.commands

import net.perfectdreams.interaktions.commands.api.MetadataKey

object TestBotMetadata {
    /**
     * The section the command shows up in on /help
     */
    val CATEGORY = MetadataKey<String>("category")

    /**
     * Commands with this set to true are left out of /help
     */
    val HIDDEN = MetadataKey<Boolean>("hidden")
}
