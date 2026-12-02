package plugin.buttons.gameframe

import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.ButtonActionEvent
import com.rs2.game.content.music.Music
import com.rs2.game.items.impl.LightSources
import com.rs2.game.players.Player

@SubscribesTo(ButtonActionEvent::class)
class GameOptionsPlugin : EventSubscriber<ButtonActionEvent> {

    private data class ToggleOption(
        val configId: Int,
        val configValue: Int,
        val apply: (Player) -> Unit
    )

    override fun test(event: ButtonActionEvent): Boolean =
        event.button in BRIGHTNESS_ACTIONS ||
            event.button in TOGGLE_OPTIONS ||
            event.button in MUSIC_VOLUME_RANGE ||
            event.button in SOUND_VOLUME_RANGE

    override fun subscribe(context: EventContext, player: Player?, event: ButtonActionEvent) {
        if (player == null) return
        val button = event.button

        BRIGHTNESS_ACTIONS[button]?.let { action ->
            action(player)
            return
        }

        TOGGLE_OPTIONS[button]?.let { option ->
            option.apply(player)
            player.packetSender.sendConfig(option.configId, option.configValue)
            return
        }

        when (button) {
            in MUSIC_VOLUME_RANGE -> handleMusicVolume(player, MUSIC_VOLUME_RANGE.last - button)
            in SOUND_VOLUME_RANGE -> handleSoundVolume(player, SOUND_VOLUME_RANGE.last - button)
        }
    }

    private fun handleMusicVolume(player: Player, level: Int) {
        player.musicVolumeLevel = level
        player.packetSender.sendConfig(CONFIG_MUSIC_VOLUME, level)
        if (level == VOLUME_MUTED) {
            if (player.musicOn) {
                player.musicOn = false
                player.addTemporary("CURRENT_SONG", NO_SONG)
            } else {
                player.packetSender.sendMessage("Your music is already turned off.")
            }
        } else {
            player.musicOn = true
            Music.playMusic(player)
        }
    }

    private fun handleSoundVolume(player: Player, level: Int) {
        player.soundVolumeLevel = level
        player.packetSender.sendConfig(CONFIG_SOUND_VOLUME, level)
        if (level == VOLUME_MUTED) {
            if (player.soundOn) {
                player.soundOn = false
            } else {
                player.packetSender.sendMessage("Your sound is already turned off.")
            }
        } else {
            player.soundOn = true
        }
    }

    private companion object {
        const val BUTTON_BRIGHTNESS_1 = 3138
        const val BUTTON_BRIGHTNESS_2 = 3140
        const val BUTTON_BRIGHTNESS_3 = 3142
        const val BUTTON_BRIGHTNESS_4 = 3144

        const val BUTTON_TWO_MOUSE_BUTTONS = 3145
        const val BUTTON_ONE_MOUSE_BUTTON = 3146
        const val BUTTON_CHAT_EFFECTS_ON = 3147
        const val BUTTON_CHAT_EFFECTS_OFF = 3148
        const val BUTTON_SPLIT_CHAT_ON = 3189
        const val BUTTON_SPLIT_CHAT_OFF = 3190
        const val BUTTON_ACCEPT_AID_ON = 48176
        const val BUTTON_ACCEPT_AID_OFF = 48177

        val MUSIC_VOLUME_RANGE = 3162..3166
        val SOUND_VOLUME_RANGE = 3173..3177
        const val VOLUME_MUTED = 4
        const val NO_SONG = -1

        const val CONFIG_MUSIC_VOLUME = 168
        const val CONFIG_SOUND_VOLUME = 169
        const val CONFIG_MOUSE_BUTTONS = 170
        const val CONFIG_CHAT_EFFECTS = 171
        const val CONFIG_SPLIT_CHAT = 287
        const val CONFIG_ACCEPT_AID = 427

        const val STATE_OFF = 0
        const val STATE_ON = 1

        val BRIGHTNESS_ACTIONS: Map<Int, (Player) -> Unit> = mapOf(
            BUTTON_BRIGHTNESS_1 to LightSources::brightness1,
            BUTTON_BRIGHTNESS_2 to LightSources::brightness2,
            BUTTON_BRIGHTNESS_3 to LightSources::brightness3,
            BUTTON_BRIGHTNESS_4 to LightSources::brightness4
        )

        val TOGGLE_OPTIONS: Map<Int, ToggleOption> = mapOf(
            BUTTON_TWO_MOUSE_BUTTONS to ToggleOption(CONFIG_MOUSE_BUTTONS, STATE_OFF) { it.mouseButton = false },
            BUTTON_ONE_MOUSE_BUTTON to ToggleOption(CONFIG_MOUSE_BUTTONS, STATE_ON) { it.mouseButton = true },
            BUTTON_CHAT_EFFECTS_ON to ToggleOption(CONFIG_CHAT_EFFECTS, STATE_OFF) { it.chatEffects = true },
            BUTTON_CHAT_EFFECTS_OFF to ToggleOption(CONFIG_CHAT_EFFECTS, STATE_ON) { it.chatEffects = false },
            BUTTON_SPLIT_CHAT_ON to ToggleOption(CONFIG_SPLIT_CHAT, STATE_ON) { it.splitChat = true },
            BUTTON_SPLIT_CHAT_OFF to ToggleOption(CONFIG_SPLIT_CHAT, STATE_OFF) { it.splitChat = false },
            BUTTON_ACCEPT_AID_ON to ToggleOption(CONFIG_ACCEPT_AID, STATE_ON) { it.acceptAid = true },
            BUTTON_ACCEPT_AID_OFF to ToggleOption(CONFIG_ACCEPT_AID, STATE_OFF) { it.acceptAid = false }
        )
    }
}
