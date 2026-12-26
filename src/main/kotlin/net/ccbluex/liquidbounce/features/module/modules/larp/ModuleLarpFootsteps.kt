package net.ccbluex.liquidbounce.features.module.modules.larp

import net.ccbluex.liquidbounce.event.events.GameTickEvent
import net.ccbluex.liquidbounce.event.events.WorldRenderEvent
import net.ccbluex.liquidbounce.event.handler
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleCategories
import net.ccbluex.liquidbounce.render.drawGradientCircle
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.ccbluex.liquidbounce.render.renderEnvironmentForWorld
import net.ccbluex.liquidbounce.render.withPositionRelativeToCamera
import net.ccbluex.liquidbounce.utils.collection.ExpiringList.Companion.ExpiringList
import net.minecraft.world.phys.Vec3

object ModuleLarpFootsteps : ClientModule("LarpFootsteps", ModuleCategories.LARP) {

    private val lifetime by int("Lifetime", 40, 10..100)
    private val stepColor by color("Color", Color4b(255, 120, 200, 180))

    private val steps = ExpiringList<Vec3>()

    override fun onDisabled() {
        steps.clear()
    }

    @Suppress("unused")
    private val tickHandler = handler<GameTickEvent> {
        if (player.onGround() && player.tickCount % 5 == 0 && player.deltaMovement.horizontalDistanceSqr() > 0.001) {
            steps.add(player.position().add(0.0, 0.01, 0.0), lifetime)
        }
    }

    @Suppress("unused")
    private val renderHandler = handler<WorldRenderEvent> { event ->
        renderEnvironmentForWorld(event.matrixStack) {
            steps.forEach {
                val alpha = (steps.timeToDie(it).toFloat() / lifetime).coerceIn(0F, 1F)

                withPositionRelativeToCamera(it.value) {
                    drawGradientCircle(0.18F, 0F, stepColor.fade(alpha), stepColor.fade(alpha))
                }
            }
        }
    }
}
