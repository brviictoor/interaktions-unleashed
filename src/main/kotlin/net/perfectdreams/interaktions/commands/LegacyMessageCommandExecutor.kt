package net.perfectdreams.interaktions.commands

import net.perfectdreams.interaktions.commands.options.OptionReference

/**
 * Provides support for legacy message commands in an interactions framework by manually mapping the arguments into Slash Commands arguments
 */
public interface LegacyMessageCommandExecutor {
    public companion object {
        public val NO_ARGS: Map<OptionReference<*>, Any> = emptyMap<OptionReference<*>, Any>()
    }

    /**
     * Converts legacy message command arguments into InteraKTions Unleashed's arguments from the current message command context
     *
     * If the result is null, the command execution will be halted!
     */
    public suspend fun convertToInteractionsArguments(context: LegacyMessageCommandContext, args: List<String>): Map<OptionReference<*>, Any?>?
}
