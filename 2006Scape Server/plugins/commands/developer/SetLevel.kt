package plugin.commands.developer

import com.rs2.Constants
import com.rs2.event.EventContext
import com.rs2.event.EventSubscriber
import com.rs2.event.SubscribesTo
import com.rs2.event.impl.DeveloperCommandEvent
import com.rs2.game.players.Player
import com.rs2.game.players.PlayerAssistant

@SubscribesTo(DeveloperCommandEvent::class)
class SetLevel : EventSubscriber<DeveloperCommandEvent> {

    companion object {
        private val COMMAND_NAMES = setOf("setlevel", "level", "skill")

        private val SKILL_NAMES = listOf(
            "Attack",
            "Defence",
            "Strength",
            "Hitpoints",
            "Ranged",
            "Prayer",
            "Magic",
            "Cooking",
            "Woodcutting",
            "Fletching",
            "Fishing",
            "Firemaking",
            "Crafting",
            "Smithing",
            "Mining",
            "Herblore",
            "Agility",
            "Thieving",
            "Slayer",
            "Farming",
            "Runecrafting"
        )

        private val SKILL_IDS_BY_NAME = mapOf(
            "attack" to Constants.ATTACK,
            "att" to Constants.ATTACK,
            "atk" to Constants.ATTACK,
            "defence" to Constants.DEFENCE,
            "defense" to Constants.DEFENCE,
            "def" to Constants.DEFENCE,
            "strength" to Constants.STRENGTH,
            "str" to Constants.STRENGTH,
            "hitpoints" to Constants.HITPOINTS,
            "hitpoint" to Constants.HITPOINTS,
            "hp" to Constants.HITPOINTS,
            "ranged" to Constants.RANGED,
            "range" to Constants.RANGED,
            "rng" to Constants.RANGED,
            "prayer" to Constants.PRAYER,
            "pray" to Constants.PRAYER,
            "magic" to Constants.MAGIC,
            "mage" to Constants.MAGIC,
            "cooking" to Constants.COOKING,
            "cook" to Constants.COOKING,
            "woodcutting" to Constants.WOODCUTTING,
            "wc" to Constants.WOODCUTTING,
            "fletching" to Constants.FLETCHING,
            "fletch" to Constants.FLETCHING,
            "fishing" to Constants.FISHING,
            "fish" to Constants.FISHING,
            "firemaking" to Constants.FIREMAKING,
            "fm" to Constants.FIREMAKING,
            "crafting" to Constants.CRAFTING,
            "craft" to Constants.CRAFTING,
            "smithing" to Constants.SMITHING,
            "smith" to Constants.SMITHING,
            "mining" to Constants.MINING,
            "mine" to Constants.MINING,
            "herblore" to Constants.HERBLORE,
            "herb" to Constants.HERBLORE,
            "agility" to Constants.AGILITY,
            "agil" to Constants.AGILITY,
            "thieving" to Constants.THIEVING,
            "thief" to Constants.THIEVING,
            "slayer" to Constants.SLAYER,
            "slay" to Constants.SLAYER,
            "farming" to Constants.FARMING,
            "farm" to Constants.FARMING,
            "runecrafting" to Constants.RUNECRAFTING,
            "runecraft" to Constants.RUNECRAFTING,
            "rc" to Constants.RUNECRAFTING
        )

        private fun resolveSkillId(rawSkill: String): Int? {
            val numeric = rawSkill.toIntOrNull()
            if (numeric != null) {
                return if (numeric in SKILL_NAMES.indices) numeric else null
            }
            val normalized = rawSkill.lowercase().replace(" ", "").replace("_", "").replace("-", "")
            return SKILL_IDS_BY_NAME[normalized]
        }
    }

    override fun test(event: DeveloperCommandEvent): Boolean =
        COMMAND_NAMES.contains(event.name.lowercase())

    override fun subscribe(context: EventContext, player: Player?, event: DeveloperCommandEvent) {
        if (player == null) return

        context.breakSubscriberChain()

        val arguments = event.arguments
        if (arguments.size < 2) {
            player.packetSender.sendMessage("Usage: ::setlevel <skillId|skillName> <level>")
            player.packetSender.sendMessage("Examples: ::setlevel 1 99 or ::setlevel attack 99")
            return
        }

        val level = arguments.last().toIntOrNull()
        if (level == null) {
            player.packetSender.sendMessage("Usage: ::setlevel <skillId|skillName> <level>")
            return
        }

        val rawSkill = arguments.dropLast(1).joinToString(" ")
        val skillId = resolveSkillId(rawSkill)
        if (skillId == null) {
            player.packetSender.sendMessage("Unknown skill '$rawSkill'. Valid IDs: 0-${SKILL_NAMES.lastIndex} (e.g. attack, hitpoints, herblore, rc).")
            return
        }

        val clampedLevel = level.coerceIn(1, 99)
        player.playerXP[skillId] = PlayerAssistant.getXPForLevel(clampedLevel) + 5
        player.playerLevel[skillId] = PlayerAssistant.getLevelForXP(player.playerXP[skillId])
        player.playerAssistant.refreshSkill(skillId)
        player.playerAssistant.levelUp(skillId)
        player.packetSender.sendMessage("Set your ${SKILL_NAMES[skillId]} level to $clampedLevel.")
    }
}
