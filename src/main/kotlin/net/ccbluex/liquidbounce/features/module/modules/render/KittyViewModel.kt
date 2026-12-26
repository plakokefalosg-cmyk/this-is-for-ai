package net.ccbluex.liquidbounce.features.module.modules.render

import java.io.DataInputStream
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import net.ccbluex.liquidbounce.render.ClientRenderPipelines
import net.ccbluex.liquidbounce.render.WorldRenderEnvironment
import net.ccbluex.liquidbounce.render.addVertex
import net.ccbluex.liquidbounce.render.drawCustomMesh
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.ccbluex.liquidbounce.render.setColor
import net.minecraft.world.phys.Vec3

class Tri(val a: Vec3, val b: Vec3, val c: Vec3, val color: Color4b)

/** Loads the converted .kmesh models bundled with the client. */
object KittyModels {
    private val cache = HashMap<String, List<Tri>>()

    fun load(name: String): List<Tri> = cache.getOrPut(name) {
        val stream = KittyModels::class.java.getResourceAsStream("/resources/liquidbounce/kitty/$name.kmesh")
            ?: return@getOrPut emptyList()
        DataInputStream(stream.buffered()).use { input ->
            List(input.readInt()) {
                val p = DoubleArray(9) { input.readShort() / 8000.0 }
                val color = Color4b(input.readUnsignedByte(), input.readUnsignedByte(),
                    input.readUnsignedByte(), input.readUnsignedByte())
                Tri(Vec3(p[0], p[1], p[2]), Vec3(p[3], p[4], p[5]), Vec3(p[6], p[7], p[8]), color)
            }
        }
    }
}

/** First person geometry in view space: x is right, y is up, z is forward. */
class KittyViewModel {
    private val triangles = ArrayList<Tri>()

    fun add(a: Vec3, b: Vec3, c: Vec3, color: Color4b) {
        val normal = b.subtract(a).cross(c.subtract(a)).normalize()
        val light = 0.6 + 0.4 * abs(normal.x * 0.3 + normal.y * 0.7 - normal.z * 0.65).coerceAtMost(1.0)
        triangles.add(Tri(a, b, c, Color4b((color.r * light).toInt(), (color.g * light).toInt(),
            (color.b * light).toInt(), color.a)))
    }

    /** A square limb from one point to another, like a Minecraft arm. */
    fun limb(from: Vec3, to: Vec3, startWidth: Double, endWidth: Double, color: Color4b) {
        val axis = to.subtract(from).normalize()
        var side = axis.cross(Vec3(0.0, 0.0, 1.0))
        if (side.lengthSqr() < 1e-4) side = Vec3(1.0, 0.0, 0.0)
        side = side.normalize()
        val other = axis.cross(side).normalize()
        fun ring(center: Vec3, w: Double) = listOf(
            center.add(side.scale(w)).add(other.scale(w)), center.add(side.scale(-w)).add(other.scale(w)),
            center.add(side.scale(-w)).add(other.scale(-w)), center.add(side.scale(w)).add(other.scale(-w)))
        val a = ring(from, startWidth)
        val b = ring(to, endWidth)
        for (i in 0 until 4) {
            val j = (i + 1) % 4
            add(a[i], a[j], b[j], color)
            add(a[i], b[j], b[i], color)
        }
        add(b[0], b[1], b[2], color)
        add(b[0], b[2], b[3], color)
    }

    /** Forearm, palm, four curled fingers and a thumb wrapped around [grip] along [axis]. */
    fun hand(elbow: Vec3, grip: Vec3, axis: Vec3, mirror: Double, skin: Color4b, sleeve: Color4b) {
        val wrist = grip.add(elbow.subtract(grip).normalize().scale(0.09))
        limb(elbow, elbow.lerp(wrist, 0.6), 0.085, 0.065, sleeve)
        limb(elbow.lerp(wrist, 0.6), wrist, 0.055, 0.047, skin)
        limb(wrist, grip.add(0.045 * mirror, -0.015, 0.02), 0.048, 0.04, skin)
        val along = axis.normalize()
        var out = along.cross(Vec3(0.0, 0.0, 1.0)).normalize()
        if (out.x * mirror < 0) out = out.scale(-1.0)
        val near = Vec3(0.0, 0.0, -1.0)
        for (i in 0 until 4) {
            val base = grip.add(along.scale(-0.06 + i * 0.036))
            fun at(angle: Double) = base.add(out.scale(cos(angle) * 0.042)).add(near.scale(sin(angle) * 0.042))
            limb(at(0.2), at(1.5), 0.017, 0.016, skin)
            limb(at(1.5), at(2.9), 0.016, 0.014, skin)
        }
        limb(wrist, grip.add(along.scale(0.07)).add(near.scale(0.045)), 0.024, 0.017, skin)
    }

    fun draw(env: WorldRenderEnvironment, look: Vec3) = with(env) {
        val right = look.cross(Vec3(0.0, 1.0, 0.0)).normalize()
        val up = right.cross(look).normalize()
        fun world(p: Vec3) = right.scale(p.x).add(up.scale(p.y)).add(look.scale(p.z))
        // Far triangles first, so near ones paint over them
        val sorted = triangles.sortedByDescending { it.a.lengthSqr() + it.b.lengthSqr() + it.c.lengthSqr() }
        drawCustomMesh(ClientRenderPipelines.Quads) { pose ->
            for (t in sorted) {
                val c = world(t.c)
                listOf(world(t.a), world(t.b), c, c).forEach { addVertex(pose, it).setColor(t.color) }
            }
        }
    }
}
