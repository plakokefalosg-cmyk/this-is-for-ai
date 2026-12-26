package net.ccbluex.liquidbounce.features.module.modules.render

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import net.ccbluex.liquidbounce.config.types.list.Tagged
import net.ccbluex.liquidbounce.event.events.WorldRenderEvent
import net.ccbluex.liquidbounce.event.handler
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleCategories
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.ccbluex.liquidbounce.render.renderEnvironmentForWorld
import net.ccbluex.liquidbounce.utils.item.isSword
import net.minecraft.world.phys.Vec3

object ModuleKittyKnives : ClientModule("KittyKnives", ModuleCategories.RENDER) {

    private val knife by enumChoice("Knife", Knife.KARAMBIT)
    private val finish by enumChoice("Finish", Finish.ORIGINAL)
    private val attack by enumChoice("AttackAnimation", Attack.SLASH)
    private val trickEvery by int("TrickEvery", 6, 0..30, "s")
    private val leftHand by boolean("LeftHand", true)
    private val gloveColor by color("Glove", Color4b(38, 36, 42, 255))
    private val sleeveColor by color("Sleeve", Color4b(62, 74, 56, 255))

    enum class Knife(override val tag: String, val model: String) : Tagged {
        KARAMBIT("Karambit", "karambit"), BUTTERFLY("Butterfly", "butterfly"), BAYONET("Bayonet", "bayonet"),
        M9("M9 Bayonet", "m9"), FLIP("Flip", "flip"), FALCHION("Falchion", "falchion"),
        BOWIE("Bowie", "bowie"), DEFAULT("Default", "default")
    }

    enum class Finish(override val tag: String, val tint: Color4b?) : Tagged {
        ORIGINAL("Original", null), VIOLET("Violet", Color4b(160, 60, 255, 255)),
        RUBY("Ruby", Color4b(255, 40, 70, 255)), EMERALD("Emerald", Color4b(40, 230, 150, 255)),
        GOLD("Gold", Color4b(255, 210, 70, 255)), SAPPHIRE("Sapphire", Color4b(60, 150, 255, 255))
    }

    enum class Attack(override val tag: String) : Tagged { SLASH("Slash"), STAB("Stab"), SPIN("Spin") }

    private var heldItem: Any? = null
    private var drawnAt = 0L

    @Suppress("unused")
    private val renderHandler = handler<WorldRenderEvent> { event ->
        val player = mc.player ?: return@handler
        val now = System.currentTimeMillis()
        if (heldItem !== player.mainHandItem.item) {
            heldItem = player.mainHandItem.item
            drawnAt = now
        }
        if (!mc.options.cameraType.isFirstPerson || !player.mainHandItem.isSword ||
            ModuleKittyCustom.hidesSword()) return@handler

        val left = 1.0 - ((now - drawnAt) / 500.0).coerceIn(0.0, 1.0)
        val draw = left * left * left
        val progress = player.getAttackAnim(event.partialTicks).toDouble()
        val swing = sin(progress * PI)

        // 0..1 while playing a trick: on a timer, or all the time while sneaking
        val period = trickEvery * 1000L
        val trick = when {
            player.isShiftKeyDown -> (now % 1600) / 1600.0
            period > 0 && (now - drawnAt) % period > period - 1600 -> ((now - drawnAt) % period - period + 1600) / 1600.0
            else -> 0.0
        }
        val eased = trick * trick * (3 - 2 * trick)
        val toss = if (knife == Knife.KARAMBIT) 0.0 else sin(trick * PI) * 0.12
        val turns = if (knife == Knife.BUTTERFLY) 3 else if (knife == Knife.KARAMBIT) 2 else 1

        val bob = sin((now % 100_000) / 450.0) * 0.008
        val grip = Vec3(0.24 - swing * 0.22, -0.2 + bob - draw * 0.3, 0.55 + if (attack == Attack.STAB) swing * 0.25 else 0.0)
        val motion = when (attack) {
            Attack.SLASH -> swing * 1.5
            Attack.STAB -> swing * 0.3
            Attack.SPIN -> progress * PI * 2
        }
        val rest = 0.55
        val angle = rest + motion + eased * PI * 2 * turns + draw * PI * 2
        val along = Vec3(-sin(angle), cos(angle), 0.15).normalize()
        val width = Vec3(-cos(angle), -sin(angle), 0.0)
        val flat = along.cross(width).normalize()
        val gripAt = if (knife == Knife.KARAMBIT) 0.12 else 0.18
        val pivot = grip.add(0.0, toss, 0.0)
        val view = KittyViewModel()

        fun place(p: Vec3) = pivot.add(along.scale((p.x - gripAt) * 0.38)).add(width.scale(p.y * 0.38))
            .add(flat.scale(p.z * 0.38))

        for (t in KittyModels.load(knife.model)) {
            val tint = finish.tint
            val color = if (tint != null && t.a.x > 0.45) {
                val shine = 0.45 + (t.color.r + t.color.g + t.color.b) / 765.0 * 0.8
                Color4b((tint.r * shine).toInt().coerceAtMost(255), (tint.g * shine).toInt().coerceAtMost(255),
                    (tint.b * shine).toInt().coerceAtMost(255), 255)
            } else {
                t.color
            }
            view.add(place(t.a), place(t.b), place(t.c), color)
        }

        // The hand keeps its hold while the knife spins around it
        val handAxis = Vec3(-sin(rest + swing), cos(rest + swing), 0.15)
        view.hand(Vec3(0.5, -0.55, 0.3), grip, handAxis, 1.0, gloveColor, sleeveColor)
        if (leftHand) {
            val reach = sin(trick * PI)
            val rest2 = Vec3(-0.3 + reach * 0.34, -0.32 + reach * 0.1 + bob - draw * 0.2, 0.58)
            view.hand(Vec3(-0.55, -0.55, 0.3), rest2, Vec3(0.5, 0.8, 0.2), -1.0, gloveColor, sleeveColor)
        }

        renderEnvironmentForWorld(event.matrixStack) { view.draw(this, player.getViewVector(event.partialTicks)) }
    }
}
