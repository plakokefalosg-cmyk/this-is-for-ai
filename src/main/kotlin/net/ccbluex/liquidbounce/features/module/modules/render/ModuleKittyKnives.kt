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
import net.ccbluex.liquidbounce.utils.item.isSword
import net.minecraft.world.phys.Vec3
import kotlin.math.cos
import kotlin.math.sin

/** Draws a knife model in first person in place of your sword. Visual only. Sneak to inspect. */
object ModuleKittyKnives : ClientModule("KittyKnives", ModuleCategories.RENDER) {

    private val knife by enumChoice("Knife", Knife.KARAMBIT)
    private val finish by enumChoice("Finish", Finish.VIOLET)

    private val glowLook = tree(KittyLook("KnifeStyle", Color4b(160, 60, 255, 255)))

    /** Each section is: distance along the blade, top edge, bottom edge. */
    enum class Knife(override val tag: String, val blade: List<Triple<Double, Double, Double>>) : Tagged {
        KARAMBIT("Karambit", listOf(Triple(0.0, 0.08, -0.07), Triple(0.25, 0.14, -0.02), Triple(0.5, 0.08, -0.05),
            Triple(0.7, -0.09, -0.15), Triple(0.8, -0.3, -0.3))),
        BUTTERFLY("Butterfly", listOf(Triple(0.0, 0.06, -0.06), Triple(0.65, 0.06, -0.05), Triple(0.92, 0.01, 0.01))),
        BAYONET("Bayonet", listOf(Triple(0.0, 0.08, -0.08), Triple(0.6, 0.08, -0.08), Triple(0.8, 0.05, -0.07),
            Triple(1.0, 0.06, 0.06))),
        DAGGERS("Daggers", listOf(Triple(0.0, 0.11, -0.11), Triple(0.4, 0.06, -0.06), Triple(0.65, 0.0, 0.0))),
        M9_BAYONET("M9 Bayonet", listOf(Triple(0.0, 0.09, -0.09), Triple(0.7, 0.09, -0.09), Triple(0.85, 0.13, -0.08),
            Triple(1.08, 0.04, 0.04))),
        TANTO("Tanto", listOf(Triple(0.0, 0.07, -0.07), Triple(0.75, 0.07, -0.07), Triple(0.92, 0.07, 0.07))),
        STILETTO("Stiletto", listOf(Triple(0.0, 0.035, -0.035), Triple(0.6, 0.03, -0.03), Triple(1.05, 0.0, 0.0))),
        KUKRI("Kukri", listOf(Triple(0.0, 0.05, -0.05), Triple(0.3, 0.07, -0.06), Triple(0.65, 0.06, -0.18),
            Triple(0.95, -0.08, -0.08))),
        CLEAVER("Cleaver", listOf(Triple(0.0, 0.05, -0.08), Triple(0.15, 0.1, -0.2), Triple(0.7, 0.1, -0.2),
            Triple(0.72, 0.09, -0.19)))
    }

    enum class Finish(override val tag: String, val base: Color4b, val tip: Color4b) : Tagged {
        VIOLET("Violet", Color4b(70, 20, 150, 255), Color4b(160, 60, 255, 255)),
        RUBY("Ruby", Color4b(110, 0, 20, 255), Color4b(255, 40, 70, 255)),
        EMERALD("Emerald", Color4b(0, 90, 60, 255), Color4b(40, 230, 150, 255)),
        GOLD("Gold", Color4b(170, 110, 10, 255), Color4b(255, 220, 90, 255)),
        SUNSET("Sunset", Color4b(255, 80, 170, 255), Color4b(255, 210, 60, 255)),
        CHROME("Chrome", Color4b(100, 110, 125, 255), Color4b(235, 240, 250, 255)),
        SAPPHIRE("Sapphire", Color4b(10, 30, 120, 255), Color4b(60, 150, 255, 255)),
        GALAXY("Galaxy", Color4b(20, 10, 60, 255), Color4b(230, 90, 220, 255)),
        MIDNIGHT("Midnight", Color4b(12, 12, 18, 255), Color4b(70, 80, 120, 255)),
        RAINBOW("Rainbow", Color4b(0, 0, 0, 255), Color4b(0, 0, 0, 255)),
        CUSTOM("Custom colour", Color4b(0, 0, 0, 255), Color4b(0, 0, 0, 255))
    }

    private val attack by enumChoice("AttackAnimation", Attack.SLASH)
    private val drawFlip by boolean("DrawFlip", true)
    private val idleBob by boolean("IdleBob", true)
    private val trail by boolean("SwingTrail", true)

    enum class Attack(override val tag: String) : Tagged { SLASH("Slash"), STAB("Stab"), SPIN("Spin") }

    private var heldItem: Any? = null
    private var drawnAt = 0L

    private fun rainbow(offset: Float): Color4b {
        val rgb = java.awt.Color.HSBtoRGB((System.currentTimeMillis() % 4000) / 4000f + offset, 0.8f, 1f)
        return Color4b((rgb shr 16) and 0xFF, (rgb shr 8) and 0xFF, rgb and 0xFF, 255)
    }

    @Suppress("unused")
    private val renderHandler = handler<WorldRenderEvent> { event ->
        val player = mc.player ?: return@handler
        val now = System.currentTimeMillis()
        if (heldItem !== player.mainHandItem.item) {
            heldItem = player.mainHandItem.item
            drawnAt = now
        }
        if (!mc.options.cameraType.isFirstPerson || !player.mainHandItem.isSword || ModuleKittyCustom.hidesSword()) return@handler
        val left = 1.0 - ((now - drawnAt) / 450.0).coerceIn(0.0, 1.0)
        val drawing = if (drawFlip) left * left * left else 0.0
        val bob = if (idleBob) sin((now % 100_000) / 450.0) * 0.012 else 0.0
        val progress = player.getAttackAnim(event.partialTicks).toDouble()

        val look = player.getViewVector(event.partialTicks)
        val right = look.cross(Vec3(0.0, 1.0, 0.0)).normalize()
        val up = right.cross(look).normalize()
        val swing = sin(player.getAttackAnim(event.partialTicks) * Math.PI)
        val spin = if (player.isShiftKeyDown) (System.currentTimeMillis() % 3_600_000) / 250.0 else 0.0

        val custom = glowLook.paint
        val baseColor = when (finish) {
            Finish.CUSTOM -> Color4b(custom.r / 2, custom.g / 2, custom.b / 2, 255)
            Finish.RAINBOW -> rainbow(0.0f)
            else -> finish.base
        }
        val tipColor = when (finish) {
            Finish.CUSTOM -> custom
            Finish.RAINBOW -> rainbow(0.35f)
            else -> finish.tip
        }

        renderEnvironmentForWorld(event.matrixStack) {
            drawCustomMesh(ClientRenderPipelines.Quads) { pose ->
                val sides = if (knife == Knife.DAGGERS) listOf(1.0, -1.0) else listOf(1.0)
                for (s in sides) {
                    // Positions are relative to the camera
                    val anchor = look.scale(0.6 + swing * 0.15).add(right.scale(s * (0.32 - swing * 0.2)))
                        .add(up.scale(-0.24 + bob - drawing * 0.35))
                        .add(look.scale(if (attack == Attack.STAB) swing * 0.35 else 0.0))
                    val motion = when (attack) {
                        Attack.SLASH -> swing * 1.3
                        Attack.STAB -> swing * 0.25
                        Attack.SPIN -> progress * Math.PI * 2
                    }
                    val lean = 0.35 + motion + spin + drawing * Math.PI * 2
                    val along = up.scale(cos(lean)).add(right.scale(-s * sin(lean))).add(look.scale(0.25)).normalize()
                    val across = along.cross(look).normalize().scale(s)

                    fun at(u: Double, v: Double) = anchor.add(along.scale(u * 0.3)).add(across.scale(v * 0.3))
                    fun quad(a: Vec3, b: Vec3, c: Vec3, d: Vec3, first: Color4b, second: Color4b = first) {
                        addVertex(pose, a).setColor(first)
                        addVertex(pose, b).setColor(first)
                        addVertex(pose, c).setColor(second)
                        addVertex(pose, d).setColor(second)
                    }
                    fun box(from: Double, to: Double, low: Double, high: Double, color: Color4b) =
                        quad(at(from, low), at(from, high), at(to, high), at(to, low), color)

                    val grip = Color4b(30, 28, 36, 255)
                    if (trail && swing > 0.05) {
                        fun arc(k: Int, u: Double): Vec3 {
                            val angle = lean - k * 0.14
                            val dir = up.scale(cos(angle)).add(right.scale(-s * sin(angle))).add(look.scale(0.25))
                            return anchor.add(dir.normalize().scale(u * 0.3))
                        }
                        for (k in 0 until 7) {
                            val alpha = (swing * (150 - k * 20)).toInt().coerceIn(0, 255)
                            quad(arc(k, 0.45), arc(k, 1.0), arc(k + 1, 1.0), arc(k + 1, 0.45),
                                Color4b(tipColor.r, tipColor.g, tipColor.b, alpha))
                        }
                    }
                    if (knife == Knife.BUTTERFLY) {
                        box(-0.55, 0.0, 0.02, 0.09, grip)
                        box(-0.55, 0.0, -0.09, -0.02, grip)
                    } else {
                        box(-0.45, 0.0, -0.08, 0.08, grip)
                    }
                    for (i in 1..3) box(-0.11 * i - 0.02, -0.11 * i, -0.08, 0.08, tipColor)
                    if (knife == Knife.BAYONET || knife == Knife.M9_BAYONET) box(-0.03, 0.04, -0.17, 0.17, grip)
                    if (knife == Knife.KARAMBIT) {
                        for (i in 0 until 12) {
                            fun ring(n: Int, r: Double) = at(-0.55 + cos(n * Math.PI / 6) * r, sin(n * Math.PI / 6) * r)
                            quad(ring(i, 0.12), ring(i + 1, 0.12), ring(i + 1, 0.075), ring(i, 0.075), baseColor)
                        }
                    }
                    for (i in 0..2) box(-0.4 + i * 0.13, -0.37 + i * 0.13, -0.015, 0.015, Color4b(200, 200, 210, 255))
                    box(-0.5, -0.45, -0.1, 0.1, baseColor)
                    if (knife == Knife.M9_BAYONET) {
                        // Sawback teeth along the spine
                        for (i in 0..5) box(0.15 + i * 0.08, 0.19 + i * 0.08, 0.09, 0.12, tipColor)
                    }
                    knife.blade.zipWithNext { a, b ->
                        quad(at(a.first, a.third), at(a.first, a.second), at(b.first, b.second), at(b.first, b.third),
                            baseColor, tipColor)
                        quad(at(a.first, a.third), at(a.first, a.third + 0.025), at(b.first, b.third + 0.025),
                            at(b.first, b.third), Color4b(235, 235, 245, 255))
                        quad(at(a.first, a.second - 0.045), at(a.first, a.second - 0.025), at(b.first, b.second - 0.025),
                            at(b.first, b.second - 0.045), Color4b(20, 16, 30, 180))
                        if (glowLook.effect) {
                            val pulse = (90 + 60 * sin((System.currentTimeMillis() % 100_000) / 200.0 + a.first * 6)).toInt()
                            val aura = Color4b(custom.r, custom.g, custom.b, pulse)
                            quad(at(a.first, a.second), at(a.first, a.second + 0.07), at(b.first, b.second + 0.07), at(b.first, b.second), aura)
                            quad(at(a.first, a.third), at(a.first, a.third - 0.07), at(b.first, b.third - 0.07), at(b.first, b.third), aura)
                        }
                    }
                }
            }
        }
    }
}
