package net.perfectdreams.interaktions.modals

import net.perfectdreams.interaktions.InteraKTions
import net.perfectdreams.i18nhelper.core.I18nContext
import net.perfectdreams.interaktions.InteractionContext
import net.dv8tion.jda.api.interactions.modals.ModalInteraction
import dev.minn.jda.ktx.coroutines.await
import net.perfectdreams.interaktions.UnleashedHook
import net.perfectdreams.interaktions.UnleashedMentions

/**
 * Context of the executed command
 */
public class ModalContext(
    interaktions: InteraKTions,
    i18nContext: I18nContext,
    public val event: ModalInteraction
) : InteractionContext(interaktions,i18nContext, UnleashedMentions(emptyList(), emptyList(), emptyList(), emptyList()), event) {
    public suspend fun deferEdit(): UnleashedHook.InteractionHook = UnleashedHook.InteractionHook(event.deferEdit().await())
}
