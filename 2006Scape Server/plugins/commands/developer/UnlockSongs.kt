package plugin.commands.developer

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.DeveloperCommandEvent
import com.rs2.game.players.Player

@SubscribesTo(DeveloperCommandEvent::class)
class UnlockSongs : EventSubscriber<DeveloperCommandEvent> {

    override fun test(event: DeveloperCommandEvent): Boolean =
        event.name.equals("unlocksongs", ignoreCase = true) ||
            event.name.equals("unlockmusic", ignoreCase = true) ||
            event.name.equals("allsongs", ignoreCase = true)

    override fun subscribe(context: EventContext, player: Player?, event: DeveloperCommandEvent) {
        if (player == null) return

        context.breakSubscriberChain()

        val playList = player.playList
        playList.unlocked.fill(true)
        playList.sendMusicConfigs()
        player.packetSender.sendMessage("Unlocked all ${playList.unlocked.size} songs in your music player.")
    }
}
