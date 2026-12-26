package net.ccbluex.liquidbounce.features.module.modules.larp

import net.ccbluex.liquidbounce.event.events.WorldRenderEvent
import net.ccbluex.liquidbounce.event.handler
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleCategories
import net.ccbluex.liquidbounce.render.drawGradientCircle
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.ccbluex.liquidbounce.render.renderEnvironmentForWorld
import net.ccbluex.liquidbounce.render.withPositionRelativeToCamera
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object ModuleLarpOrbit : ClientModule("LarpOrbit", ModuleCategories.LARP) {

    private val count by int("Count", 3, 1..8)
    private val distance by float("Distance", 0.8F, 0.3F..2F)
    private val speed by float("Speed", 1F, 0.1F..5F)
    private val orbColor by color("Color", Color4b(190, 120, 255, 220))

    @Suppress("unused")
    private val renderHandler = handler<WorldRenderEvent> { event ->
        val center = player.getPosition(event.partialTicks).add(0.0, player.bbHeight / 2.0, 0.0)
        val time = (player.tickCount + event.partialTicks) * 0.1 * speed

        renderEnvironmentForWorld(event.matrixStack) {
            repeat(count) {
                val angle = time + it * 2 * PI / count
                val pos = center.add(cos(angle) * distance, sin(angle * 2) * 0.3, sin(angle) * distance)

                withPositionRelativeToCamera(pos) {
                    drawGradientCircle(0.1F, 0F, orbColor.fade(0F), orbColor)
                }
            }
        }
    }
}
