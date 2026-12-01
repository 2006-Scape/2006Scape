package plugin.game.content.items.lamps

import com.rs2.Constants
import com.rs2.game.players.Player
import com.rs2.game.players.PlayerAssistant

object LampInterfaceSupport {
    const val PLUGIN_DATA_KEY = "lamps"
    const val ACTIVE_LAMP_KEY = "activeLampId"
    const val SELECTED_SKILL_KEY = "selectedSkill"
    const val SKILL_MENU_INTERFACE = 2808
    const val CONFIRM_BUTTON = 11015
    const val LAMP_SELECTION_CONFIG = 261

    data class SkillButton(val buttonId: Int, val skillId: Int, val skillName: String, val configValue: Int)

    val SKILL_BUTTONS: Map<Int, SkillButton> = listOf(
        SkillButton(10252, 0, "Attack", 1),
        SkillButton(10253, 2, "Strength", 2),
        SkillButton(10254, 4, "Ranged", 3),
        SkillButton(10255, 6, "Magic", 4),
        SkillButton(11000, 1, "Defence", 5),
        SkillButton(11001, 3, "Hitpoints", 6),
        SkillButton(11002, 5, "Prayer", 7),
        SkillButton(11003, 16, "Agility", 8),
        SkillButton(11004, 15, "Herblore", 9),
        SkillButton(11005, 17, "Thieving", 10),
        SkillButton(11006, 12, "Crafting", 11),
        SkillButton(11007, 20, "Runecrafting", 12),
        SkillButton(11008, 14, "Mining", 13),
        SkillButton(11009, 13, "Smithing", 14),
        SkillButton(11010, 10, "Fishing", 15),
        SkillButton(11011, 7, "Cooking", 16),
        SkillButton(11012, 11, "Firemaking", 17),
        SkillButton(11013, 8, "Woodcutting", 18),
        SkillButton(11014, 9, "Fletching", 19),
        SkillButton(47002, 18, "Slayer", 20),
        SkillButton(54090, 19, "Farming", 21)
    ).associateBy { it.buttonId }

    fun isLampButton(buttonId: Int): Boolean {
        return buttonId == CONFIRM_BUTTON || SKILL_BUTTONS.containsKey(buttonId)
    }

    fun openLampInterface(player: Player, itemId: Int, message: String) {
        player.pluginData.putInt(PLUGIN_DATA_KEY, ACTIVE_LAMP_KEY, itemId)
        player.pluginData.putInt(PLUGIN_DATA_KEY, SELECTED_SKILL_KEY, -1)
        player.packetSender.sendConfig(LAMP_SELECTION_CONFIG, 0)
        player.packetSender.sendMessage(message)
        player.packetSender.showInterface(SKILL_MENU_INTERFACE)
    }

    fun handleLampButton(
        player: Player,
        expectedItemId: Int,
        buttonId: Int,
        minLevel: Int = 1,
        allowedSkills: Set<Int>? = null,
        baseXpProvider: (Int) -> Int
    ) {
        if (player.pluginData.getInt(PLUGIN_DATA_KEY, ACTIVE_LAMP_KEY, -1) != expectedItemId) {
            return
        }

        val skillButton = SKILL_BUTTONS[buttonId]
        if (skillButton != null) {
            if (allowedSkills != null && skillButton.skillId !in allowedSkills) {
                player.pluginData.putInt(PLUGIN_DATA_KEY, SELECTED_SKILL_KEY, -1)
                player.packetSender.sendConfig(LAMP_SELECTION_CONFIG, 0)
                player.packetSender.sendMessage("You can only use this lamp on combat skills.")
                return
            }
            val level = PlayerAssistant.getLevelForXP(player.playerXP[skillButton.skillId])
            if (level < minLevel) {
                player.pluginData.putInt(PLUGIN_DATA_KEY, SELECTED_SKILL_KEY, -1)
                player.packetSender.sendConfig(LAMP_SELECTION_CONFIG, 0)
                player.packetSender.sendMessage("You need at least level $minLevel in ${skillButton.skillName} to use this lamp.")
                return
            }
            player.pluginData.putInt(PLUGIN_DATA_KEY, SELECTED_SKILL_KEY, skillButton.skillId)
            player.packetSender.sendConfig(LAMP_SELECTION_CONFIG, skillButton.configValue)
            player.packetSender.sendMessage("You select ${skillButton.skillName}.")
            return
        }

        if (buttonId == CONFIRM_BUTTON) {
            val skill = player.pluginData.getInt(PLUGIN_DATA_KEY, SELECTED_SKILL_KEY, -1)
            if (skill < 0) {
                player.packetSender.closeAllWindows()
                return
            }
            if (allowedSkills != null && skill !in allowedSkills) {
                player.packetSender.sendMessage("You can only use this lamp on combat skills.")
                return
            }
            val level = PlayerAssistant.getLevelForXP(player.playerXP[skill])
            if (level < minLevel) {
                player.packetSender.sendMessage("You need at least level $minLevel in that skill to use this lamp.")
                return
            }
            if (!player.itemAssistant.playerHasItem(expectedItemId, 1)) {
                return
            }

            val baseXp = baseXpProvider(level)
            val multiplier = if (Constants.VARIABLE_XP_RATE) player.xpRate.toDouble() else Constants.XP_RATE.toDouble()
            player.playerAssistant.addSkillXP(baseXp.toDouble(), skill)
            player.itemAssistant.deleteItem(expectedItemId, 1)
            player.packetSender.sendMessage("@blu@Your wish has been granted!")
            player.packetSender.sendMessage("@blu@You have been awarded ${(baseXp * multiplier).toInt()} experience in your selected skill!")
            player.packetSender.closeAllWindows()
            player.packetSender.sendConfig(LAMP_SELECTION_CONFIG, 0)
            player.pluginData.putInt(PLUGIN_DATA_KEY, ACTIVE_LAMP_KEY, -1)
            player.pluginData.putInt(PLUGIN_DATA_KEY, SELECTED_SKILL_KEY, -1)
        }
    }
}
