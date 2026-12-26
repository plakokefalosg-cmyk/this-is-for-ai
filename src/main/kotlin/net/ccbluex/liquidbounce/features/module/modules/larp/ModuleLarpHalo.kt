package net.ccbluex.liquidbounce.features.module.modules.larp

import net.ccbluex.liquidbounce.event.events.WorldRenderEvent
import net.ccbluex.liquidbounce.event.handler
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleCategories
import net.ccbluex.liquidbounce.render.drawGradientCircle
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.ccbluex.liquidbounce.render.renderEnvironmentForWorld
import net.ccbluex.liquidbounce.render.withPositionRelativeToCamera

object ModuleLarpHalo : ClientModule("LarpHalo", ModuleCategories.LARP) {

    private val radius by float("Radius", 0.35F, 0.1F..1F)
    private val height by float("Height", 0.35F, 0F..1F)
    private val haloColor by color("Color", Color4b(255, 215, 80, 220))

    @Suppress("unused")
    private val renderHandler = handler<WorldRenderEvent> { event ->
        val pos = player.getPosition(event.partialTicks).add(0.0, player.bbHeight.toDouble() + height, 0.0)

        renderEnvironmentForWorld(event.matrixStack) {
            withPositionRelativeToCamera(pos) {
                drawGradientCircle(radius, radius * 0.7F, haloColor, haloColor)
            }
        }
    }
}
