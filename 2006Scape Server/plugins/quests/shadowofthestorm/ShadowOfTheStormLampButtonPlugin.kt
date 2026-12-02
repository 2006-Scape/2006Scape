package plugin.quests.shadowofthestorm

import com.rs2.Constants
import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ButtonActionEvent
import com.rs2.game.content.StaticItemList.LAMP_6796
import com.rs2.game.players.Player
import plugin.game.content.items.lamps.LampInterfaceSupport

@SubscribesTo(ButtonActionEvent::class)
class ShadowOfTheStormLampButtonPlugin : EventSubscriber<ButtonActionEvent> {

    companion object {
        private val COMBAT_SKILLS = setOf(
            Constants.ATTACK,
            Constants.DEFENCE,
            Constants.STRENGTH,
            Constants.HITPOINTS,
            Constants.RANGED,
            Constants.PRAYER,
            Constants.MAGIC
        )
    }

    override fun test(event: ButtonActionEvent) = LampInterfaceSupport.isLampButton(event.button)

    override fun subscribe(context: EventContext, player: Player, event: ButtonActionEvent) {
        LampInterfaceSupport.handleLampButton(
            player = player,
            expectedItemId = LAMP_6796,
            buttonId = event.button,
            allowedSkills = COMBAT_SKILLS
        ) { 10_000 }
    }
}
