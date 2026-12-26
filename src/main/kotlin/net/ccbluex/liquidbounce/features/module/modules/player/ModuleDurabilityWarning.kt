package net.ccbluex.liquidbounce.features.module.modules.player

import net.minecraft.world.entity.EquipmentSlot
import net.ccbluex.liquidbounce.event.events.GameTickEvent
import net.ccbluex.liquidbounce.event.handler
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleCategories
import net.ccbluex.liquidbounce.utils.client.chat

object ModuleDurabilityWarning : ClientModule("DurabilityWarning", ModuleCategories.PLAYER) {

    private val percent by int("Below", 10, 1..50, "%")
    private val armor by boolean("Armor", true)
    private val warned = HashSet<Any>()

    override fun onDisabled() = warned.clear()

    @Suppress("unused")
    private val tickHandler = handler<GameTickEvent> {
        val player = mc.player ?: return@handler
        val slots = if (armor) {
            listOf(EquipmentSlot.MAINHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET)
        } else {
            listOf(EquipmentSlot.MAINHAND)
        }

        for (slot in slots) {
            val stack = player.getItemBySlot(slot)
            if (!stack.isDamageableItem) continue
            val left = (stack.maxDamage - stack.damageValue) * 100 / stack.maxDamage
            if (left > percent) {
                warned.remove(stack.item)
            } else if (warned.add(stack.item)) {
                chat("${stack.hoverName.string} is almost broken ($left% left)", this@ModuleDurabilityWarning)
            }
        }
    }
}
