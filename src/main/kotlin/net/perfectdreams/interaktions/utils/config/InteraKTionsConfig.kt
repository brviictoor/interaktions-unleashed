package net.perfectdreams.interaktions.utils.config

import kotlinx.serialization.Serializable

@Serializable
data class InteraKTionsConfig(
    val token: String,
    val prefix: String,
    val enableMessageCommands: Boolean = true,
    val registerGlobally: Boolean,
    val guildsToBeRegistered: List<Long>,
    val languageManager: LanguageManagerConfig
) {
    @Serializable
    data class LanguageManagerConfig(
        val defaultLanguageId: String,
        val languagesPath: String
    )
}
