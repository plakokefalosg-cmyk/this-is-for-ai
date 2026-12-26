// Kitty Client addition (December 2026), GPL-3.0
package net.ccbluex.liquidbounce.features.module.modules.player

import net.ccbluex.liquidbounce.event.events.GameTickEvent
import net.ccbluex.liquidbounce.event.handler
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleCategories
import net.ccbluex.liquidbounce.utils.client.chat
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.InteractionHand
import net.minecraft.world.item.BlockItem
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.CropBlock
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.Vec3
import kotlin.math.atan2

/** Singleplayer only. */
object ModuleSmartFarm : ClientModule("SmartFarm", ModuleCategories.PLAYER) {
    private var cooldown = 0

    override fun onDisabled() = release()

    @Suppress("unused")
    private val tickHandler = handler<GameTickEvent> {
        val player = mc.player ?: return@handler
        val world = mc.level ?: return@handler
        if (mc.singleplayerServer?.isPublished != false) return@handler stop("it only works in singleplayer")
        if (player.health < 10f) return@handler stop("low health")
        release()
        if (mc.screen != null || cooldown-- > 0) return@handler

        val feet = BlockPos.containing(player.x, player.y + 0.1, player.z)
        val seed = (player.mainHandItem.item as? BlockItem)?.block is CropBlock
        fun mature(pos: BlockPos): Boolean {
            val state = world.getBlockState(pos)
            return (state.block as? CropBlock)?.isMaxAge(state) == true
        }
        val target = BlockPos.betweenClosed(feet.offset(-8, 0, -8), feet.offset(8, 0, 8))
            .map { it.immutable() }
            .filter { mature(it) || seed && world.getBlockState(it).isAir &&
                world.getBlockState(it.below()).block == Blocks.FARMLAND }
            .minByOrNull { it.distSqr(feet) } ?: return@handler

        val dx = target.x + 0.5 - player.x
        val dz = target.z + 0.5 - player.z
        if (dx * dx + dz * dz > 4.0) {
            player.yRot = Math.toDegrees(atan2(dz, dx)).toFloat() - 90f
            mc.options.keyUp.isDown = true
            return@handler
        }
        if (mature(target)) {
            mc.gameMode?.startDestroyBlock(target, Direction.UP)
        } else {
            val hit = BlockHitResult(Vec3.atCenterOf(target.below()).add(0.0, 0.5, 0.0), Direction.UP,
                target.below(), false)
            mc.gameMode?.useItemOn(player, InteractionHand.MAIN_HAND, hit)
        }
        player.swing(InteractionHand.MAIN_HAND)
        cooldown = 4
    }

    private fun release() {
        mc.options.keyUp.isDown = false
        mc.options.keyAttack.isDown = false
    }

    private fun stop(reason: String) {
        chat("SmartFarm stopped: $reason", this)
        enabled = false
    }
}
