// Kitty Client addition (December 2026), GPL-3.0
package net.ccbluex.liquidbounce.features.module.modules.player

import net.ccbluex.liquidbounce.event.events.DeathEvent
import net.ccbluex.liquidbounce.event.handler
import net.ccbluex.liquidbounce.features.module.ClientModule
import net.ccbluex.liquidbounce.features.module.ModuleCategories
import net.ccbluex.liquidbounce.utils.client.chat

/**
 * Prints your position in chat when you die, so you can find your items.
 */
object ModuleDeathCoords : ClientModule("DeathCoords", ModuleCategories.PLAYER) {

    @Suppress("unused")
    private val deathHandler = handler<DeathEvent> {
        val pos = player.blockPosition()
        chat("You died at X ${pos.x}, Y ${pos.y}, Z ${pos.z} (${world.dimension().identifier().path})", this)
    }

}
