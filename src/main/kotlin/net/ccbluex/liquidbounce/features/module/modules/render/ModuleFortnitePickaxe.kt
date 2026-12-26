package net.ccbluex.liquidbounce.features.module.modules.render

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import net.ccbluex.liquidbounce.event.events.WorldRenderEvent
import net.ccbluex.liquidbounce.event.handler
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleCategories
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.ccbluex.liquidbounce.render.renderEnvironmentForWorld
import net.minecraft.tags.ItemTags
import net.minecraft.world.phys.Vec3

/** A two handed, over the shoulder harvesting swing with blocky arms. */
object ModuleFortnitePickaxe : ClientModule("FortnitePickaxe", ModuleCategories.LARP) {

    private val size by float("Size", 0.62F, 0.3F..1.2F)
    private val swingTime by int("SwingTime", 520, 250..1200, "ms")
    private val skinColor by color("Skin", Color4b(198, 134, 96, 255))
    private val sleeveColor by color("Sleeve", Color4b(0, 170, 170, 255))

    private var startedAt = 0L

    fun hidesPickaxe() = running && mc.player?.mainHandItem?.`is`(ItemTags.PICKAXES) == true

    @Suppress("unused")
    private val renderHandler = handler<WorldRenderEvent> { event ->
        val player = mc.player ?: return@handler
        if (!mc.options.cameraType.isFirstPerson || !hidesPickaxe()) return@handler
        val now = System.currentTimeMillis()
        // A swing always finishes; holding attack chains the next one
        if (now - startedAt >= swingTime && (mc.options.keyAttack.isDown || player.getAttackAnim(1f) > 0f)) {
            startedAt = now
        }
        val t = ((now - startedAt).toDouble() / swingTime).coerceIn(0.0, 1.0)
        fun ease(x: Double) = x * x * (3 - 2 * x)
        // Wind up over the shoulder, chop down fast, then recover
        val lift = when {
            t < 0.35 -> ease(t / 0.35)
            t < 0.55 -> 1.0 - ease((t - 0.35) / 0.2) * 2.0
            t < 1.0 -> -1.0 + ease((t - 0.55) / 0.45)
            else -> 0.0
        }
        val breathe = sin((now % 100_000) / 600.0) * 0.008
        val grip = Vec3(0.2 + lift * 0.08, -0.27 + lift * 0.12 + breathe, 0.62 - lift * 0.08)
        val angle = 0.35 - lift * 0.9
        val along = Vec3(-sin(angle) * 0.8, cos(angle), if (lift < 0) -lift * 0.9 else 0.1).normalize()
        val width = along.cross(Vec3(0.0, 0.0, 1.0)).normalize()
        val flat = along.cross(width).normalize()
        val view = KittyViewModel()

        fun place(p: Vec3) = grip.add(along.scale((p.x - 0.16) * size)).add(width.scale(p.y * size))
            .add(flat.scale(p.z * size))

        for (tri in KittyModels.load("pickaxe")) view.add(place(tri.a), place(tri.b), place(tri.c), tri.color)
        view.hand(Vec3(0.55, -0.55, 0.3), grip, along, 1.0, skinColor, sleeveColor)
        view.hand(Vec3(-0.35, -0.6, 0.3), grip.add(along.scale(0.13)), along, -1.0, skinColor, sleeveColor)

        renderEnvironmentForWorld(event.matrixStack) { view.draw(this, player.getViewVector(event.partialTicks)) }
    }
}
