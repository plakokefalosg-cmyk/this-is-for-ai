// Kitty Client addition (December 2026), GPL-3.0
package net.ccbluex.liquidbounce.features.module.modules.render

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import net.ccbluex.liquidbounce.config.types.group.ValueGroup
import net.ccbluex.liquidbounce.config.types.list.Tagged
import net.ccbluex.liquidbounce.render.addVertex
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.ccbluex.liquidbounce.render.setColor
import net.minecraft.world.phys.Vec3
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class KittyStyle(override val tag: String) : Tagged { REGULAR("Regular"), EFFECT("Effect") }

/** Colour and style choice for one cosmetic. */
class KittyLook(name: String, default: Color4b) : ValueGroup(name) {
    val paint by color("Color", default)
    private val style by enumChoice("Style", KittyStyle.EFFECT)
    val effect get() = style == KittyStyle.EFFECT
}

private val UP = Vec3(0.0, 1.0, 0.0)
private val LIGHT = Vec3(0.4, 0.8, 0.45)

/** Draws world positions. One pass draws Regular parts, the other adds the glowing Effect parts. */
class KittyMesh(
    private val buffer: VertexConsumer, private val pose: PoseStack.Pose, val eye: Vec3,
    val time: Double, private val glow: Boolean,
) {
    private var paint = Color4b(255, 255, 255, 255)
    private var count = 0

    fun part(enabled: Boolean, look: KittyLook, draw: KittyMesh.() -> Unit) {
        if (enabled && look.effect == glow) {
            paint = look.paint
            draw()
        }
    }

    private fun mix(c: Color4b, scale: Double, add: Int, alpha: Int) = Color4b(
        (c.r * scale + add).toInt().coerceIn(0, 255), (c.g * scale + add).toInt().coerceIn(0, 255),
        (c.b * scale + add).toInt().coerceIn(0, 255), alpha.coerceIn(0, 255))

    fun main(alpha: Int = 255) = mix(paint, 1.0, 0, alpha)
    fun dark(alpha: Int = 255) = mix(paint, 0.5, 0, alpha)
    fun pale(alpha: Int = 255) = mix(paint, 0.4, 150, alpha)

    fun vertex(p: Vec3, color: Color4b) {
        buffer.addVertex(pose, p.subtract(eye)).setColor(color)
    }

    fun quad(a: Vec3, b: Vec3, c: Vec3, d: Vec3, color: Color4b) {
        val shown = if (glow) {
            val pulse = 0.75 + 0.25 * sin(time * 4 + a.y * 9)
            mix(color, 1.0, 0, (color.a * 0.4 * pulse).toInt())
        } else {
            val light = abs(b.subtract(a).cross(d.subtract(a)).normalize().dot(LIGHT))
            mix(color, 0.65 + 0.35 * light, 0, color.a)
        }
        listOf(a, b, c, d).forEach { vertex(it, shown) }
    }

    fun tri(a: Vec3, b: Vec3, c: Vec3, color: Color4b) = quad(a, b, c, c, color)

    private fun strip(a: Vec3, b: Vec3, width: Double, color: Color4b) {
        val side = b.subtract(a).cross(eye.subtract(a)).normalize().scale(width)
        listOf(a.add(side), a.subtract(side), b.subtract(side), b.add(side)).forEach { vertex(it, color) }
    }

    fun line(a: Vec3, b: Vec3, width: Double, color: Color4b) {
        if (!glow) return strip(a, b, width, color)
        strip(a, b, width * 5, mix(color, 1.0, 0, color.a / 10))
        strip(a, b, width * 2.2, mix(color, 1.0, 0, color.a / 3))
        strip(a, b, width * 0.6, mix(color, 0.4, 160, color.a))
        if (count++ % 4 == 0) spark(a, count)
    }

    private fun spark(at: Vec3, seed: Int) {
        val phase = (time * 0.8 + seed * 0.37) % 1.0
        star(at.add(sin(seed * 7.0) * 0.12, phase * 0.3, cos(seed * 5.0) * 0.12), 0.025, pale(((1 - phase) * 220).toInt()))
    }

    fun star(center: Vec3, size: Double, color: Color4b) {
        val right = center.subtract(eye).cross(UP).normalize().scale(size)
        val thin = right.scale(0.18)
        val tall = UP.scale(size)
        listOf(center.add(tall), center.add(thin), center.subtract(tall), center.subtract(thin)).forEach { vertex(it, color) }
        listOf(center.add(right), center.add(UP.scale(size * 0.18)), center.subtract(right),
            center.subtract(UP.scale(size * 0.18))).forEach { vertex(it, color) }
    }

    fun path(points: List<Vec3>, width: Double, color: Color4b) = points.zipWithNext { a, b -> line(a, b, width, color) }

    /** Glowing edge, only for the Effect style. */
    fun outline(points: List<Vec3>) {
        if (glow) path(points, 0.008, main())
    }

    fun circle(center: Vec3, radius: Double, width: Double, color: Color4b) = path((0..24).map {
        center.add(cos(it * Math.PI / 12) * radius, 0.0, sin(it * Math.PI / 12) * radius)
    }, width, color)

    fun tube(points: List<Vec3>, from: Double, to: Double, first: Color4b, second: Color4b = first) {
        val rings = points.indices.map { i ->
            val along = points[minOf(i + 1, points.lastIndex)].subtract(points[maxOf(i - 1, 0)]).normalize()
            val u = along.cross(if (abs(along.y) > 0.9) Vec3(1.0, 0.0, 0.0) else UP).normalize()
            val v = along.cross(u)
            val radius = from + (to - from) * i / points.lastIndex
            (0..8).map { s -> points[i].add(u.scale(cos(s * Math.PI / 4) * radius)).add(v.scale(sin(s * Math.PI / 4) * radius)) }
        }
        for (i in 0 until points.lastIndex) {
            for (s in 0 until 8) {
                quad(rings[i][s], rings[i][s + 1], rings[i + 1][s + 1], rings[i + 1][s], if (i % 2 == 0) first else second)
            }
        }
        if (glow) path(points, from * 0.25, main())
    }

    fun ball(center: Vec3, radius: Double, color: Color4b, lowest: Int = -3) {
        fun at(i: Int, j: Int) = center.add(cos(i * Math.PI / 6) * cos(j * Math.PI / 6) * radius,
            sin(j * Math.PI / 6) * radius, sin(i * Math.PI / 6) * cos(j * Math.PI / 6) * radius)
        for (i in 0 until 12) for (j in lowest until 3) quad(at(i, j), at(i + 1, j), at(i + 1, j + 1), at(i, j + 1), color)
    }
}
