package net.perfectdreams.interaktions.commands

import net.perfectdreams.interaktions.commands.options.OptionReference
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent
import net.perfectdreams.interaktions.commands.options.DiscordOptionReference
import net.perfectdreams.interaktions.commands.options.ImageReferenceDiscordOptionReference
import net.perfectdreams.interaktions.commands.options.ImageReferenceOrAttachmentDiscordOptionReference
import net.perfectdreams.interaktions.commands.options.ImageReference
import net.perfectdreams.interaktions.commands.options.ImageReferenceOrAttachment

public abstract class SlashCommandArgumentsSource {
    public abstract operator fun <T> get(argument: OptionReference<T>): T

    public class SlashCommandArgumentsEventSource(public val event: SlashCommandInteractionEvent) : SlashCommandArgumentsSource() {
        override fun <T> get(argument: OptionReference<T>): T {
            when (argument) {
                is DiscordOptionReference -> {
                    val option = event.getOption(argument.name)

                    if (option == null) {
                        if (argument.required)
                            throw RuntimeException("Missing argument ${argument.name}!")

                        return null as T
                    }

                    return argument.get(option)
                }

                is ImageReferenceDiscordOptionReference -> {
                    val imageRefOption = event.getOption(argument.name)!!

                    val imageRef = imageRefOption.asString

                    return ImageReference(imageRef) as T
                }

                is ImageReferenceOrAttachmentDiscordOptionReference -> {
                    val imageRefOption = event.getOption(argument.name + "_data")
                    val attachmentOption = event.getOption(argument.name + "_attachment")

                    val imageRef = imageRefOption?.asString
                    val attachment = attachmentOption?.asAttachment

                    return ImageReferenceOrAttachment(imageRef, attachment) as T
                }
            }
        }
    }

    public class SlashCommandArgumentsMapSource(public val event: Map<OptionReference<*>, Any?>) : SlashCommandArgumentsSource() {
        override fun <T> get(argument: OptionReference<T>): T {
            when (argument) {
                is DiscordOptionReference -> {
                    return event[argument] as T
                }

                is ImageReferenceDiscordOptionReference -> {
                    return event[argument] as T
                }

                is ImageReferenceOrAttachmentDiscordOptionReference -> {
                    return event[argument] as T
                }
            }
        }
    }
}
