// Kitty Client addition (December 2026), GPL-3.0
package net.ccbluex.liquidbounce.features.module.modules.render

import net.ccbluex.liquidbounce.config.types.list.Tagged
import net.ccbluex.liquidbounce.event.events.WorldRenderEvent
import net.ccbluex.liquidbounce.event.handler
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleCategories
import net.ccbluex.liquidbounce.render.ClientRenderPipelines
import net.ccbluex.liquidbounce.render.addVertex
import net.ccbluex.liquidbounce.render.drawCustomMesh
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.ccbluex.liquidbounce.render.renderEnvironmentForWorld
import net.ccbluex.liquidbounce.render.setColor
import net.minecraft.world.phys.Vec3
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Animated sky domes made from plain geometry. Only you can see them. */
object ModuleKittySky : ClientModule("KittySky", ModuleCategories.RENDER) {

    private val sky by enumChoice("Sky", Sky.AURORA)
    private val stars by boolean("Stars", true)

    enum class Sky(override val tag: String, val low: Color4b, val high: Color4b, val cloud: Color4b) : Tagged {
        AURORA("Aurora", Color4b(5, 12, 16, 255), Color4b(2, 4, 10, 255), Color4b(60, 230, 170, 255)),
        STORM("Storm", Color4b(14, 14, 18, 255), Color4b(3, 3, 5, 255), Color4b(225, 230, 240, 255)),
        NEBULA("Nebula", Color4b(28, 12, 48, 255), Color4b(8, 3, 20, 255), Color4b(150, 70, 230, 255)),
        OCEAN("Ocean", Color4b(20, 110, 210, 255), Color4b(4, 40, 130, 255), Color4b(90, 190, 255, 255)),
        SUNSET("Sunset", Color4b(255, 140, 90, 255), Color4b(60, 30, 100, 255), Color4b(255, 90, 160, 255)),
        BLOSSOM("Blossom", Color4b(215, 150, 200, 255), Color4b(100, 50, 130, 255), Color4b(255, 200, 235, 255))
    }

    private const val AROUND = 48
    private const val RINGS = 16

    @Suppress("unused")
    private val renderHandler = handler<WorldRenderEvent> { event ->
        // Stays beyond the loaded terrain, so the depth test keeps blocks in front
        val radius = mc.options.effectiveRenderDistance * 16.0 * 1.6
        val time = (System.currentTimeMillis() % 3_600_000) / 1000.0

        fun direction(around: Int, ring: Int): Vec3 {
            val yaw = around * 2 * PI / AROUND
            val pitch = -0.15 + ring * (PI / 2 + 0.15) / RINGS
            return Vec3(cos(yaw) * cos(pitch), sin(pitch), sin(yaw) * cos(pitch))
        }

        fun colour(d: Vec3): Color4b {
            val height = d.y.coerceIn(0.0, 1.0)
            val swirl = sin(d.x * 5 + time * 0.15 + sin(d.z * 4 + time * 0.1) * 2) +
                sin(d.z * 7 - time * 0.12 + sin(d.y * 9) * 1.5)
            val amount = (swirl / 2).coerceIn(0.0, 1.0) * (1 - height * 0.5)
            fun mix(a: Int, b: Int, c: Int): Int {
                val base = a + (b - a) * height
                return (base + (c - base) * amount).toInt().coerceIn(0, 255)
            }
            return Color4b(mix(sky.low.r, sky.high.r, sky.cloud.r), mix(sky.low.g, sky.high.g, sky.cloud.g),
                mix(sky.low.b, sky.high.b, sky.cloud.b), 255)
        }

        renderEnvironmentForWorld(event.matrixStack) {
            // Positions are relative to the camera
            drawCustomMesh(ClientRenderPipelines.Cosmetics) { pose ->
                fun vertex(d: Vec3, scale: Double, color: Color4b) {
                    addVertex(pose, d.scale(scale)).setColor(color)
                }
                for (ring in 0 until RINGS) {
                    for (around in 0 until AROUND) {
                        listOf(direction(around, ring), direction(around + 1, ring),
                            direction(around + 1, ring + 1), direction(around, ring + 1))
                            .forEach { vertex(it, radius, colour(it)) }
                    }
                }
                if (stars) {
                    for (i in 0 until 250) {
                        val yaw = i * 2.399963
                        val y = 0.08 + (i * 0.618034 % 1.0) * 0.9
                        val flat = kotlin.math.sqrt(1 - y * y)
                        val d = Vec3(cos(yaw) * flat, y, sin(yaw) * flat)
                        val side = d.cross(Vec3(0.0, 1.0, 0.0)).normalize().scale(0.0022)
                        val up = side.cross(d).normalize().scale(0.0022)
                        val white = Color4b(255, 255, 255, (150 + 100 * sin(time * 2 + i)).toInt().coerceIn(0, 255))
                        listOf(d.add(up), d.add(side), d.subtract(up), d.subtract(side))
                            .forEach { vertex(it, radius * 0.99, white) }
                    }
                }
            }
        }
    }
}
