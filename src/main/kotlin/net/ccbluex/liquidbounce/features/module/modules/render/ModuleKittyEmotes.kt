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

    /** How far your model is raised so it sits on the roof of the bouncing car. */
    fun lift(): Double {
        if (!running || emote != Emote.BOUNCE) return 0.0
        val beat = sin(seconds() * 6)
        val bounce = max(0.0, -beat) * 0.22 + (max(0.0, beat) - max(0.0, -beat)) * 0.22 * 0.41
        return 1.59 - 0.6 + bounce
    }

    /** Called by the humanoid model mixin for your own player. */
    fun pose(head: ModelPart, body: ModelPart, rightArm: ModelPart, leftArm: ModelPart, rightLeg: ModelPart, leftLeg: ModelPart) {
        if (!running) return
        val beat = sin(seconds() * 6).toFloat()
        when (emote) {
            Emote.BOUNCE -> {
                rightArm.xRot = -2.6f + beat * 0.3f
                leftArm.xRot = -2.6f - beat * 0.3f
                head.xRot = max(0f, beat) * 0.3f
                rightLeg.xRot = -1.45f
                leftLeg.xRot = -1.45f
                rightLeg.yRot = 0.3f
                leftLeg.yRot = -0.3f
                // Model units: 16 per block, negative is up
                val raise = (lift() * 16 / 0.9375).toFloat()
                listOf(head, body, rightArm, leftArm, rightLeg, leftLeg).forEach { it.y -= raise }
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
                for (t in KittyModels.load("car")) {
                    // The body bounces on its springs while the tyres stay on the ground
                    fun at(p: Vec3) = ground(p.x,
                        p.y + (rear + (front - rear) * ((p.z + 2.25) / 4.5)) * (p.y / 0.6).coerceIn(0.0, 1.0), p.z)
                    val c = at(t.c)
                    listOf(at(t.a), at(t.b), c, c).forEach { addVertex(pose, it).setColor(t.color) }
                }
            }
            if (carLook.effect) {
                drawCustomMesh(ClientRenderPipelines.CosmeticsGlow) { pose ->
                    val mesh = KittyMesh(this, pose, camera.position(), seconds(), true)
                    mesh.part(true, carLook) {
                        val corners = listOf(-1.1 to -2.4, 1.1 to -2.4, 1.1 to 2.4, -1.1 to 2.4, -1.1 to -2.4)
                        path(corners.map { (x, z) -> pos.add(right.scale(x)).add(forward.scale(z)).add(0.0, 0.08, 0.0) },
                            0.05, pale(255))
                    }
                }
            }
        }
    }
}
