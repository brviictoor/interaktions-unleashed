package net.perfectdreams.interaktions.utils

object DiscordRegexes {
    val DiscordEmote = Regex("<(a)?:([a-zA-Z0-9_]+):([0-9]+)>")
    val USER_MENTION_REGEX = Regex("<@!?(\\d+)>")
}