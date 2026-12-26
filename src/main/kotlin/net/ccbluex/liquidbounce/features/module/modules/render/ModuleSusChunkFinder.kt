package net.ccbluex.liquidbounce.features.module.modules.render

import net.ccbluex.liquidbounce.render.drawLine
import net.ccbluex.liquidbounce.render.engine.type.Vec3f
import net.ccbluex.liquidbounce.render.longLines
import net.ccbluex.liquidbounce.utils.client.toRadians
import net.ccbluex.liquidbounce.utils.math.toVec3f
import net.ccbluex.liquidbounce.event.events.GameTickEvent
import net.ccbluex.liquidbounce.event.events.WorldChangeEvent
import net.ccbluex.liquidbounce.event.events.WorldRenderEvent
import net.ccbluex.liquidbounce.event.handler
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleCategories
import net.ccbluex.liquidbounce.render.drawPlane
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.ccbluex.liquidbounce.render.renderEnvironmentForWorld
import net.ccbluex.liquidbounce.render.withPositionRelativeToCamera
import net.ccbluex.liquidbounce.utils.client.chat
import net.minecraft.world.level.ChunkPos
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity
import net.minecraft.world.level.block.entity.BarrelBlockEntity
import net.minecraft.world.level.block.entity.BeaconBlockEntity
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity
import net.minecraft.world.level.block.entity.ChestBlockEntity
import net.minecraft.world.level.block.entity.CrafterBlockEntity
import net.minecraft.world.level.block.entity.DispenserBlockEntity
import net.minecraft.world.level.block.entity.EnderChestBlockEntity
import net.minecraft.world.level.block.entity.HopperBlockEntity
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity
import net.minecraft.world.level.block.entity.SpawnerBlockEntity
import net.minecraft.world.phys.Vec3

/** Marks loaded chunks that hold an unusual amount of storage and machines. */
object ModuleSusChunkFinder : ClientModule("SusChunkFinder", ModuleCategories.RENDER) {

    private val minScore by int("Sensitivity", 12, 2..100, "points")
    private val maxY by int("OnlyBelowY", 320, -64..320)
    private val range by int("Range", 8, 2..32, "chunks")
    private val notify by boolean("Notify", true)
    private val susColor by color("Color", Color4b(255, 60, 200, 90))

    private val found = LinkedHashMap<ChunkPos, Int>()
    private val tracers by boolean("Tracers", true)
    private val beam by boolean("Beam", true)

    private val known = HashSet<ChunkPos>()
    private var ticks = 0

    override fun onDisabled() {
        found.clear()
        known.clear()
        ticks = 0
    }

    @Suppress("unused")
    private val worldHandler = handler<WorldChangeEvent> {
        found.clear()
        known.clear()
        ticks = 0
    }

    @Suppress("unused")
    private val tickHandler = handler<GameTickEvent> {
        val level = mc.level ?: return@handler
        if (ticks++ % 40 != 0) return@handler
        val center = player.chunkPosition()
        // Rebuilt each scan, so emptied or far away chunks drop off
        found.clear()
        for (x in center.x - range..center.x + range) for (z in center.z - range..center.z + range) {
            if (!level.hasChunk(x, z)) continue
            val score = level.getChunk(x, z).blockEntities.values.sumOf { entity ->
                val points = when (entity) {
                    is SpawnerBlockEntity, is BeaconBlockEntity -> 6
                    is ShulkerBoxBlockEntity -> 5
                    is HopperBlockEntity, is CrafterBlockEntity, is EnderChestBlockEntity -> 3
                    is BrewingStandBlockEntity, is BarrelBlockEntity, is DispenserBlockEntity -> 2
                    is ChestBlockEntity, is AbstractFurnaceBlockEntity -> 1
                    else -> 0
                }
                if (entity.blockPos.y <= maxY) points else 0
            }
            val pos = ChunkPos(x, z)
            if (score >= minScore) {
                found[pos] = score
                if (known.add(pos) && notify) {
                    chat("Sus chunk at ${pos.minBlockX + 8}, ${pos.minBlockZ + 8} (score $score)", this)
                }
            }
        }
    }

    @Suppress("unused")
    private val renderHandler = handler<WorldRenderEvent> { event ->
        renderEnvironmentForWorld(event.matrixStack) {
            for (chunk in found.keys) {
                val y = player.y - 1.0
                withPositionRelativeToCamera(Vec3(chunk.minBlockX.toDouble(), y, chunk.minBlockZ.toDouble())) {
                    drawPlane(16f, 16f, susColor, susColor.darker())
                }
            }

            val eyeVector = Vec3f(0.0, 0.0, 1.0)
                .rotateX(-camera.xRot().toRadians())
                .rotateY(-camera.yRot().toRadians())
            val line = susColor.alpha(255).argb

            longLines {
                for (chunk in found.keys) {
                    val x = chunk.minBlockX.toDouble()
                    val z = chunk.minBlockZ.toDouble()
                    val y = player.y - 1.0
                    fun point(dx: Double, dy: Double, dz: Double) =
                        relativeToCamera(Vec3(x + dx, y + dy, z + dz)).toVec3f()

                    val corners = listOf(point(0.0, 0.0, 0.0), point(16.0, 0.0, 0.0),
                        point(16.0, 0.0, 16.0), point(0.0, 0.0, 16.0))
                    for (i in 0..3) drawLine(corners[i], corners[(i + 1) % 4], line)
                    if (tracers) drawLine(eyeVector, point(8.0, 0.0, 8.0), line)
                    if (beam) drawLine(point(8.0, 0.0, 8.0), point(8.0, 80.0, 8.0), line)
                }
            }
        }
    }
}
