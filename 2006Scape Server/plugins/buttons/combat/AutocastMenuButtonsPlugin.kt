package plugin.buttons.combat

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ButtonActionEvent
import com.rs2.game.content.combat.magic.MagicData
import com.rs2.game.players.Player

@SubscribesTo(ButtonActionEvent::class)
class AutocastMenuButtonsPlugin : EventSubscriber<ButtonActionEvent> {
    override fun test(event: ButtonActionEvent) =
        event.button == CHOOSE_SPELL_BUTTON || event.button == ATTACK_WITH_BUTTON_1 || event.button == ATTACK_WITH_BUTTON_2

    override fun subscribe(context: EventContext, player: Player, event: ButtonActionEvent) {
        if (player.isDead) return
        if (event.button == CHOOSE_SPELL_BUTTON) {
            openSpellSelect(player)
            return
        }

        if (player.autocastId >= 0) {
            if (player.autocasting) {
                player.autocasting = false
                player.packetSender.sendConfig(108, 2)
                player.packetSender.sendConfig(43, player.fightMode)
            } else {
                player.autocasting = true
                player.packetSender.sendConfig(108, 3)
                player.packetSender.sendConfig(43, -1)
                player.packetSender.sendString(MagicData.getSpellName(player.autocastId), 352, true)
            }
        } else {
            openSpellSelect(player)
        }
    }

    private fun openSpellSelect(player: Player) {
        val weapon = player.playerEquipment[player.playerWeapon]
        if (player.playerMagicBook == 1) {
            if (weapon == ANCIENT_STAFF) {
                player.packetSender.setSidebarInterface(0, 1689)
            } else {
                player.packetSender.sendMessage("You can't autocast ancients without an ancient staff.")
            }
        } else if (player.playerMagicBook == 0) {
            player.packetSender.setSidebarInterface(0, if (weapon == SLAYERS_STAFF) 12050 else 1829)
        }
    }

    private companion object {
        const val CHOOSE_SPELL_BUTTON = 1097
        const val ATTACK_WITH_BUTTON_1 = 1093
        const val ATTACK_WITH_BUTTON_2 = 1094
        const val ANCIENT_STAFF = 4675
        const val SLAYERS_STAFF = 4170
    }
}
