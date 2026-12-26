// Kitty Client addition (December 2026), GPL-3.0
package net.ccbluex.liquidbounce.features.module.modules.render

import net.ccbluex.liquidbounce.config.types.list.Tagged
import net.ccbluex.liquidbounce.event.events.GameTickEvent
import net.ccbluex.liquidbounce.event.events.WorldChangeEvent
import net.ccbluex.liquidbounce.event.events.WorldRenderEvent
import net.ccbluex.liquidbounce.event.handler
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleCategories
import net.ccbluex.liquidbounce.render.ClientRenderPipelines
import net.ccbluex.liquidbounce.render.drawCustomMesh
import net.ccbluex.liquidbounce.render.engine.type.Color4b
import net.ccbluex.liquidbounce.render.renderEnvironmentForWorld
import net.ccbluex.liquidbounce.utils.entity.interpolateCurrentPosition
import net.minecraft.util.Mth
import net.minecraft.world.phys.Vec3
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Client-side cosmetics built from plain geometry. Only you can see them. */
object ModuleKittyCosmetics : ClientModule("KittyCosmetics", ModuleCategories.RENDER) {

    private val wings by boolean("Wings", true)
    private val crown by boolean("Crown", true)
    private val jellyfish by boolean("Jellyfish", true)
    private val trail by boolean("Trail", true)
    private val aurora by boolean("Aurora", true)
    private val stars by boolean("Stars", true)
    private val wingStyle by enumChoice("WingStyle", WingStyle.BAT)
    private val ears by boolean("CatEars", true)
    private val tail by boolean("CatTail", true)
    private val halo by boolean("Halo", false)
    private val horns by boolean("Horns", false)
    private val topHat by boolean("TopHat", false)
    private val cape by boolean("Cape", false)
    private val orbs by boolean("Orbs", false)
    private val groundRing by boolean("GroundRing", false)
    private val pet by boolean("KittyPet", false)
    private val petType by enumChoice("PetType", PetType.CAT)
    private val wizardHat by boolean("WizardHat", false)
    private val santaHat by boolean("SantaHat", false)

    enum class PetType(override val tag: String, val ticker: String = "") : Tagged {
        CAT("Cat"), PUPPY("Puppy"), BUNNY("Bunny"), GHOST("Ghost"), PUMPKIN("Pumpkin"),
        BTC("BTC Coin", "BTC"), ETH("ETH Coin", "ETH"), LTC("LTC Coin", "LTC"), SOL("SOL Coin", "SOL")
    }

    enum class WingStyle(override val tag: String) : Tagged { BAT("Bat"), FEATHER("Feather"), LIGHTNING("Lightning") }

    private val wingsLook = tree(KittyLook("WingsStyle", Color4b(70, 200, 255, 255)))
    private val crownLook = tree(KittyLook("CrownStyle", Color4b(255, 200, 40, 255)))
    private val jellyLook = tree(KittyLook("JellyStyle", Color4b(90, 180, 255, 255)))
    private val trailLook = tree(KittyLook("TrailStyle", Color4b(80, 255, 210, 255)))
    private val auroraLook = tree(KittyLook("AuroraStyle", Color4b(90, 230, 200, 255)))
    private val starsLook = tree(KittyLook("StarsStyle", Color4b(190, 230, 255, 255)))
    private val earsLook = tree(KittyLook("EarsStyle", Color4b(235, 140, 50, 255)))
    private val tailLook = tree(KittyLook("TailStyle", Color4b(235, 140, 50, 255)))
    private val haloLook = tree(KittyLook("HaloStyle", Color4b(255, 230, 120, 255)))
    private val hornsLook = tree(KittyLook("HornsStyle", Color4b(190, 30, 50, 255)))
    private val hatLook = tree(KittyLook("HatStyle", Color4b(60, 50, 70, 255)))
    private val capeLook = tree(KittyLook("CapeStyle", Color4b(170, 70, 255, 255)))
    private val orbsLook = tree(KittyLook("OrbsStyle", Color4b(255, 110, 200, 255)))
    private val ringLook = tree(KittyLook("RingStyle", Color4b(150, 110, 255, 255)))

    private val petLook = tree(KittyLook("PetStyle", Color4b(235, 140, 50, 255)))

    private val wizardLook = tree(KittyLook("WizardStyle", Color4b(110, 60, 210, 255)))
    private val santaLook = tree(KittyLook("SantaStyle", Color4b(200, 30, 40, 255)))

    private val extraHat by enumChoice("MoreHats", ExtraHat.NONE)
    private val extraHatLook = tree(KittyLook("MoreHatsStyle", Color4b(150, 90, 50, 255)))

    enum class ExtraHat(override val tag: String) : Tagged {
        NONE("None"),
        COWBOY("Cowboy"),
        FEDORA("Fedora"),
        SOMBRERO("Sombrero"),
        STRAW("Straw"),
        PARTY("Party"),
        CHEF("Chef"),
        GRADUATION("Graduation"),
        FEZ("Fez"),
        BEANIE("Beanie"),
        CAT_BEANIE("Cat Beanie"),
        BUCKET("Bucket"),
        MUSHROOM("Mushroom"),
        FROG("Frog"),
        UFO("Ufo"),
        PIRATE("Pirate"),
        VIKING("Viking"),
        PROPELLER("Propeller"),
        TRAFFIC_CONE("Traffic Cone"),
        CAKE("Cake"),
        SAILOR("Sailor"),
        HEADPHONES("Headphones"),
        FLOWER_CROWN("Flower Crown"),
        BOW("Bow")
    }

    private val points = ArrayDeque<Pair<Vec3, Long>>()

    override fun onDisabled() = points.clear()

    @Suppress("unused")
    private val worldHandler = handler<WorldChangeEvent> { points.clear() }

    @Suppress("unused")
    private val tickHandler = handler<GameTickEvent> {
        val player = mc.player ?: return@handler
        val now = System.currentTimeMillis()
        points.addLast(player.position().add(0.0, 0.8, 0.0) to now)
        while (points.isNotEmpty() && now - points.first().second > 1000) points.removeFirst()
    }

    @Suppress("unused")
    private val renderHandler = handler<WorldRenderEvent> { event ->
        val player = mc.player ?: return@handler
        val pos = player.interpolateCurrentPosition(event.partialTicks).add(0.0, ModuleKittyEmotes.lift(), 0.0)
        val yaw = Mth.rotLerp(event.partialTicks, player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD
        val back = Vec3(sin(yaw).toDouble(), 0.0, -cos(yaw).toDouble())
        val right = Vec3(-cos(yaw).toDouble(), 0.0, -sin(yaw).toDouble())
        val time = (System.currentTimeMillis() % 3_600_000) / 1000.0
        val thirdPerson = !mc.options.cameraType.isFirstPerson

        val head = pos.add(0.0, player.bbHeight.toDouble(), 0.0)
        val headYaw = Mth.rotLerp(event.partialTicks, player.yHeadRotO, player.yHeadRot) * Mth.DEG_TO_RAD
        val side = Vec3(-cos(headYaw).toDouble(), 0.0, -sin(headYaw).toDouble())
        val shoulders = pos.add(back.scale(0.18)).add(0.0, player.bbHeight * 0.74, 0.0)

        renderEnvironmentForWorld(event.matrixStack) {
            val eye = camera.position()
            for (glow in listOf(false, true)) {
                val pipeline = if (glow) ClientRenderPipelines.CosmeticsGlow else ClientRenderPipelines.Cosmetics
                drawCustomMesh(pipeline) { pose ->
                    val mesh = KittyMesh(this, pose, eye, time, glow)
                    mesh.part(aurora, auroraLook) { aurora() }
                    mesh.part(stars, starsLook) { stars(pos) }
                    mesh.part(jellyfish, jellyLook) { jellyfish(pos) }
                    mesh.part(orbs, orbsLook) { orbs(pos) }
                    mesh.part(groundRing, ringLook) { groundRing(pos) }
                    if (thirdPerson) {
                        mesh.part(trail, trailLook) { trail() }
                        mesh.part(wings, wingsLook) { wings(shoulders, right, back) }
                        mesh.part(cape, capeLook) { cape(shoulders.add(0.0, 0.05, 0.0), right, back) }
                        mesh.part(tail, tailLook) { tail(pos.add(back.scale(0.14)).add(0.0, player.bbHeight * 0.4, 0.0), right, back) }
                        mesh.part(ears, earsLook) { ears(head, side) }
                        mesh.part(horns, hornsLook) { horns(head, side) }
                        mesh.part(crown, crownLook) { crown(head.add(0.0, 0.08, 0.0)) }
                        mesh.part(halo, haloLook) { halo(head.add(0.0, 0.34, 0.0)) }
                        mesh.part(topHat, hatLook) { topHat(head) }
                        mesh.part(wizardHat, wizardLook) { wizard(head) }
                        mesh.part(santaHat, santaLook) { santa(head, side) }
                        mesh.part(extraHat != ExtraHat.NONE, extraHatLook) { extraHat(head, side) }
                        mesh.part(pet, petLook) {
                            val hover = 1.1 + sin(time * 2.0) * 0.08
                            val spot = pos.add(right.scale(0.75)).add(0.0, hover, 0.0)
                            when (petType) {
                                PetType.CAT -> kittyPet(spot, right, back)
                                PetType.PUPPY, PetType.BUNNY -> animalPet(spot, right, back, petType == PetType.BUNNY)
                                PetType.GHOST -> ghostPet(spot, right, back)
                                PetType.PUMPKIN -> pumpkinPet(spot, right, back)
                                else -> coinPet(spot, petType.ticker)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun round(center: Vec3, i: Double, segments: Int, radius: Double, y: Double) =
        center.add(cos(i * 2 * Math.PI / segments) * radius, y, sin(i * 2 * Math.PI / segments) * radius)

    /** Spins a side profile of (radius, height) pairs around the head. */
    private fun KittyMesh.lathe(center: Vec3, color: Color4b, vararg rings: Pair<Double, Double>) {
        for (k in 0 until rings.size - 1) {
            val (r0, y0) = rings[k]
            val (r1, y1) = rings[k + 1]
            for (i in 0 until 20) {
                val n = i.toDouble()
                quad(round(center, n, 20, r0, y0), round(center, n + 1, 20, r0, y0),
                    round(center, n + 1, 20, r1, y1), round(center, n, 20, r1, y1), color)
            }
        }
    }

    private fun KittyMesh.extraHat(head: Vec3, side: Vec3) {
        val front = Vec3(0.0, 1.0, 0.0).cross(side)
        val white = Color4b(245, 245, 250, 255)
        val black = Color4b(25, 22, 30, 255)
        val gold = Color4b(255, 205, 60, 255)
        fun at(x: Double, y: Double, z: Double = 0.0) = head.add(side.scale(x)).add(front.scale(z)).add(0.0, y, 0.0)
        fun cap(color: Color4b) = lathe(head, color, 0.29 to 0.0, 0.28 to 0.13, 0.2 to 0.23, 0.01 to 0.28)
        fun band(radius: Double, y: Double, color: Color4b) = lathe(head, color, radius to y, radius to y + 0.06)

        when (extraHat) {
            ExtraHat.NONE -> Unit
            ExtraHat.COWBOY -> {
                lathe(head, main(), 0.52 to 0.1, 0.42 to 0.01, 0.26 to 0.02, 0.23 to 0.28, 0.14 to 0.31, 0.01 to 0.25)
                band(0.262, 0.04, black)
            }
            ExtraHat.FEDORA -> {
                lathe(head, main(), 0.42 to 0.0, 0.27 to 0.02, 0.23 to 0.25, 0.01 to 0.22)
                band(0.272, 0.04, black)
            }
            ExtraHat.SOMBRERO -> {
                lathe(head, main(), 0.8 to 0.12, 0.66 to -0.01, 0.25 to 0.02, 0.16 to 0.34, 0.01 to 0.4)
                circle(at(0.0, 0.12), 0.8, 0.018, Color4b(220, 40, 60, 255))
                band(0.245, 0.06, gold)
            }
            ExtraHat.STRAW -> {
                lathe(head, Color4b(225, 190, 110, 255), 0.55 to 0.0, 0.26 to 0.03, 0.25 to 0.18, 0.01 to 0.2)
                band(0.262, 0.05, main())
            }
            ExtraHat.PARTY -> {
                lathe(head, main(), 0.21 to 0.0, 0.14 to 0.18)
                lathe(head, gold, 0.14 to 0.18, 0.08 to 0.34)
                lathe(head, main(), 0.08 to 0.34, 0.01 to 0.5)
                ball(at(0.0, 0.54), 0.06, white)
            }
            ExtraHat.CHEF -> lathe(head, white, 0.25 to 0.0, 0.25 to 0.22, 0.36 to 0.34, 0.3 to 0.48, 0.01 to 0.52)
            ExtraHat.GRADUATION -> {
                lathe(head, black, 0.28 to 0.0, 0.26 to 0.13, 0.01 to 0.14)
                quad(at(0.0, 0.15, 0.48), at(0.48, 0.15), at(0.0, 0.15, -0.48), at(-0.48, 0.15), black)
                path(listOf(at(0.0, 0.17), at(0.32, 0.17, 0.1), at(0.34, -0.05, 0.1)), 0.012, gold)
                ball(at(0.34, -0.07, 0.1), 0.04, gold)
            }
            ExtraHat.FEZ -> {
                lathe(head, Color4b(170, 25, 35, 255), 0.24 to 0.0, 0.18 to 0.3, 0.01 to 0.31)
                path(listOf(at(0.0, 0.32), at(0.2, 0.3), at(0.24, 0.08)), 0.012, black)
            }
            ExtraHat.BEANIE -> {
                cap(main())
                band(0.3, 0.0, dark())
                ball(at(0.0, 0.33), 0.08, white)
            }
            ExtraHat.CAT_BEANIE -> {
                cap(main())
                band(0.3, 0.0, dark())
                for (s in listOf(-1.0, 1.0)) {
                    tri(at(s * 0.06, 0.24, 0.02), at(s * 0.27, 0.14, 0.02), at(s * 0.25, 0.42), dark())
                    tri(at(s * 0.1, 0.24, 0.05), at(s * 0.23, 0.18, 0.05), at(s * 0.23, 0.36, 0.02), Color4b(255, 150, 190, 255))
                }
            }
            ExtraHat.BUCKET -> lathe(head, main(), 0.43 to -0.03, 0.28 to 0.08, 0.23 to 0.27, 0.01 to 0.28)
            ExtraHat.MUSHROOM -> {
                lathe(head, Color4b(215, 40, 45, 255), 0.2 to 0.0, 0.56 to 0.05, 0.45 to 0.26, 0.25 to 0.38, 0.01 to 0.42)
                for (i in 0 until 6) ball(round(head, i.toDouble(), 6, 0.4, 0.27), 0.065, white)
                ball(at(0.0, 0.42), 0.08, white)
            }
            ExtraHat.FROG -> {
                val green = Color4b(90, 180, 70, 255)
                cap(green)
                for (s in listOf(-1.0, 1.0)) {
                    ball(at(s * 0.15, 0.27, 0.08), 0.1, green)
                    ball(at(s * 0.15, 0.29, 0.16), 0.05, white)
                    ball(at(s * 0.15, 0.29, 0.21), 0.022, black)
                }
            }
            ExtraHat.UFO -> {
                val lift = 0.05 * sin(time * 3)
                lathe(head, Color4b(150, 160, 180, 255), 0.01 to 0.3 + lift, 0.45 to 0.38 + lift, 0.18 to 0.46 + lift)
                lathe(head, Color4b(120, 255, 180, 190), 0.18 to 0.46 + lift, 0.13 to 0.56 + lift, 0.01 to 0.61 + lift)
                for (i in 0 until 8) ball(round(head, i + time * 2, 8, 0.42, 0.37 + lift), 0.03, if (i % 2 == 0) gold else main())
            }
            ExtraHat.PIRATE -> {
                lathe(head, black, 0.3 to 0.0, 0.27 to 0.2, 0.01 to 0.29)
                for (z in listOf(-0.27, 0.27)) tri(at(-0.5, 0.04, z), at(0.5, 0.04, z), at(0.0, 0.34, z), black)
                ball(at(0.0, 0.16, 0.29), 0.055, white)
                line(at(-0.09, 0.09, 0.29), at(0.09, 0.14, 0.29), 0.012, white)
                line(at(-0.09, 0.14, 0.29), at(0.09, 0.09, 0.29), 0.012, white)
            }
            ExtraHat.VIKING -> {
                lathe(head, Color4b(140, 145, 155, 255), 0.29 to 0.0, 0.25 to 0.19, 0.01 to 0.3)
                band(0.3, 0.0, gold)
                for (s in listOf(-1.0, 1.0)) {
                    tube(listOf(at(s * 0.26, 0.1), at(s * 0.43, 0.14), at(s * 0.5, 0.27), at(s * 0.47, 0.42)), 0.07, 0.005, white)
                }
            }
            ExtraHat.PROPELLER -> {
                cap(main())
                line(at(0.0, 0.28), at(0.0, 0.4), 0.018, black)
                for (i in 0 until 3) {
                    val base = i * 3.0 + time * 9
                    tri(at(0.0, 0.4), round(head, base, 9, 0.34, 0.39), round(head, base + 0.6, 9, 0.34, 0.42), gold)
                }
            }
            ExtraHat.TRAFFIC_CONE -> {
                val orange = Color4b(245, 110, 20, 255)
                lathe(head, orange, 0.34 to 0.0, 0.34 to 0.04, 0.22 to 0.04, 0.15 to 0.22)
                lathe(head, white, 0.15 to 0.22, 0.1 to 0.36)
                lathe(head, orange, 0.1 to 0.36, 0.03 to 0.55, 0.01 to 0.56)
            }
            ExtraHat.CAKE -> {
                lathe(head, Color4b(245, 200, 160, 255), 0.3 to 0.0, 0.3 to 0.17)
                lathe(head, Color4b(255, 130, 175, 255), 0.31 to 0.15, 0.31 to 0.21, 0.01 to 0.22)
                for (i in 0 until 5) {
                    val foot = round(head, i.toDouble(), 5, 0.18, 0.22)
                    line(foot, foot.add(0.0, 0.11, 0.0), 0.014, white)
                    ball(foot.add(0.0, 0.14 + 0.01 * sin(time * 12 + i), 0.0), 0.022, gold)
                }
            }
            ExtraHat.SAILOR -> {
                lathe(head, white, 0.25 to 0.0, 0.33 to 0.14, 0.01 to 0.18)
                band(0.27, 0.02, Color4b(30, 60, 150, 255))
            }
            ExtraHat.HEADPHONES -> {
                val arc = (0..12).map { at(cos(it * Math.PI / 12) * 0.31, -0.2 + sin(it * Math.PI / 12) * 0.28) }
                tube(arc, 0.035, 0.035, black)
                for (s in listOf(-1.0, 1.0)) {
                    ball(at(s * 0.31, -0.23), 0.11, main())
                    ball(at(s * 0.4, -0.23), 0.045, pale())
                }
            }
            ExtraHat.FLOWER_CROWN -> {
                circle(at(0.0, 0.03), 0.28, 0.02, Color4b(70, 140, 60, 255))
                for (i in 0 until 10) {
                    val flower = round(head, i.toDouble(), 10, 0.29, 0.05)
                    ball(flower, 0.05, if (i % 2 == 0) Color4b(255, 120, 170, 255) else main())
                    ball(flower.add(0.0, 0.045, 0.0), 0.02, gold)
                }
            }
            ExtraHat.BOW -> {
                for (s in listOf(-1.0, 1.0)) {
                    tri(at(0.1, 0.06), at(0.1 + s * 0.2, 0.17), at(0.1 + s * 0.2, -0.02), main())
                }
                ball(at(0.1, 0.07), 0.05, dark())
            }
        }
    }

    private fun KittyMesh.wings(root: Vec3, right: Vec3, back: Vec3) {
        val flap = 0.6 + 0.35 * sin(time * 3.0)
        for (side in listOf(-1.0, 1.0)) {
            fun at(u: Double, v: Double) = root.add(right.scale(side * (0.08 + u * cos(flap))))
                .add(back.scale(u * sin(flap))).add(0.0, v, 0.0)

            val base = at(0.0, 0.0)
            val elbow = at(0.38, 0.34)
            val wrist = at(0.72, 0.55)
            val tips = listOf(at(1.45, 0.42), at(1.3, -0.12), at(0.95, -0.42), at(0.55, -0.55), at(0.08, -0.42))
            when (wingStyle) {
                WingStyle.BAT -> {
                    tube(listOf(base, elbow, wrist), 0.045, 0.028, dark())
                    tube(listOf(wrist, at(0.74, 0.72), at(0.82, 0.8)), 0.02, 0.002, pale())
                    tips.dropLast(1).forEach { tube(listOf(wrist, at(0.0, 0.0).lerp(it, 0.85).add(0.0, 0.08, 0.0), it), 0.02, 0.004, dark()) }
                    tips.zipWithNext { a, b ->
                        val edge = (0..6).map { a.lerp(b, it / 6.0).lerp(wrist, sin(it / 6.0 * Math.PI) * 0.18) }
                        edge.zipWithNext { p, q -> tri(wrist, p, q, main(150)) }
                        outline(edge)
                    }
                    tri(wrist, tips.last(), base, main(130))
                    tri(wrist, elbow, base, dark(170))
                }
                WingStyle.FEATHER -> {
                    tube(listOf(base, elbow, wrist, tips[0]), 0.045, 0.01, pale())
                    for (layer in 0 until 3) {
                        for (f in 0 until 12 - layer * 2) {
                            val u = 0.08 + f * 0.11
                            val top = 0.16 + 0.4 * sin(u * 1.4) - layer * 0.07 - 0.08
                            val length = (0.75 - layer * 0.2) * (0.55 + u * 0.45)
                            val from = at(u, top)
                            val end = at(u + 0.24, top - length)
                            val colour = if (layer == 0) main(235) else if (layer == 1) pale(235) else pale(255)
                            quad(from, at(u + 0.02, top - length * 0.55), end, at(u + 0.2, top - length * 0.4), colour)
                            line(from, end, 0.005, dark(200))
                        }
                    }
                }
                WingStyle.LIGHTNING -> {
                    (tips + wrist + at(1.1, 0.75)).forEachIndexed { n, tip ->
                        val bolt = (0..7).map { s ->
                            val jitter = if (s == 0 || s == 7) 0.0 else sin(time * 19 + s * 9 + n * 5) * 0.09
                            base.lerp(tip, s / 7.0).add(0.0, jitter, 0.0)
                        }
                        path(bolt, 0.018, main())
                        line(bolt[3], bolt[3].lerp(tips[n % tips.size], 0.5).add(0.0, 0.2, 0.0), 0.01, pale(220))
                        line(bolt[5], bolt[5].add(right.scale(side * 0.18)).add(0.0, -0.2, 0.0), 0.007, pale(200))
                    }
                }
            }
        }
    }

    private fun KittyMesh.crown(center: Vec3) {
        for (i in 0 until 16) {
            val n = i.toDouble()
            quad(round(center, n, 16, 0.28, 0.0), round(center, n + 1, 16, 0.28, 0.0),
                round(center, n + 1, 16, 0.28, 0.1), round(center, n, 16, 0.28, 0.1), main())
        }
        circle(round(center, 0.0, 1, 0.0, 0.0), 0.285, 0.012, pale())
        circle(round(center, 0.0, 1, 0.0, 0.1), 0.285, 0.012, pale())
        for (i in 0 until 8) {
            val n = i.toDouble()
            val height = if (i % 2 == 0) 0.3 else 0.22
            val tip = round(center, n, 8, 0.3, height)
            val spike = listOf(round(center, n - 0.45, 8, 0.28, 0.1), tip, round(center, n + 0.45, 8, 0.28, 0.1))
            tri(spike[0], spike[1], spike[2], main())
            outline(spike)
            ball(tip, 0.025, pale())
            val gem = round(center, n, 8, 0.292, 0.05)
            ball(gem, 0.022, if (i % 2 == 0) Color4b(230, 40, 80, 255) else Color4b(60, 160, 255, 255))
            if (i % 2 == 0) path(listOf(tip, round(center, n, 8, 0.18, 0.4), center.add(0.0, 0.42, 0.0)), 0.01, dark())
        }
        ball(center.add(0.0, 0.45, 0.0), 0.04, pale())
    }

    private fun KittyMesh.jellyfish(player: Vec3) {
        val center = player.add(cos(time * 0.6) * 1.5, 1.8 + 0.15 * sin(time * 2.0), sin(time * 0.6) * 1.5)
        val radius = 0.28 + 0.03 * sin(time * 4.0)
        ball(center, radius, main(120), 0)
        ball(center.add(0.0, 0.06, 0.0), 0.11, pale(220))
        val rim = (0..36).map {
            round(center, it.toDouble(), 36, radius * (1 + 0.06 * sin(it * 1.0 + time * 5)), 0.03 * sin(it * 2.0 + time * 4))
        }
        path(rim, 0.012, pale())
        for (t in 0 until 10) {
            val joints = (0..10).map { s ->
                val sway = sin(time * 3.0 - s * 0.6 + t) * 0.012 * s
                round(center, t.toDouble(), 10, radius * (0.85 - s * 0.03), -s * 0.075).add(sway, 0.0, sway)
            }
            path(joints, 0.006, main(190))
        }
        for (t in 0 until 4) {
            val arm = (0..6).map { s ->
                round(center, t + s * 0.12 * sin(time * 2), 4, 0.07 + 0.02 * sin(time * 4 + s), -s * 0.09)
            }
            tube(arm, 0.028, 0.004, pale(170))
        }
    }

    private fun KittyMesh.ears(head: Vec3, side: Vec3) {
        val front = Vec3(0.0, 1.0, 0.0).cross(side)
        for (s in listOf(-1.0, 1.0)) {
            val inner = head.add(side.scale(s * 0.05))
            val outer = head.add(side.scale(s * 0.26))
            val tip = head.add(side.scale(s * 0.23)).add(0.0, 0.25, 0.0)
            val depth = front.scale(0.05)
            tri(inner.add(depth), outer.add(depth), tip, main())
            tri(inner.subtract(depth), outer.subtract(depth), tip, dark())
            quad(inner.add(depth), inner.subtract(depth), tip, tip, main())
            quad(outer.add(depth), outer.subtract(depth), tip, tip, dark())
            val pink = depth.scale(1.15)
            tri(inner.lerp(outer, 0.2).add(pink).add(0.0, 0.02, 0.0), inner.lerp(outer, 0.85).add(pink).add(0.0, 0.02, 0.0),
                tip.add(0.0, -0.07, 0.0).add(front.scale(0.012)), Color4b(255, 150, 190, 255))
            line(tip, tip.add(side.scale(s * 0.03)).add(0.0, 0.07, 0.0), 0.004, pale())
            line(inner.lerp(outer, 0.4).add(pink), tip.lerp(inner, 0.55).add(pink), 0.004, pale())
            outline(listOf(inner, tip, outer))
        }
    }

    private fun KittyMesh.wizard(head: Vec3) {
        val brim = head.add(0.0, 0.02, 0.0)
        for (i in 0 until 16) {
            val n = i.toDouble()
            quad(round(brim, n, 16, 0.24, 0.0), round(brim, n + 1, 16, 0.24, 0.0),
                round(brim, n + 1, 16, 0.5, -0.03), round(brim, n, 16, 0.5, -0.03), dark())
        }
        val bend = sin(time * 1.5) * 0.06
        tube(listOf(brim, brim.add(0.0, 0.3, 0.0), brim.add(bend, 0.56, 0.0), brim.add(0.18 + bend, 0.7, 0.0)),
            0.25, 0.01, main())
        circle(brim.add(0.0, 0.06, 0.0), 0.255, 0.014, pale())
        circle(brim, 0.5, 0.008, pale())
        for (i in 0 until 5) {
            val angle = time * 1.3 + i * 1.2566
            star(brim.add(cos(angle) * 0.55, 0.25 + sin(time * 2 + i) * 0.1, sin(angle) * 0.55), 0.05, pale())
        }
    }

    private fun KittyMesh.santa(head: Vec3, side: Vec3) {
        val white = Color4b(245, 245, 250, 255)
        val base = head.add(0.0, 0.02, 0.0)
        val sway = side.scale(sin(time * 2) * 0.04)
        val tip = base.add(side.scale(0.4)).add(sway).add(0.0, 0.18, 0.0)
        tube(listOf(base, base.add(0.0, 0.26, 0.0), base.add(side.scale(0.18)).add(0.0, 0.34, 0.0), tip),
            0.26, 0.03, main())
        tube((0..16).map { round(base, it.toDouble(), 16, 0.27, 0.02) }, 0.06, 0.06, white)
        ball(tip, 0.085, white)
    }

    private fun KittyMesh.eyes(face: Vec3, right: Vec3, front: Vec3, radius: Double) {
        for (s in listOf(-1.0, 1.0)) {
            ball(face.add(front.scale(radius * 0.93)).add(right.scale(s * radius * 0.4)).add(0.0, radius * 0.15, 0.0),
                radius * 0.17, Color4b(20, 20, 25, 255))
        }
    }

    private fun KittyMesh.animalPet(at: Vec3, right: Vec3, back: Vec3, bunny: Boolean) {
        val front = back.scale(-1.0)
        ball(at, 0.13, main())
        val face = at.add(front.scale(0.13)).add(0.0, 0.14, 0.0)
        ball(face, 0.11, main())
        eyes(face, right, front, 0.11)
        ball(face.add(front.scale(0.11)).add(0.0, -0.025, 0.0), 0.025, Color4b(40, 25, 30, 255))
        for (s in listOf(-1.0, 1.0)) {
            val root = face.add(right.scale(s * 0.07)).add(0.0, 0.07, 0.0)
            val end = if (bunny) root.add(right.scale(s * 0.03)).add(0.0, 0.25, 0.0)
                else root.add(right.scale(s * 0.11)).add(0.0, -0.13, 0.0)
            tube(listOf(root, root.lerp(end, 0.6), end), 0.04, 0.02, if (bunny) pale() else dark())
        }
        ball(at.add(back.scale(0.14)).add(0.0, 0.03, 0.0), if (bunny) 0.06 else 0.035, pale())
    }

    private fun KittyMesh.ghostPet(at: Vec3, right: Vec3, back: Vec3) {
        val white = Color4b(235, 240, 255, 230)
        val top = at.add(0.0, 0.1, 0.0)
        ball(top, 0.14, white, 0)
        for (i in 0 until 12) {
            val n = i.toDouble()
            val wave = if (i % 2 == 0) -0.2 else -0.14
            val next = if (i % 2 == 0) -0.14 else -0.2
            quad(round(top, n, 12, 0.14, 0.0), round(top, n + 1, 12, 0.14, 0.0),
                round(top, n + 1, 12, 0.14, next), round(top, n, 12, 0.14, wave), white)
        }
        eyes(top, right, back.scale(-1.0), 0.14)
    }

    private fun KittyMesh.pumpkinPet(at: Vec3, right: Vec3, back: Vec3) {
        val orange = Color4b(235, 120, 20, 255)
        for (x in listOf(-0.07, 0.0, 0.07)) ball(at.add(right.scale(x)), 0.13, orange)
        tube(listOf(at.add(0.0, 0.12, 0.0), at.add(right.scale(0.04)).add(0.0, 0.2, 0.0)), 0.025, 0.015,
            Color4b(70, 120, 40, 255))
        eyes(at, right, back.scale(-1.0), 0.14)
    }

    /** A spinning coin with plain ticker letters on both faces. */
    private fun KittyMesh.coinPet(at: Vec3, ticker: String) {
        val turn = time * 1.8
        val across = Vec3(cos(turn), 0.0, sin(turn))
        val normal = Vec3(-sin(turn), 0.0, cos(turn))
        fun point(x: Double, y: Double, z: Double) = at.add(across.scale(x)).add(normal.scale(z)).add(0.0, y, 0.0)
        fun rim(i: Int, z: Double) = point(cos(i * Math.PI / 12) * 0.2, sin(i * Math.PI / 12) * 0.2, z)
        for (i in 0 until 24) {
            for (z in listOf(-0.025, 0.025)) tri(point(0.0, 0.0, z), rim(i, z), rim(i + 1, z), main())
            quad(rim(i, -0.025), rim(i + 1, -0.025), rim(i + 1, 0.025), rim(i, 0.025), dark())
        }
        val strokes = mapOf(
            'B' to "0004 0424 2433 3322 2202 2231 3130 3000", 'T' to "0444 2420", 'C' to "4404 0400 0040",
            'E' to "0400 0444 0232 0040", 'H' to "0004 4044 0242", 'L' to "0400 0040",
            'S' to "4404 0402 0242 4240 4000", 'O' to "0004 0444 4440 4000")
        for (side in listOf(-1.0, 1.0)) {
            ticker.forEachIndexed { n, letter ->
                for (stroke in strokes.getValue(letter).split(" ")) {
                    fun p(k: Int) = point(side * (-0.135 + n * 0.1 + (stroke[k] - '0') * 0.016),
                        -0.055 + (stroke[k + 1] - '0') * 0.027, side * 0.028)
                    line(p(0), p(2), 0.006, Color4b(255, 255, 255, 255))
                }
            }
        }
    }

    private fun KittyMesh.kittyPet(at: Vec3, right: Vec3, back: Vec3) {
        val front = back.scale(-1.0)
        ball(at, 0.13, main())
        val face = at.add(front.scale(0.13)).add(0.0, 0.14, 0.0)
        ball(face, 0.1, main())
        for (s in listOf(-1.0, 1.0)) {
            tri(face.add(right.scale(s * 0.02)).add(0.0, 0.08, 0.0), face.add(right.scale(s * 0.095)).add(0.0, 0.04, 0.0),
                face.add(right.scale(s * 0.085)).add(0.0, 0.17, 0.0), dark())
            ball(face.add(front.scale(0.093)).add(right.scale(s * 0.038)).add(0.0, 0.015, 0.0), 0.018,
                Color4b(20, 20, 25, 255))
        }
        val tailPoints = (0..8).map { i ->
            val t = i / 8.0
            at.add(back.scale(0.1 + t * 0.2)).add(right.scale(sin(time * 3.0 + t * 3.0) * 0.08 * t))
                .add(0.0, t * t * 0.22, 0.0)
        }
        tube(tailPoints, 0.035, 0.02, main(), dark())
    }

    private fun KittyMesh.tail(root: Vec3, right: Vec3, back: Vec3) {
        val joints = (0..16).map { i ->
            val t = i / 16.0
            root.add(back.scale(t * 0.75)).add(right.scale(sin(time * 2.5 + t * 3.5) * 0.25 * t))
                .add(0.0, t * t * 0.7 - t * 0.25, 0.0)
        }
        tube(joints, 0.075, 0.045, main(), dark())
        ball(joints.last(), 0.055, pale())
    }

    private fun KittyMesh.horns(head: Vec3, side: Vec3) {
        for (s in listOf(-1.0, 1.0)) {
            val curve = listOf(0.15 to -0.08, 0.27 to -0.03, 0.35 to 0.05, 0.39 to 0.15, 0.37 to 0.25, 0.3 to 0.33, 0.22 to 0.36)
                .map { (out, y) -> head.add(side.scale(s * out)).add(0.0, y, 0.0) }
            tube(curve, 0.07, 0.004, main(), dark())
        }
    }

    private fun KittyMesh.halo(center: Vec3) {
        val lift = center.add(0.0, 0.03 * sin(time * 2), 0.0)
        tube((0..24).map { round(lift, it.toDouble(), 24, 0.3, 0.0) }, 0.028, 0.028, main(), pale())
        circle(lift, 0.38, 0.006, pale(170))
        for (i in 0 until 12) {
            val n = i + time * 0.8
            line(round(lift, n, 12, 0.34, 0.0), round(lift, n, 12, 0.44 + 0.04 * sin(time * 4 + i), 0.0), 0.006, main(200))
        }
    }

    private fun KittyMesh.topHat(head: Vec3) {
        for (i in 0 until 20) {
            val n = i.toDouble()
            fun band(r0: Double, y0: Double, r1: Double, y1: Double, colour: Color4b) = quad(
                round(head, n, 20, r0, y0), round(head, n + 1, 20, r0, y0),
                round(head, n + 1, 20, r1, y1), round(head, n, 20, r1, y1), colour)
            band(0.22, 0.02, 0.36, 0.01, main())
            band(0.36, 0.01, 0.41, 0.06, dark())
            band(0.22, 0.02, 0.24, 0.46, main())
            band(0.232, 0.06, 0.236, 0.14, Color4b(200, 40, 60, 255))
            tri(head.add(0.0, 0.47, 0.0), round(head, n, 20, 0.24, 0.46), round(head, n + 1, 20, 0.24, 0.46), dark())
        }
        ball(head.add(0.0, 0.1, 0.24), 0.04, Color4b(255, 205, 60, 255))
        circle(head.add(0.0, 0.46, 0.0), 0.245, 0.008, pale())
        circle(head.add(0.0, 0.06, 0.0), 0.41, 0.008, pale())
    }

    private fun KittyMesh.cape(root: Vec3, right: Vec3, back: Vec3) {
        fun at(u: Double, v: Double) = root.add(right.scale(u * (0.26 + v * 0.1)))
            .add(back.scale(v * 0.3 + sin(time * 3 + v * 5 + u) * 0.05 * v)).add(0.0, -v * 0.9, 0.0)
        for (row in 0 until 10) {
            for (col in 0 until 6) {
                val u = -1 + col / 3.0
                val v = row / 10.0
                quad(at(u, v), at(u + 1 / 3.0, v), at(u + 1 / 3.0, v + 0.1), at(u, v + 0.1),
                    if (col == 0 || col == 5 || row == 9) pale(245) else main(245))
            }
        }
        val out = back.scale(0.012)
        fun paw(u: Double, v: Double, w: Double, h: Double) = quad(at(u - w, v).add(out), at(u, v - h).add(out),
            at(u + w, v).add(out), at(u, v + h).add(out), pale())
        paw(0.0, 0.55, 0.3, 0.09)
        listOf(-0.4 to 0.42, -0.14 to 0.36, 0.14 to 0.36, 0.4 to 0.42).forEach { (u, v) -> paw(u, v, 0.1, 0.04) }
        outline((0..10).map { at(-1.0, it / 10.0) } + (0..10).map { at(1.0, 1 - it / 10.0) })
    }

    private fun KittyMesh.orbs(player: Vec3) {
        for (i in 0 until 4) {
            val a = time * 1.6 + i * Math.PI / 2
            val p = player.add(cos(a) * 0.9, 1.1 + sin(time * 2 + i) * 0.35, sin(a) * 0.9)
            ball(p, 0.07, main(230))
            ball(p, 0.035, pale())
            path((0..16).map {
                val q = it * Math.PI / 8 + time * 3
                p.add(cos(q) * 0.13, sin(q) * 0.07 * cos(i + 0.0), sin(q) * 0.13)
            }, 0.005, pale(200))
            line(p, player.add(cos(a - 0.3) * 0.9, p.y - player.y, sin(a - 0.3) * 0.9), 0.015, main(120))
        }
    }

    private fun KittyMesh.groundRing(player: Vec3) {
        val floor = player.add(0.0, 0.05, 0.0)
        circle(floor, 1.05, 0.02, main())
        circle(floor, 0.6, 0.012, pale(200))
        for (i in 0 until 6) {
            val a = time * 0.7 + i
            ball(round(floor, a, 6, 0.83, 0.0), 0.07, main(230), 0)
            for (toe in -1..1) ball(round(floor, a + 0.11 + 0.01 * abs(toe), 6, 0.83 + toe * 0.08, 0.0), 0.03, pale(), 0)
        }
        for (i in 0 until 24) line(round(floor, i - time, 24, 0.62, 0.0), round(floor, i - time, 24, 0.7, 0.0), 0.006, pale(200))
    }

    private fun KittyMesh.trail() {
        val now = System.currentTimeMillis()
        points.zipWithNext { a, b ->
            val fade = 1.0 - (now - b.second) / 1000.0
            if (a.first.distanceToSqr(b.first) in 0.0004..16.0) {
                fun twist(p: Pair<Vec3, Long>, offset: Double) =
                    p.first.add(0.0, sin(p.second * 0.012 + offset) * 0.18, 0.0)
                line(a.first, b.first, 0.03 * fade, pale((230 * fade).toInt()))
                line(twist(a, 0.0), twist(b, 0.0), 0.02 * fade, main((220 * fade).toInt()))
                line(twist(a, Math.PI), twist(b, Math.PI), 0.02 * fade, main((220 * fade).toInt()))
            }
        }
    }

    private fun KittyMesh.stars(player: Vec3) {
        for (i in 0 until 48) {
            val angle = i * 2.4 + time * 0.05
            val distance = 2.0 + (i * 7 % 13) * 0.5
            val p = player.add(cos(angle) * distance, 0.4 + (i * 5 % 11) * 0.3 + sin(time + i) * 0.2, sin(angle) * distance)
            star(p, 0.04 + (i % 3) * 0.02, main((160 + 90 * sin(time * 2.0 + i)).toInt()))
        }
    }

    private fun KittyMesh.aurora() {
        for (band in 0 until 3) {
            fun low(i: Int): Vec3 {
                val a = i * Math.PI / 32
                val radius = 70.0 + band * 8 + sin(a * 5 + time * 0.15) * 6
                val height = 14.0 + band * 9 + sin(a * 3 + time * 0.3 + band * 2) * 6
                return eye.add(cos(a) * radius, height, sin(a) * radius)
            }
            for (i in 0 until 64) {
                val bright = main((55 + 45 * sin(i * 0.6 + time + band)).toInt())
                vertex(low(i), bright)
                vertex(low(i + 1), bright)
                vertex(low(i + 1).add(0.0, 18.0, 0.0), main(0))
                vertex(low(i).add(0.0, 18.0, 0.0), main(0))
            }
        }
    }
}
