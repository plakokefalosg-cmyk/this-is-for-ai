// Kitty Client addition (December 2026), GPL-3.0
package net.ccbluex.liquidbounce.features.module.modules.render

import net.ccbluex.liquidbounce.config.types.list.Tagged
import net.ccbluex.liquidbounce.event.events.GameTickEvent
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
import net.ccbluex.liquidbounce.utils.entity.interpolateCurrentPosition
import net.minecraft.client.CameraType
import net.minecraft.client.model.geom.ModelPart
import net.minecraft.util.Mth
import net.minecraft.world.phys.Vec3
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** Emotes that only you can see. Bounce adds a hopping car. Sit poses the legs without lowering the body. */
object ModuleKittyEmotes : ClientModule("KittyEmotes", ModuleCategories.RENDER) {

    private val emote by enumChoice("Emote", Emote.BOUNCE)
    private val carLook = tree(KittyLook("CarStyle", Color4b(28, 28, 34, 255)))
    private val sedanRoof by boolean("SedanRoof", true)
    private var previousCamera: CameraType? = null

    enum class Emote(override val tag: String) : Tagged { BOUNCE("Bounce"), WAVE("Wave"), DAB("Dab"), DANCE("Dance"),
        CLAP("Clap"), SALUTE("Salute"), CHEER("Cheer"), T_POSE("T-Pose"), ZOMBIE("Zombie"),
        HEADBANG("Headbang"), FLOSS("Floss"), SIT("Sit"), ROBOT("Robot")
    }

    private fun seconds() = (System.currentTimeMillis() % 3_600_000) / 1000.0

    override fun onDisabled() {
        previousCamera?.let { mc.options.cameraType = it }
        previousCamera = null
    }

    @Suppress("unused")
    private val tickHandler = handler<GameTickEvent> {
        if (previousCamera == null) {
            previousCamera = mc.options.cameraType
            mc.options.cameraType = CameraType.THIRD_PERSON_FRONT
        }
    }

    /** Called by the humanoid model mixin for your own player. */
    fun pose(head: ModelPart, rightArm: ModelPart, leftArm: ModelPart, rightLeg: ModelPart, leftLeg: ModelPart) {
        if (!running) return
        val beat = sin(seconds() * 6).toFloat()
        when (emote) {
            Emote.BOUNCE -> {
                rightArm.xRot = -2.6f + beat * 0.3f
                leftArm.xRot = -2.6f - beat * 0.3f
                head.xRot = max(0f, beat) * 0.3f
            }
            Emote.WAVE -> {
                rightArm.xRot = 0f
                rightArm.zRot = 2.5f + beat * 0.35f
            }
            Emote.DAB -> {
                rightArm.xRot = -1.5f
                rightArm.yRot = -0.9f
                leftArm.xRot = 0f
                leftArm.zRot = -1.9f
                head.xRot = 0.5f
                head.yRot = -0.5f
            }
            Emote.DANCE -> {
                rightArm.xRot = -1.4f + beat
                leftArm.xRot = -1.4f - beat
                rightLeg.zRot = max(0f, beat) * 0.35f
                leftLeg.zRot = -max(0f, -beat) * 0.35f
                head.zRot = beat * 0.2f
            }
            Emote.CLAP -> {
                rightArm.xRot = -1.4f
                leftArm.xRot = -1.4f
                rightArm.yRot = -0.35f - beat * 0.3f
                leftArm.yRot = 0.35f + beat * 0.3f
            }
            Emote.SALUTE -> {
                rightArm.xRot = -2.3f
                rightArm.yRot = -0.7f
                rightArm.zRot = 0f
            }
            Emote.CHEER -> {
                rightArm.xRot = 0f
                leftArm.xRot = 0f
                rightArm.zRot = 2.6f + beat * 0.25f
                leftArm.zRot = -2.6f - beat * 0.25f
            }
            Emote.T_POSE -> {
                rightArm.xRot = 0f
                leftArm.xRot = 0f
                rightArm.zRot = Mth.HALF_PI
                leftArm.zRot = -Mth.HALF_PI
            }
            Emote.ZOMBIE -> {
                rightArm.xRot = -Mth.HALF_PI + beat * 0.08f
                leftArm.xRot = -Mth.HALF_PI - beat * 0.08f
                head.zRot = 0.25f
            }
            Emote.HEADBANG -> {
                head.xRot = beat * 0.7f
                rightArm.xRot = -0.8f
                leftArm.xRot = -0.8f
            }
            Emote.FLOSS -> {
                rightArm.zRot = beat * 0.8f
                leftArm.zRot = beat * 0.8f
                rightArm.xRot = if (beat > 0) 0.4f else -0.4f
                leftArm.xRot = rightArm.xRot
            }
            Emote.SIT -> {
                rightLeg.xRot = -1.45f
                leftLeg.xRot = -1.45f
                rightLeg.yRot = 0.3f
                leftLeg.yRot = -0.3f
                rightArm.xRot = -0.6f
                leftArm.xRot = -0.6f
            }
            Emote.ROBOT -> {
                val step = if (beat > 0) 1f else 0f
                rightArm.xRot = -Mth.HALF_PI * step
                leftArm.xRot = -Mth.HALF_PI * (1f - step)
                head.yRot = (step - 0.5f) * 0.9f
            }
        }
    }

    @Suppress("unused")
    private val renderHandler = handler<WorldRenderEvent> { event ->
        val player = mc.player ?: return@handler
        if (emote != Emote.BOUNCE) return@handler
        val pos = player.interpolateCurrentPosition(event.partialTicks)
        val yaw = player.yBodyRot * Mth.DEG_TO_RAD
        val forward = Vec3(-sin(yaw).toDouble(), 0.0, cos(yaw).toDouble())
        val right = Vec3(-cos(yaw).toDouble(), 0.0, -sin(yaw).toDouble())
        val beat = sin(seconds() * 6)
        val front = max(0.0, beat) * 0.22
        val rear = max(0.0, -beat) * 0.22

        renderEnvironmentForWorld(event.matrixStack) {
            val eye = camera.position()
            drawCustomMesh(ClientRenderPipelines.Cosmetics) { pose ->
                fun ground(x: Double, y: Double, z: Double) =
                    pos.add(right.scale(x)).add(forward.scale(z)).add(0.0, y, 0.0).subtract(eye)
                fun body(x: Double, y: Double, z: Double) =
                    ground(x, y + rear + (front - rear) * (z + 1.3) / 2.6, z)
                fun face(a: Vec3, b: Vec3, c: Vec3, d: Vec3, color: Color4b) =
                    listOf(a, b, c, d).forEach { addVertex(pose, it).setColor(color) }
                fun box(w: Double, y0: Double, y1: Double, z0: Double, z1: Double, x: Double, c: Color4b) {
                    val side = Color4b(c.r * 3 / 4, c.g * 3 / 4, c.b * 3 / 4, c.a)
                    val p = listOf(y0, y1).flatMap { y ->
                        listOf(body(x - w, y, z0), body(x + w, y, z0), body(x + w, y, z1), body(x - w, y, z1))
                    }
                    face(p[4], p[5], p[6], p[7], c)
                    face(p[0], p[1], p[2], p[3], side)
                    for (i in 0 until 4) face(p[i], p[(i + 1) % 4], p[(i + 1) % 4 + 4], p[i + 4], side)
                }

                box(0.65, 0.22, 0.62, -1.3, 1.3, 0.0, carLook.paint)
                box(0.57, 0.45, 0.7, 1.3, 1.36, 0.0, Color4b(170, 175, 185, 255))
                box(0.68, 0.24, 0.34, -1.38, -1.3, 0.0, Color4b(170, 175, 185, 255))
                box(0.68, 0.24, 0.34, 1.3, 1.38, 0.0, Color4b(170, 175, 185, 255))
                for (x in listOf(-0.73, 0.73)) box(0.07, 0.68, 0.8, 0.42, 0.52, x, carLook.paint)
                box(0.66, 0.62, 0.68, -1.3, 1.3, 0.0, Color4b(200, 204, 212, 255))
                box(0.55, 0.68, 1.0, 0.5, 0.56, 0.0, Color4b(140, 200, 255, 110))
                if (sedanRoof) {
                    // Original two-tone luxury sedan: silver roof, pillars and grille
                    val silver = Color4b(198, 202, 212, 255)
                    box(0.6, 1.62, 1.72, -0.95, 0.5, 0.0, silver)
                    for (x in listOf(-0.56, 0.56)) {
                        for (z in listOf(-0.93, -0.2, 0.46)) box(0.035, 0.68, 1.62, z, z + 0.06, x, silver)
                    }
                    for (i in -4..4) box(0.015, 0.36, 0.6, 1.36, 1.39, i * 0.07, silver)
                }
                box(0.5, 0.68, 0.98, -0.55, -0.42, 0.0, Color4b(245, 225, 190, 255))
                val chrome = Color4b(215, 220, 232, 255)
                val black = Color4b(20, 18, 24, 255)
                for (x in listOf(-0.3, 0.3)) {
                    box(0.18, 0.68, 0.76, -0.45, -0.1, x, black)
                    box(0.18, 0.68, 1.15, -0.55, -0.45, x, black)
                }
                for (x in listOf(-0.57, 0.57)) box(0.03, 0.68, 1.04, 0.49, 0.57, x, chrome)
                box(0.6, 1.0, 1.04, 0.49, 0.57, 0.0, chrome)
                for (i in 0 until 10) {
                    val a = i * Math.PI / 5
                    val x = -0.3 + cos(a) * 0.14
                    box(0.03, 0.84 + sin(a) * 0.14, 0.89 + sin(a) * 0.14, 0.3, 0.33, x, black)
                }
                for (x in listOf(-0.66, 0.66)) {
                    box(0.012, 0.44, 0.47, -1.25, 1.25, x, chrome)
                    box(0.02, 0.52, 0.56, -0.2, -0.02, x, chrome)
                    for (z in listOf(-0.85, 0.85)) box(0.07, 0.5, 0.58, z - 0.32, z + 0.32, x, carLook.paint)
                }
                for (i in -3..3) box(0.02, 0.34, 0.44, 1.34, 1.37, i * 0.06, black)
                box(0.16, 0.25, 0.33, -1.42, -1.38, 0.0, Color4b(250, 250, 250, 255))
                for (x in listOf(-0.45, 0.45)) {
                    box(0.05, 0.18, 0.26, -1.5, -1.28, x, chrome)
                    box(0.04, 0.68, 0.86, -1.22, -1.14, x, carLook.paint)
                }
                box(0.66, 0.86, 0.91, -1.3, -1.08, 0.0, carLook.paint)
                for (x in listOf(-0.42, 0.42)) {
                    box(0.13, 0.42, 0.52, 1.3, 1.33, x, Color4b(255, 240, 160, 255))
                    box(0.13, 0.42, 0.52, -1.33, -1.3, x, Color4b(230, 40, 40, 255))
                }
                for (x in listOf(-0.69, 0.69)) {
                    for (z in listOf(-0.85, 0.85)) {
                        for ((radius, color) in listOf(0.25 to Color4b(12, 12, 14, 255), 0.11 to Color4b(190, 195, 205, 255))) {
                            val out = if (radius < 0.2) x * 1.01 else x
                            fun rim(i: Int) = ground(out, 0.25 + sin(i * Math.PI / 6) * radius,
                                z + cos(i * Math.PI / 6) * radius)
                            for (i in 0 until 12) face(ground(out, 0.25, z), rim(i), rim(i + 1), rim(i + 1), color)
                        }
                        val hub = x * 1.02
                        for (k in 0 until 5) {
                            val a = seconds() * 8 + k * Math.PI * 2 / 5
                            fun spoke(angle: Double, r: Double) =
                                ground(hub, 0.25 + sin(angle) * r, z + cos(angle) * r)
                            face(spoke(a, 0.02), spoke(a - 0.12, 0.18), spoke(a + 0.12, 0.18), spoke(a, 0.02),
                                Color4b(245, 248, 255, 255))
                        }
                    }
                }
            }
            if (carLook.effect) {
                drawCustomMesh(ClientRenderPipelines.CosmeticsGlow) { pose ->
                    val mesh = KittyMesh(this, pose, camera.position(), seconds(), true)
                    mesh.part(true, carLook) {
                        val corners = listOf(-0.75 to -1.4, 0.75 to -1.4, 0.75 to 1.4, -0.75 to 1.4, -0.75 to -1.4)
                        path(corners.map { (x, z) -> pos.add(right.scale(x)).add(forward.scale(z)).add(0.0, 0.08, 0.0) },
                            0.05, pale(255))
                    }
                }
            }
        }
    }
}
