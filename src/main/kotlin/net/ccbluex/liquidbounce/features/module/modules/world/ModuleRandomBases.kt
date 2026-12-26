// Kitty Client addition (December 2026), GPL-3.0
package net.ccbluex.liquidbounce.features.module.modules.world

import net.ccbluex.liquidbounce.config.types.list.Tagged
import net.ccbluex.liquidbounce.event.events.GameTickEvent
import net.ccbluex.liquidbounce.event.handler
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleCategories
import net.ccbluex.liquidbounce.utils.client.chat
import net.minecraft.world.level.Level
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Builds random test bases around you. Singleplayer Overworld only. It overwrites blocks. */
object ModuleRandomBases : ClientModule("RandomBases", ModuleCategories.WORLD) {

    private val interval by int("Interval", 20, 5..300, "s")
    private val maxBases by int("MaxBases", 5, 1..30)
    private val elytra by boolean("Elytra", true)
    private val showCoords by boolean("ShowCoords", true)
    private val baseY by int("Y", -40, -59..200)

    private val baseSize by enumChoice("Size", Size.MIXED)

    enum class Size(override val tag: String) : Tagged { MIXED("Mixed"), SMALL("Small"), BIG("Big") }

    @Volatile
    private var cooldown = 0

    @Volatile
    private var built = 0

    override fun onDisabled() {
        cooldown = 0
        built = 0
    }

    @Suppress("unused")
    private val tickHandler = handler<GameTickEvent> {
        val player = mc.player ?: return@handler
        val server = mc.singleplayerServer
        if (server == null || server.isPublished) {
            chat("RandomBases only works in singleplayer", this)
            enabled = false
            return@handler
        }
        val dimension = mc.level?.dimension() ?: return@handler
        if (dimension != Level.OVERWORLD || built >= maxBases || cooldown-- > 0) return@handler
        cooldown = interval * 20

        val angle = Random.nextDouble(2 * PI)
        val distance = Random.nextInt(40, 80)
        val x = player.blockX + (cos(angle) * distance).toInt()
        val z = player.blockZ + (sin(angle) * distance).toInt()

        val big = baseSize == Size.BIG || baseSize == Size.MIXED && Random.nextBoolean()
        server.execute {
            val level = server.getLevel(dimension) ?: return@execute
            val w = if (big) 18 else 6
            if (!level.hasChunk(x shr 4, z shr 4) || !level.hasChunk((x + w) shr 4, (z + w) shr 4)) {
                cooldown = 20
                return@execute
            }
            val source = server.createCommandSourceStack().withLevel(level).withSuppressedOutput()
            fun command(text: String) {
                server.commands.performPrefixedCommand(source, text)
            }
            fun set(dx: Int, dy: Int, dz: Int, block: String) =
                command("setblock ${x + dx} ${baseY + dy} ${z + dz} $block")
            fun fill(x1: Int, y1: Int, z1: Int, x2: Int, y2: Int, z2: Int, block: String) {
                val y = baseY
                command("fill ${x + x1} ${y + y1} ${z + z1} ${x + x2} ${y + y2} ${z + z2} $block")
            }
            fun chest(dx: Int, dy: Int, dz: Int, withElytra: Boolean = false) {
                set(dx, dy, dz, "chest")
                val at = "${x + dx} ${baseY + dy} ${z + dz}"
                fun put(slot: Int, item: String, count: Int) =
                    command("item replace block $at container.$slot with $item $count")
                if (withElytra) {
                    put(0, "elytra", 1)
                    put(1, "firework_rocket", 64)
                }
                val loot = listOf("diamond", "golden_apple", "ender_pearl", "netherite_scrap", "totem_of_undying", "obsidian")
                (2..26).shuffled().take(5).forEach {
                    val item = loot.random()
                    put(it, item, if (item == "totem_of_undying") 1 else Random.nextInt(1, 12))
                }
            }

            if (big) {
                fill(0, 0, 0, w, 8, w, "obsidian hollow")
                fill(1, 1, 1, w - 1, 7, w - 1, "deepslate_tiles hollow")
                fill(2, 2, 9, w - 2, 6, 9, "deepslate_bricks")
                fill(8, 2, 9, 10, 4, 9, "air")
                for (i in 0 until 12) {
                    chest(3 + i, 2, 2, elytra && i == 0)
                    chest(3 + i, 3, 2)
                }
                for (i in 0 until 5) set(3 + i * 2, 2, 15, "spawner")
                fill(12, 1, 11, 16, 1, 14, "farmland[moisture=7]")
                fill(12, 2, 11, 16, 2, 14, "wheat[age=7]")
                set(14, 2, 12, "air")
                set(14, 1, 12, "water")
                listOf("ender_chest", "enchanting_table", "anvil", "beacon").forEachIndexed { i, block ->
                    set(2, 2, 3 + i, block)
                }
                for (i in 0 until 5) set(16, 2, 3 + i, "purple_shulker_box")
                for (dx in listOf(5, 13)) for (dz in listOf(5, 13)) set(dx, 6, dz, "lantern[hanging=true]")
            } else {
                fill(0, 0, 0, w, 4, w, "deepslate_bricks hollow")
                chest(5, 1, 5, elytra)
                set(1, 1, 5, "spawner")
                set(5, 1, 1, "shulker_box")
                set(1, 1, 1, "ender_chest")
                set(3, 1, 5, "furnace")
                set(3, 3, 3, "lantern[hanging=true]")
            }

            built++
            val inside = if (big) "${x + 5} ${baseY + 2} ${z + 6}" else "${x + 3} ${baseY + 1} ${z + 3}"
            if (showCoords) mc.execute { chat("${if (big) "Big" else "Small"} base at $inside", this) }
        }
    }
}
