// Kitty Client addition (December 2026), GPL-3.0
package net.ccbluex.liquidbounce.features.module.modules.player

import net.ccbluex.liquidbounce.event.events.GameTickEvent
import net.ccbluex.liquidbounce.event.handler
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleCategories
import net.ccbluex.liquidbounce.utils.client.chat
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import kotlin.math.atan2
import kotlin.math.hypot

/** Singleplayer only. */
object ModuleSmartMine : ClientModule("SmartMine", ModuleCategories.PLAYER) {
    private var facing: Direction? = null

    override fun onDisabled() {
        facing = null
        release()
    }

    @Suppress("unused")
    private val tickHandler = handler<GameTickEvent> {
        val player = mc.player ?: return@handler
        val world = mc.level ?: return@handler
        if (mc.singleplayerServer?.isPublished != false) return@handler stop("it only works in singleplayer")
        if (player.health < 10f) return@handler stop("low health")
        release()
        if (mc.screen != null) return@handler
        val tool = player.mainHandItem
        if (tool.isDamageableItem && tool.maxDamage - tool.damageValue < 10) return@handler stop("tool nearly broken")

        val way = facing ?: player.direction.also { facing = it }
        val feet = player.blockPosition()
        for (distance in 1..2) {
            val ahead = feet.relative(way, distance)
            val checks = listOf(ahead, ahead.above(), ahead.above(2), ahead.below(),
                ahead.relative(way.clockWise), ahead.relative(way.counterClockWise))
            if (checks.any { !world.getBlockState(it).fluidState.isEmpty }) return@handler stop("liquid ahead")
        }
        val next = feet.relative(way)
        fun solid(pos: BlockPos) = !world.getBlockState(pos).getCollisionShape(world, pos).isEmpty
        if (!solid(next.below())) return@handler stop("drop ahead")

        player.yRot = way.toYRot()
        when {
            solid(next.above()) -> {
                player.xRot = 0f
                mc.options.keyAttack.isDown = true
            }
            solid(next) -> {
                val flat = hypot(next.x + 0.5 - player.x, next.z + 0.5 - player.z)
                player.xRot = Math.toDegrees(atan2(player.eyeY - (next.y + 0.5), flat)).toFloat()
                mc.options.keyAttack.isDown = true
            }
            else -> {
                player.xRot = 20f
                mc.options.keyUp.isDown = true
            }
        }
    }

    private fun release() {
        mc.options.keyUp.isDown = false
        mc.options.keyAttack.isDown = false
    }

    private fun stop(reason: String) {
        chat("SmartMine stopped: $reason", this)
        enabled = false
    }
}
