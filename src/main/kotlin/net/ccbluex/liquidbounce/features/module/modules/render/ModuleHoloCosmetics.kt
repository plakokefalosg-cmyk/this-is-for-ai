package net.ccbluex.liquidbounce.features.module.modules.render

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import net.ccbluex.liquidbounce.config.types.list.Tagged
import net.ccbluex.liquidbounce.event.events.AttackEntityEvent
import net.ccbluex.liquidbounce.event.events.GameTickEvent
import net.ccbluex.liquidbounce.event.events.WorldChangeEvent
import net.ccbluex.liquidbounce.event.events.WorldRenderEvent
import net.ccbluex.liquidbounce.event.handler
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleCategories
import net.ccbluex.liquidbounce.render.drawLinesWithWidth
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.ccbluex.liquidbounce.render.engine.type.Vec3f
import net.ccbluex.liquidbounce.render.renderEnvironmentForWorld
import net.ccbluex.liquidbounce.utils.entity.interpolateCurrentPosition
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.phys.Vec3

/** Glowing outline cosmetics: wings, hats, auras, pets, kill effects and a storm platform. */
object ModuleHoloCosmetics : ClientModule("HoloCosmetics", ModuleCategories.LARP) {

    private val wings by enumChoice("Wings", Wings.ANGEL)
    private val hat by enumChoice("Hat", Hat.PYRAMID)
    private val aura by enumChoice("Aura", Aura.MONEY)
    private val pet by enumChoice("Pet", Pet.CUBE)
    private val killEffect by enumChoice("KillEffect", KillEffect.LIGHTNING)
    private val stormPlatform by boolean("StormPlatform", true)
    private val tint by color("Color", Color4b(190, 110, 255, 255))

    enum class Wings(override val tag: String) : Tagged { NONE("None"), ANGEL("Angel"), DEMON("Demon"), BUTTERFLY("Butterfly"), DRAGON("Dragon"), FAIRY("Fairy"), CRYSTAL("Crystal"), BLADE("Blade"), PHOENIX("Phoenix"), TECH("Tech"), BAT("Bat") }
    enum class Hat(override val tag: String) : Tagged { NONE("None"), CROWN("Crown"), HALO("Halo"), PYRAMID("Pyramid"), CUBE("Cube"), TOP_HAT("Top Hat"), WIZARD("Wizard"), DIAMOND("Diamond"), HORNS("Horns"), CAT_EARS("Cat Ears"), SANTA("Santa") }
    enum class Aura(override val tag: String) : Tagged { NONE("None"), MONEY("Money"), RINGS("Rings"), HELIX("Helix"), HEARTS("Hearts"), STARS("Stars"), CUBES("Cubes"), LIGHTNING("Lightning"), DIAMONDS("Diamonds"), BUBBLES("Bubbles"), PULSE("Pulse") }
    enum class Pet(override val tag: String) : Tagged { NONE("None"), CAT("Cat"), GHOST("Ghost"), CUBE("Cube"), PYRAMID("Pyramid"), ORB("Orb"), BIRD("Bird"), BUTTERFLY("Butterfly"), UFO("Ufo"), SLIME("Slime"), DRONE("Drone") }
    enum class KillEffect(override val tag: String) : Tagged { NONE("None"), SHOCKWAVE("Shockwave"), SPHERE("Sphere"), PILLAR("Pillar"), LIGHTNING("Lightning"), MONEY_RAIN("Money Rain"), HEARTS("Hearts"), STARS("Stars"), CUBES("Cubes"), SKULL("Skull"), TORNADO("Tornado") }

    private class Burst(val at: Vec3, val start: Long)

    private val bursts = ArrayList<Burst>()
    private val attacked = HashMap<LivingEntity, Long>()

    override fun onDisabled() {
        bursts.clear()
        attacked.clear()
    }

    @Suppress("unused")
    private val worldHandler = handler<WorldChangeEvent> { onDisabled() }

    @Suppress("unused")
    private val attackHandler = handler<AttackEntityEvent> { event ->
        (event.entity as? LivingEntity)?.let { attacked[it] = System.currentTimeMillis() }
    }

    @Suppress("unused")
    private val tickHandler = handler<GameTickEvent> {
        val now = System.currentTimeMillis()
        attacked.entries.removeIf { (entity, time) ->
            val dead = entity.isDeadOrDying
            if (dead) bursts.add(Burst(entity.position(), now))
            dead || now - time > 5000
        }
        bursts.removeIf { now - it.start > 1500 }
    }

    /** Collects coloured line pieces, then draws them twice: a soft halo and a sharp core. */
    private class Lines {
        val pieces = ArrayList<Triple<Vec3, Vec3, Color4b>>()

        fun path(color: Color4b, vararg points: Vec3) {
            for (i in 0 until points.size - 1) pieces.add(Triple(points[i], points[i + 1], color))
        }

        fun ring(c: Vec3, r: Double, color: Color4b, sides: Int = 32, turn: Double = 0.0) {
            val points = Array(sides + 1) { c.add(cos(it * 2 * PI / sides + turn) * r, 0.0, sin(it * 2 * PI / sides + turn) * r) }
            path(color, *points)
        }

        /** A prism or pyramid: two rings of corners joined by edges. */
        fun solid(c: Vec3, sides: Int, bottom: Double, top: Double, height: Double, color: Color4b, turn: Double = 0.0) {
            fun corner(i: Int, r: Double, y: Double) =
                c.add(cos(i * 2 * PI / sides + turn) * r, y, sin(i * 2 * PI / sides + turn) * r)
            ring(c, bottom, color, sides, turn)
            if (top > 0) ring(c.add(0.0, height, 0.0), top, color, sides, turn)
            for (i in 0 until sides) path(color, corner(i, bottom, 0.0), corner(i, top, height))
        }

        /** A flat drawing facing [side], from pairs of x and y. */
        fun flat(c: Vec3, side: Vec3, size: Double, color: Color4b, vararg xy: Double) {
            val points = Array(xy.size / 2) { c.add(side.scale(xy[it * 2] * size)).add(0.0, xy[it * 2 + 1] * size, 0.0) }
            path(color, *points)
        }

        fun heart(c: Vec3, side: Vec3, s: Double, color: Color4b) = flat(c, side, s, color,
            0.0, -1.0, -1.0, 0.1, -0.8, 0.7, -0.3, 0.7, 0.0, 0.3, 0.3, 0.7, 0.8, 0.7, 1.0, 0.1, 0.0, -1.0)

        fun star(c: Vec3, side: Vec3, s: Double, color: Color4b) {
            val xy = DoubleArray(22)
            for (i in 0..10) {
                val r = if (i % 2 == 0) 1.0 else 0.45
                xy[i * 2] = sin(i * PI / 5) * r
                xy[i * 2 + 1] = cos(i * PI / 5) * r
            }
            flat(c, side, s, color, *xy)
        }

        /** A banknote with a dollar sign. */
        fun money(c: Vec3, side: Vec3, s: Double, color: Color4b) {
            flat(c, side, s, color, -1.6, -0.9, 1.6, -0.9, 1.6, 0.9, -1.6, 0.9, -1.6, -0.9)
            flat(c, side, s, color, 0.4, 0.35, -0.35, 0.35, -0.35, 0.0, 0.35, 0.0, 0.35, -0.35, -0.4, -0.35)
            flat(c, side, s, color, 0.0, 0.62, 0.0, -0.62)
        }

        fun bolt(from: Vec3, to: Vec3, color: Color4b, seed: Long, jitter: Double) {
            val random = Random(seed)
            val points = Array(9) {
                val p = from.lerp(to, it / 8.0)
                if (it == 0 || it == 8) p else p.add((random.nextDouble() - 0.5) * jitter,
                    (random.nextDouble() - 0.5) * jitter * 0.2, (random.nextDouble() - 0.5) * jitter)
            }
            path(color, *points)
        }
    }

    @Suppress("unused")
    private val renderHandler = handler<WorldRenderEvent> { event ->
        val player = mc.player ?: return@handler
        val now = System.currentTimeMillis()
        val t = (now % 3_600_000) / 1000.0
        val feet = player.interpolateCurrentPosition(event.partialTicks).add(0.0, ModuleKittyEmotes.lift(), 0.0)
        val yaw = player.yBodyRot * PI / 180
        val side = Vec3(-cos(yaw), 0.0, -sin(yaw))
        val front = Vec3(-sin(yaw), 0.0, cos(yaw))
        val lines = Lines()

        // Your own cosmetics would block the view in first person
        if (!mc.options.cameraType.isFirstPerson) {
            lines.drawHat(feet.add(0.0, player.bbHeight + 0.12, 0.0), side, front, t)
            lines.drawWings(feet.add(0.0, player.bbHeight * 0.72, 0.0).subtract(front.scale(0.22)), side, front, t)
        }
        lines.drawAura(feet, side, t)
        lines.drawPet(feet.add(side.scale(0.95)).add(0.0, player.bbHeight * 0.75 + sin(t * 2.4) * 0.09, 0.0), side, front, t)
        if (stormPlatform) lines.drawStorm(feet.add(0.0, 0.03, 0.0), now)
        for (burst in bursts) lines.drawKill(burst.at, side, (now - burst.start) / 1500.0, burst.start)

        renderEnvironmentForWorld(event.matrixStack) {
            fun relative(p: Vec3): Vec3f {
                val r = p.subtract(camera.position())
                return Vec3f(r.x, r.y, r.z)
            }
            for ((a, b, color) in lines.pieces) {
                val from = relative(a)
                val to = relative(b)
                drawLinesWithWidth(color.alpha(color.a / 5).argb, 7f, from, to)
                drawLinesWithWidth(color.argb, 1.8f, from, to)
            }
        }
    }

    private fun Lines.drawStorm(c: Vec3, now: Long) {
        // A rounded square: each corner is a quarter circle
        val edge = Array(37) {
            val i = it % 36
            val corner = i / 9
            val angle = (corner + (i % 9) / 8.0) * PI / 2
            val x = if (corner == 0 || corner == 3) 0.7 else -0.7
            val z = if (corner < 2) 0.7 else -0.7
            c.add(x + cos(angle) * 0.45, 0.0, z + sin(angle) * 0.45)
        }
        path(tint, *edge)
        val random = Random(now / 130)
        for (i in 0 until 5) {
            val a = edge[random.nextInt(36)]
            val b = edge[random.nextInt(36)]
            bolt(a, b, Color4b(235, 235, 255, 220), random.nextLong(), 0.45)
            bolt(a.lerp(b, 0.5), edge[random.nextInt(36)], tint.alpha(170), random.nextLong(), 0.3)
        }
    }

    private fun Lines.drawWings(root: Vec3, side: Vec3, front: Vec3, t: Double) {
        // Outline as out, up pairs, starting and ending at the shoulder
        val outline = when (wings) {
            Wings.NONE -> return
            Wings.ANGEL -> doubleArrayOf(0.3, 0.5, 0.9, 0.8, 1.5, 0.6, 1.2, 0.35, 1.3, 0.1, 0.9, 0.05, 1.0, -0.25, 0.6, -0.2, 0.6, -0.55, 0.2, -0.3)
            Wings.DEMON -> doubleArrayOf(0.4, 0.7, 0.8, 0.45, 1.5, 0.75, 1.3, 0.1, 1.0, 0.25, 0.9, -0.3, 0.6, 0.0, 0.35, -0.45)
            Wings.BUTTERFLY -> doubleArrayOf(0.5, 0.75, 1.1, 0.8, 1.25, 0.4, 0.8, 0.05, 0.15, 0.0, 0.9, -0.15, 0.95, -0.55, 0.55, -0.75, 0.2, -0.4)
            Wings.DRAGON -> doubleArrayOf(0.5, 0.95, 1.9, 0.9, 1.5, 0.45, 1.75, -0.1, 1.2, 0.1, 1.2, -0.5, 0.75, -0.1, 0.5, -0.6, 0.3, -0.15)
            Wings.FAIRY -> doubleArrayOf(0.35, 0.65, 0.75, 0.9, 0.85, 0.65, 0.5, 0.2, 0.05, 0.0, 0.6, -0.2, 0.65, -0.55, 0.35, -0.55)
            Wings.CRYSTAL -> doubleArrayOf(0.5, 0.9, 0.55, 0.35, 1.4, 0.6, 0.85, 0.1, 1.45, -0.15, 0.65, -0.1, 0.8, -0.7, 0.25, -0.2)
            Wings.BLADE -> doubleArrayOf(1.7, 0.9, 0.4, 0.2, 1.7, 0.35, 0.4, 0.05, 1.5, -0.2, 0.3, -0.05, 1.2, -0.7)
            Wings.PHOENIX -> doubleArrayOf(0.4, 0.45, 0.8, 1.15, 0.95, 0.7, 1.35, 1.2, 1.3, 0.55, 1.8, 0.7, 1.35, 0.15, 1.5, -0.2, 0.9, -0.05, 0.9, -0.6, 0.3, -0.25)
            Wings.TECH -> doubleArrayOf(0.35, 0.45, 1.2, 0.45, 1.45, 0.25, 1.45, 0.05, 0.85, 0.05, 0.85, -0.15, 1.25, -0.15, 1.25, -0.35, 0.4, -0.35)
            Wings.BAT -> doubleArrayOf(0.6, 0.45, 1.6, 0.5, 1.35, 0.0, 1.05, 0.15, 0.85, -0.2, 0.6, 0.05, 0.35, -0.25)
        }
        val flap = 0.35 + sin(t * 3.2) * 0.28
        for (s in doubleArrayOf(-1.0, 1.0)) {
            fun at(x: Double, y: Double) =
                root.add(side.scale(s * (0.08 + x * cos(flap)))).subtract(front.scale(x * sin(flap))).add(0.0, y, 0.0)
            val points = Array(outline.size / 2 + 2) {
                if (it == 0 || it > outline.size / 2) at(0.0, 0.0) else at(outline[it * 2 - 2], outline[it * 2 - 1])
            }
            path(tint, *points)
            for (i in 2 until points.size - 1 step 2) path(tint.alpha(120), at(0.0, 0.0), points[i])
        }
    }

    private fun Lines.drawHat(c: Vec3, side: Vec3, front: Vec3, t: Double) {
        when (hat) {
            Hat.NONE -> Unit
            Hat.CROWN -> {
                ring(c, 0.3, tint, 10)
                val tips = Array(21) {
                    c.add(cos(it * PI / 10) * 0.3, if (it % 2 == 0) 0.14 else 0.34, sin(it * PI / 10) * 0.3)
                }
                path(tint, *tips)
            }
            Hat.HALO -> {
                ring(c.add(0.0, 0.2, 0.0), 0.34, tint)
                ring(c.add(0.0, 0.2, 0.0), 0.26, tint)
            }
            Hat.PYRAMID -> solid(c.add(0.0, 0.25 + sin(t * 2) * 0.05, 0.0), 4, 0.36, 0.0, 0.5, tint, t)
            Hat.CUBE -> solid(c.add(0.0, 0.2, 0.0), 4, 0.3, 0.3, 0.42, tint, t)
            Hat.TOP_HAT -> {
                ring(c, 0.42, tint)
                solid(c, 10, 0.25, 0.25, 0.42, tint)
            }
            Hat.WIZARD -> {
                ring(c, 0.5, tint)
                solid(c, 6, 0.3, 0.0, 0.75, tint, t * 0.5)
            }
            Hat.DIAMOND -> {
                val middle = c.add(0.0, 0.4, 0.0)
                solid(middle, 4, 0.22, 0.0, 0.3, tint, t * 2)
                solid(middle, 4, 0.22, 0.0, -0.3, tint, t * 2)
            }
            Hat.HORNS -> for (s in doubleArrayOf(-1.0, 1.0)) {
                flat(c, side.scale(s), 1.0, tint, 0.12, 0.0, 0.3, 0.1, 0.36, 0.36, 0.3, 0.22, 0.22, 0.14, 0.12, 0.0)
            }
            Hat.CAT_EARS -> for (s in doubleArrayOf(-1.0, 1.0)) {
                flat(c, side.scale(s), 1.0, tint, 0.06, -0.04, 0.24, 0.26, 0.28, -0.1, 0.06, -0.04)
            }
            Hat.SANTA -> {
                ring(c, 0.3, Color4b(255, 255, 255, 255))
                flat(c, side, 1.0, Color4b(255, 50, 60, 255), -0.3, 0.0, 0.05, 0.5, 0.4, 0.3, 0.2, 0.3, 0.3, 0.0)
                ring(c.add(side.scale(0.4)).add(0.0, 0.3, 0.0), 0.07, Color4b(255, 255, 255, 255), 8)
            }
        }
    }

    private fun Lines.drawAura(feet: Vec3, side: Vec3, t: Double) {
        if (aura == Aura.NONE) return
        val gold = Color4b(255, 205, 40, 255)
        when (aura) {
            Aura.NONE -> Unit
            Aura.RINGS -> {
                ring(feet.add(0.0, 1.0, 0.0), 2.4, gold, 64)
                ring(feet.add(0.0, 1.06, 0.0), 2.5, gold.alpha(130), 64)
            }
            Aura.HELIX -> for (strand in 0..1) {
                val points = Array(40) {
                    val a = it * 0.4 + t * 4 + strand * PI
                    feet.add(cos(a) * 0.7, it * 0.055, sin(a) * 0.7)
                }
                path(tint, *points)
            }
            Aura.LIGHTNING -> for (i in 0 until 4) {
                val a = i * PI / 2 + t
                bolt(feet.add(cos(a) * 0.8, 0.0, sin(a) * 0.8), feet.add(cos(a) * 0.4, 2.2, sin(a) * 0.4),
                    tint, (t * 10).toLong() * 7 + i, 0.4)
            }
            Aura.PULSE -> for (i in 0 until 3) {
                val p = (t * 0.7 + i / 3.0) % 1.0
                ring(feet.add(0.0, 0.1, 0.0), 0.3 + p * 2.2, tint.alpha(((1 - p) * 255).toInt()))
            }
            // Everything else streams out of you and fades away
            else -> for (i in 0 until 14) {
                val p = (t * 0.45 + i / 14.0) % 1.0
                val a = i * 2.4
                val at = feet.add(cos(a) * (0.2 + p * 1.6), 0.9 + sin(i * 1.7) * 0.5 + p * 0.8, sin(a) * (0.2 + p * 1.6))
                val fade = (sin(p * PI) * 255).toInt()
                when (aura) {
                    Aura.MONEY -> money(at, side, 0.09, Color4b(70, 255, 130, fade))
                    Aura.HEARTS -> heart(at, side, 0.11, Color4b(255, 80, 160, fade))
                    Aura.STARS -> star(at, side, 0.11, gold.alpha(fade))
                    Aura.CUBES -> solid(at, 4, 0.1, 0.1, 0.14, tint.alpha(fade), t + i)
                    Aura.DIAMONDS -> flat(at, side, 0.1, Color4b(90, 220, 255, fade), 0.0, 1.0, 0.7, 0.0, 0.0, -1.0, -0.7, 0.0, 0.0, 1.0)
                    else -> ring(at, 0.07, tint.alpha(fade), 8)
                }
            }
        }
    }

    private fun Lines.drawPet(c: Vec3, side: Vec3, front: Vec3, t: Double) {
        val flap = sin(t * 9) * 0.12
        when (pet) {
            Pet.NONE -> Unit
            Pet.CAT -> {
                flat(c, side, 0.22, tint, -1.0, 0.0, -0.9, 1.2, -0.35, 0.7, 0.35, 0.7, 0.9, 1.2, 1.0, 0.0, 0.6, -0.7, -0.6, -0.7, -1.0, 0.0)
                for (s in doubleArrayOf(-1.0, 1.0)) flat(c, side.scale(s), 0.22, tint, 0.25, 0.15, 0.55, 0.15)
            }
            Pet.GHOST -> flat(c, side, 0.2, Color4b(235, 240, 255, 230), -1.0, -1.0, -1.0, 0.4, -0.5, 1.1, 0.5, 1.1, 1.0, 0.4, 1.0, -1.0, 0.5, -0.6, 0.0, -1.0, -0.5, -0.6, -1.0, -1.0)
            Pet.CUBE -> {
                solid(c, 4, 0.22, 0.22, 0.3, tint, t)
                solid(c.add(0.0, 0.08, 0.0), 4, 0.1, 0.1, 0.14, tint, -t * 2)
            }
            Pet.PYRAMID -> solid(c, 4, 0.25, 0.0, 0.35, Color4b(255, 210, 60, 255), t)
            Pet.ORB -> {
                ring(c, 0.2, tint, 20)
                flat(c, side, 0.2, tint, 1.0, 0.0, 0.7, 0.7, 0.0, 1.0, -0.7, 0.7, -1.0, 0.0, -0.7, -0.7, 0.0, -1.0, 0.7, -0.7, 1.0, 0.0)
            }
            Pet.BIRD -> flat(c, side, 0.3, tint, -1.3, flap * 5, -0.6, 0.4, 0.0, 0.0, 0.6, 0.4, 1.3, flap * 5)
            Pet.BUTTERFLY -> for (s in doubleArrayOf(-1.0, 1.0)) {
                flat(c, side.scale(s * (0.6 + flap * 3)), 0.22, tint, 0.0, 0.0, 1.2, 1.0, 1.3, 0.2, 0.0, 0.0, 0.9, -0.8, 0.3, -0.8, 0.0, 0.0)
            }
            Pet.UFO -> {
                ring(c, 0.32, tint, 20)
                solid(c, 10, 0.18, 0.08, 0.14, Color4b(120, 255, 180, 255), t)
            }
            Pet.SLIME -> solid(c, 4, 0.24 + flap * 0.2, 0.2, 0.26 - flap * 0.3, Color4b(100, 255, 110, 255), PI / 4)
            Pet.DRONE -> {
                solid(c, 4, 0.14, 0.14, 0.1, tint, PI / 4)
                for (s in doubleArrayOf(-1.0, 1.0)) for (f in doubleArrayOf(-1.0, 1.0)) {
                    val rotor = c.add(side.scale(s * 0.28)).add(front.scale(f * 0.28)).add(0.0, 0.12, 0.0)
                    path(tint, c.add(0.0, 0.1, 0.0), rotor)
                    ring(rotor, 0.11, tint.alpha(160), 8, t * 20)
                }
            }
        }
    }

    private fun Lines.drawKill(at: Vec3, side: Vec3, p: Double, seed: Long) {
        if (p >= 1.0 || killEffect == KillEffect.NONE) return
        val color = tint.alpha(((1 - p) * 255).toInt())
        val middle = at.add(0.0, 1.0, 0.0)
        val white = Color4b(255, 255, 255, color.a)
        fun spread(i: Int) = middle.add(cos(i * 2.4) * p * 2.2, sin(i * 1.9) * p * 1.6, sin(i * 2.4) * p * 2.2)
        when (killEffect) {
            KillEffect.NONE -> Unit
            KillEffect.SHOCKWAVE -> {
                ring(at.add(0.0, 0.1, 0.0), p * 4, color, 48)
                ring(at.add(0.0, 0.1, 0.0), p * 3, color, 48)
            }
            KillEffect.SPHERE -> for (i in -3..3) {
                val a = i * PI / 8
                ring(middle.add(0.0, sin(a) * p * 2, 0.0), cos(a) * p * 2, color)
            }
            KillEffect.PILLAR -> solid(at, 8, 0.6 * (1 - p), 0.6 * (1 - p), 12.0, color, p * 4)
            KillEffect.LIGHTNING -> for (i in 0 until 3) {
                bolt(at.add(0.0, 14.0, 0.0), at, if (i == 0) white else color, seed + i + (p * 12).toLong(), 1.6)
            }
            KillEffect.MONEY_RAIN -> for (i in 0 until 16) {
                money(at.add(cos(i * 2.4) * 1.2, 3.5 - p * 3.5 + (i % 4) * 0.3, sin(i * 2.4) * 1.2), side, 0.1,
                    Color4b(70, 255, 130, color.a))
            }
            KillEffect.HEARTS -> for (i in 0 until 14) heart(spread(i), side, 0.18, color)
            KillEffect.STARS -> for (i in 0 until 14) star(spread(i), side, 0.18, color)
            KillEffect.CUBES -> for (i in 0 until 16) solid(spread(i), 4, 0.12, 0.12, 0.17, color, p * 9 + i)
            KillEffect.SKULL -> {
                val head = middle.add(0.0, p * 2, 0.0)
                flat(head, side, 0.5, white, -0.5, -1.0, -0.5, -0.5, -1.0, 0.0, -0.8, 0.8, 0.0, 1.1, 0.8, 0.8, 1.0, 0.0, 0.5, -0.5, 0.5, -1.0, -0.5, -1.0)
                for (s in doubleArrayOf(-1.0, 1.0)) flat(head, side.scale(s), 0.5, color, 0.2, 0.0, 0.45, 0.35, 0.7, 0.0, 0.45, -0.2, 0.2, 0.0)
            }
            KillEffect.TORNADO -> for (i in 0 until 12) {
                ring(at.add(sin(i + p * 20) * 0.15, i * 0.25 * p * 2, 0.0), 0.2 + i * 0.09, color, 16, i + p * 15)
            }
        }
    }
}
