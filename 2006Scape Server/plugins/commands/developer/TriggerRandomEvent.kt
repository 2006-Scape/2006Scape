package plugin.commands.developer

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.DeveloperCommandEvent
import com.rs2.game.players.Player
import plugin.game.content.randomevents.CombatRandoms
import plugin.game.content.randomevents.FreakyForesterPlugin
import plugin.game.content.randomevents.FrogPlugin
import plugin.game.content.randomevents.GeniePlugin
import plugin.game.content.randomevents.SandwichLadyPlugin
import plugin.game.content.randomevents.ZanarisChoirPlugin

@SubscribesTo(DeveloperCommandEvent::class)
class TriggerRandomEvent : EventSubscriber<DeveloperCommandEvent> {

    companion object {
        private const val LINE_1 = "sandwich, chicken, forester, swarm, genie, frog"
        private const val LINE_2 = "troll, golem, spirit, shade, zombie, choir"
    }

    override fun test(event: DeveloperCommandEvent): Boolean =
        event.name.equals("randomevent", ignoreCase = true) ||
            event.name.equals("randomevents", ignoreCase = true) ||
            event.name.equals("revent", ignoreCase = true)

    override fun subscribe(context: EventContext, player: Player?, event: DeveloperCommandEvent) {
        if (player == null) return

        context.breakSubscriberChain()
        val target = event.arguments.firstOrNull()?.lowercase()
        if (target == null || target == "help") {
            player.packetSender.sendMessage("Usage: ::randomevent <name>")
            player.packetSender.sendMessage("Events: $LINE_1")
            player.packetSender.sendMessage("        $LINE_2")
            return
        }

        if ((target == "choir" || target == "zanarischoir") && !ZanarisChoirPlugin.isInZanaris(player)) {
            player.packetSender.sendMessage("Zanaris Choir only spawns in Zanaris (::tele zanaris).")
            return
        }

        val triggered = when (target) {
            "sandwich", "sandwichlady" -> SandwichLadyPlugin.spawn(player)
            "chicken", "evilchicken" -> CombatRandoms.spawnEvilChicken(player)
            "forester", "freakyforester" -> {
                FreakyForesterPlugin.teleportToLocation(player)
                true
            }
            "swarm" -> {
                CombatRandoms.spawnSwarm(player)
                true
            }
            "genie" -> GeniePlugin.spawn(player)
            "frog", "frogs" -> FrogPlugin.startEvent(player)
            "troll", "rivertroll" -> CombatRandoms.spawnRiverTroll(player)
            "golem", "rockgolem" -> CombatRandoms.spawnRockGolem(player)
            "spirit", "treespirit" -> CombatRandoms.spawnTreeSpirit(player)
            "shade" -> CombatRandoms.spawnShade(player)
            "zombie" -> CombatRandoms.spawnZombie(player)
            "choir", "zanarischoir" -> ZanarisChoirPlugin.spawn(player)
            else -> {
                player.packetSender.sendMessage("Unknown random event '$target'.")
                player.packetSender.sendMessage("Events: $LINE_1")
                player.packetSender.sendMessage("        $LINE_2")
                return
            }
        }

        if (triggered) {
            player.packetSender.sendMessage("Triggered random event: $target")
        } else {
            player.packetSender.sendMessage("Could not trigger '$target' here (already active or restricted area).")
        }
    }
}
