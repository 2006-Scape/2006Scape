package plugin.game.content.randomevents

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.RandomActionEvent
import com.rs2.game.content.StaticItemList.MONKEY_GREEGREE
import com.rs2.game.players.Player
import com.rs2.util.Misc

@SubscribesTo(RandomActionEvent::class)
class RandomEventDispatcherPlugin : EventSubscriber<RandomActionEvent> {

    override fun subscribe(context: EventContext, player: Player, event: RandomActionEvent) {
        if (!player.randomEventsEnabled ||
            player.inFightCaves() ||
            player.tutorialProgress < 36 ||
            player.playerEquipment[player.playerWeapon] == MONKEY_GREEGREE
        ) {
            return
        }

        val state = RandomEventSupport.state(player)
        if (ZanarisChoirPlugin.isInZanaris(player) && Misc.random(80) == 1) {
            ZanarisChoirPlugin.spawn(player)
        }
        when (event.source) {
            "fishing" -> {
                if (Misc.random(350) == 5 && CombatRandoms.spawnRiverTroll(player)) {
                    return
                }
                if (!RandomEventSupport.isNpcActive(player, state.riverTrollNpcSlot)) {
                    advanceGeneralRandom(player)
                }
            }
            "woodcutting" -> {
                if (Misc.random(350) == 69 && CombatRandoms.spawnTreeSpirit(player)) {
                    return
                }
                if (!RandomEventSupport.isNpcActive(player, state.treeSpiritNpcSlot)) {
                    advanceGeneralRandom(player)
                }
            }
            "mining" -> {
                if (Misc.random(350) == 42 && CombatRandoms.spawnRockGolem(player)) {
                    return
                }
                if (!RandomEventSupport.isNpcActive(player, state.rockGolemNpcSlot)) {
                    advanceGeneralRandom(player)
                }
            }
            "prayer" -> {
                if (Misc.random(300) == 4 && CombatRandoms.spawnZombie(player)) {
                    return
                }
                if (Misc.random(300) == 2 && CombatRandoms.spawnShade(player)) {
                    return
                }
                if (!RandomEventSupport.isNpcActive(player, state.zombieNpcSlot) &&
                    !RandomEventSupport.isNpcActive(player, state.shadeNpcSlot)
                ) {
                    advanceGeneralRandom(player)
                }
            }
            else -> advanceGeneralRandom(player)
        }
    }

    private fun advanceGeneralRandom(player: Player) {
        val state = RandomEventSupport.state(player)
        val current = RandomEventSupport.getRandomActions(player)
        if (current >= state.nextThreshold) {
            triggerGeneralRandom(player)
            if (player.playerIsBusy() && !SandwichLadyPlugin.isOpen(player)) {
                player.packetSender.closeAllWindows()
            }
        } else {
            if (player.playerRights == 3) {
                val remaining = state.nextThreshold - current
                player.packetSender.sendMessage("Next random will be in $remaining more random actions.")
            }
            RandomEventSupport.setRandomActions(player, current + 1)
        }
    }

    private fun triggerGeneralRandom(player: Player) {
        when (Misc.random(5)) {
            0 -> {
                if (SandwichLadyPlugin.spawn(player)) {
                    RandomEventSupport.resetRandomActions(player)
                }
            }
            1 -> {
                CombatRandoms.spawnEvilChicken(player)
            }
            2 -> {
                FreakyForesterPlugin.teleportToLocation(player)
                RandomEventSupport.resetRandomActions(player)
            }
            3 -> {
                CombatRandoms.spawnSwarm(player)
                RandomEventSupport.resetRandomActions(player)
            }
            4 -> {
                if (GeniePlugin.spawn(player)) {
                    RandomEventSupport.resetRandomActions(player)
                }
            }
            5 -> {
                if (FrogPlugin.startEvent(player)) {
                    RandomEventSupport.resetRandomActions(player)
                }
            }
        }
    }
}
