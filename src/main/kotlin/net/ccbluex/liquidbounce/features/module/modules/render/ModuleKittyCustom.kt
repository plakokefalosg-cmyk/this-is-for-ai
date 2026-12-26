package net.ccbluex.liquidbounce.features.module.modules.render

import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import net.ccbluex.liquidbounce.config.ConfigSystem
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
import net.ccbluex.liquidbounce.utils.item.isSword
import net.minecraft.util.Mth
import net.minecraft.world.phys.Vec3

/** Your own OBJ models (with an optional PNG of the same name) as a hat or a sword. */
object ModuleKittyCustom : ClientModule("KittyCustom", ModuleCategories.LARP) {

    private val folder = File(ConfigSystem.rootFolder, "custom").apply { mkdirs() }

    private val hatFile by text("HatFile", "hat.obj")
    private val hatSize by float("HatSize", 0.7F, 0.1F..3F)
    private val hatHeight by float("HatHeight", 0F, -1F..1F)
    private val swordFile by text("SwordFile", "sword.obj")
    private val swordSize by float("SwordSize", 0.5F, 0.1F..2F)
    private val swordTiltX by int("SwordRotateX", 0, -180..180)
    private val swordTiltY by int("SwordRotateY", 0, -180..180)
    private val swordTiltZ by int("SwordRotateZ", 25, -180..180)
    private val plainColor by color("ColorWithoutTexture", Color4b(255, 170, 90, 255))

    private class Face(val a: Vec3, val b: Vec3, val c: Vec3, val color: Color4b?)
    private class Model(val stamp: Long, val faces: List<Face>)

    private val cache = HashMap<String, Model>()
    private var checkedAt = 0L

    override fun onEnabled() = cache.clear()

    fun hidesSword() = running && File(folder, swordFile).isFile

    private fun model(name: String): Model? {
        val now = System.currentTimeMillis()
        // Reload edited files about once a second
        if (now - checkedAt > 1000) {
            checkedAt = now
            cache.entries.removeIf { (key, value) -> stamp(File(folder, key)) != value.stamp }
        }
        cache[name]?.let { return it }
        val file = File(folder, name)
        if (!file.isFile) return null
        val faces = runCatching { load(file) }.onFailure { logger.warn("Could not load $name", it) }
        return Model(stamp(file), faces.getOrDefault(emptyList())).also { cache[name] = it }
    }

    private fun stamp(file: File) = file.lastModified() + File(folder, file.nameWithoutExtension + ".png").lastModified()

    private fun load(file: File): List<Face> {
        val points = ArrayList<Vec3>()
        val uvs = ArrayList<Pair<Double, Double>>()
        val polygons = ArrayList<List<Pair<Int, Int>>>()
        file.forEachLine { line ->
            val parts = line.trim().split(Regex("\\s+"))
            when (parts[0]) {
                "v" -> points.add(Vec3(parts[1].toDouble(), parts[2].toDouble(), parts[3].toDouble()))
                "vt" -> uvs.add(parts[1].toDouble() to parts[2].toDouble())
                "f" -> polygons.add(parts.drop(1).map { corner ->
                    val ids = corner.split("/")
                    val v = ids[0].toInt()
                    val t = ids.getOrNull(1)?.toIntOrNull() ?: 0
                    (if (v < 0) points.size + v else v - 1) to (if (t < 0) uvs.size + t else t - 1)
                })
            }
        }
        if (points.isEmpty()) return emptyList()
        val low = Vec3(points.minOf { it.x }, points.minOf { it.y }, points.minOf { it.z })
        val high = Vec3(points.maxOf { it.x }, points.maxOf { it.y }, points.maxOf { it.z })
        val size = maxOf(high.x - low.x, high.y - low.y, high.z - low.z, 1e-6)
        val fitted = points.map { Vec3((it.x - (low.x + high.x) / 2) / size, (it.y - low.y) / size, (it.z - (low.z + high.z) / 2) / size) }
        val texture = File(folder, file.nameWithoutExtension + ".png").takeIf { it.isFile }?.let { ImageIO.read(it) }

        val triangles = polygons.flatMap { p -> (1 until p.size - 1).map { listOf(p[0], p[it], p[it + 1]) } }.take(4000)
        val detail = if (texture == null) 0 else if (triangles.size <= 200) 3 else if (triangles.size <= 800) 2 else 1
        val result = ArrayList<Face>()

        fun split(p: List<Vec3>, uv: List<Pair<Double, Double>>?, depth: Int) {
            if (depth > 0) {
                val mid = (0..2).map { p[it].lerp(p[(it + 1) % 3], 0.5) }
                val midUv = uv?.let { u ->
                    (0..2).map { (u[it].first + u[(it + 1) % 3].first) / 2 to (u[it].second + u[(it + 1) % 3].second) / 2 }
                }
                for (i in 0..2) {
                    val prev = (i + 2) % 3
                    split(listOf(p[i], mid[i], mid[prev]), midUv?.let { listOf(uv!![i], it[i], it[prev]) }, depth - 1)
                }
                split(mid, midUv, depth - 1)
                return
            }
            var color: Color4b? = null
            if (texture != null && uv != null) {
                val x = (Mth.frac(uv.sumOf { it.first } / 3) * texture.width).toInt().coerceIn(0, texture.width - 1)
                val y = (Mth.frac(1 - uv.sumOf { it.second } / 3) * texture.height).toInt().coerceIn(0, texture.height - 1)
                val argb = texture.getRGB(x, y)
                val alpha = argb ushr 24
                if (alpha < 16) return
                color = Color4b((argb shr 16) and 0xFF, (argb shr 8) and 0xFF, argb and 0xFF, alpha)
            }
            result.add(Face(p[0], p[1], p[2], color))
        }

        for (t in triangles) {
            val uv = if (t.all { it.second in uvs.indices }) t.map { uvs[it.second] } else null
            split(t.map { fitted[it.first] }, uv, detail)
        }
        return result
    }

    private fun shade(face: Face, a: Vec3, b: Vec3, c: Vec3): Color4b {
        val base = face.color ?: plainColor
        val light = 0.65 + 0.35 * abs(b.subtract(a).cross(c.subtract(a)).normalize().y)
        return Color4b((base.r * light).toInt(), (base.g * light).toInt(), (base.b * light).toInt(), base.a)
    }

    private fun turn(p: Vec3): Vec3 {
        val x = swordTiltX * Math.PI / 180
        val y = swordTiltY * Math.PI / 180
        val z = swordTiltZ * Math.PI / 180
        val a = Vec3(p.x, p.y * cos(x) - p.z * sin(x), p.y * sin(x) + p.z * cos(x))
        val b = Vec3(a.x * cos(y) + a.z * sin(y), a.y, a.z * cos(y) - a.x * sin(y))
        return Vec3(b.x * cos(z) - b.y * sin(z), b.x * sin(z) + b.y * cos(z), b.z)
    }

    @Suppress("unused")
    private val renderHandler = handler<WorldRenderEvent> { event ->
        val player = mc.player ?: return@handler
        val firstPerson = mc.options.cameraType.isFirstPerson
        val model = if (!firstPerson) model(hatFile) else if (player.mainHandItem.isSword) model(swordFile) else null
        if (model == null || model.faces.isEmpty()) return@handler

        renderEnvironmentForWorld(event.matrixStack) {
            if (firstPerson) {
                val look = player.getViewVector(event.partialTicks)
                val right = look.cross(Vec3(0.0, 1.0, 0.0)).normalize()
                val up = right.cross(look).normalize()
                val swing = sin(player.getAttackAnim(event.partialTicks) * Math.PI)
                val anchor = look.scale(0.7 + swing * 0.2).add(right.scale(0.36 - swing * 0.25)).add(up.scale(-0.35))
                fun place(p: Vec3): Vec3 {
                    val r = turn(p).scale(swordSize.toDouble())
                    val y = r.y * cos(swing * 1.3) - r.z * sin(swing * 1.3)
                    val z = r.y * sin(swing * 1.3) + r.z * cos(swing * 1.3)
                    return anchor.add(right.scale(r.x)).add(up.scale(y)).add(look.scale(z))
                }
                val placed = model.faces.map { face -> face to listOf(place(face.a), place(face.b), place(face.c)) }
                    .sortedByDescending { (_, p) -> p[0].add(p[1]).add(p[2]).dot(look) }
                drawCustomMesh(ClientRenderPipelines.Quads) { pose ->
                    for ((face, p) in placed) {
                        val color = shade(face, p[0], p[1], p[2])
                        listOf(p[0], p[1], p[2], p[2]).forEach { addVertex(pose, it).setColor(color) }
                    }
                }
            } else {
                val eye = camera.position()
                val yaw = Mth.rotLerp(event.partialTicks, player.yHeadRotO, player.yHeadRot) * Mth.DEG_TO_RAD
                val right = Vec3(-cos(yaw).toDouble(), 0.0, -sin(yaw).toDouble())
                val front = Vec3(-sin(yaw).toDouble(), 0.0, cos(yaw).toDouble())
                val base = player.interpolateCurrentPosition(event.partialTicks)
                    .add(0.0, player.bbHeight.toDouble() + hatHeight + ModuleKittyEmotes.lift(), 0.0)
                fun place(p: Vec3) = base.add(right.scale(p.x * hatSize)).add(0.0, p.y * hatSize, 0.0)
                    .add(front.scale(p.z * hatSize))
                drawCustomMesh(ClientRenderPipelines.Cosmetics) { pose ->
                    for (face in model.faces) {
                        val a = place(face.a)
                        val b = place(face.b)
                        val c = place(face.c)
                        val color = shade(face, a, b, c)
                        listOf(a, b, c, c).forEach { addVertex(pose, it.subtract(eye)).setColor(color) }
                    }
                }
            }
        }
    }
}
