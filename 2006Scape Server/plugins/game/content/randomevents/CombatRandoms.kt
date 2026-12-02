package plugin.game.content.randomevents

import com.rs2.Constants
import com.rs2.game.content.StaticNpcList.EVIL_CHICKEN
import com.rs2.game.content.StaticNpcList.EVIL_CHICKEN_2464
import com.rs2.game.content.StaticNpcList.EVIL_CHICKEN_2465
import com.rs2.game.content.StaticNpcList.EVIL_CHICKEN_2466
import com.rs2.game.content.StaticNpcList.EVIL_CHICKEN_2467
import com.rs2.game.content.StaticNpcList.EVIL_CHICKEN_2468
import com.rs2.game.content.StaticNpcList.RIVER_TROLL
import com.rs2.game.content.StaticNpcList.RIVER_TROLL_392
import com.rs2.game.content.StaticNpcList.RIVER_TROLL_393
import com.rs2.game.content.StaticNpcList.RIVER_TROLL_394
import com.rs2.game.content.StaticNpcList.RIVER_TROLL_395
import com.rs2.game.content.StaticNpcList.RIVER_TROLL_396
import com.rs2.game.content.StaticNpcList.ROCK_GOLEM
import com.rs2.game.content.StaticNpcList.ROCK_GOLEM_414
import com.rs2.game.content.StaticNpcList.ROCK_GOLEM_415
import com.rs2.game.content.StaticNpcList.ROCK_GOLEM_416
import com.rs2.game.content.StaticNpcList.ROCK_GOLEM_417
import com.rs2.game.content.StaticNpcList.ROCK_GOLEM_418
import com.rs2.game.content.StaticNpcList.SHADE
import com.rs2.game.content.StaticNpcList.SHADE_426
import com.rs2.game.content.StaticNpcList.SHADE_427
import com.rs2.game.content.StaticNpcList.SHADE_428
import com.rs2.game.content.StaticNpcList.SHADE_429
import com.rs2.game.content.StaticNpcList.SHADE_430
import com.rs2.game.content.StaticNpcList.SWARM
import com.rs2.game.content.StaticNpcList.TREE_SPIRIT
import com.rs2.game.content.StaticNpcList.TREE_SPIRIT_439
import com.rs2.game.content.StaticNpcList.TREE_SPIRIT_440
import com.rs2.game.content.StaticNpcList.TREE_SPIRIT_441
import com.rs2.game.content.StaticNpcList.TREE_SPIRIT_442
import com.rs2.game.content.StaticNpcList.TREE_SPIRIT_443
import com.rs2.game.content.StaticNpcList.ZOMBIE_419
import com.rs2.game.content.StaticNpcList.ZOMBIE_420
import com.rs2.game.content.StaticNpcList.ZOMBIE_421
import com.rs2.game.content.StaticNpcList.ZOMBIE_422
import com.rs2.game.content.StaticNpcList.ZOMBIE_423
import com.rs2.game.content.StaticNpcList.ZOMBIE_424
import com.rs2.game.npcs.NpcHandler
import com.rs2.game.players.Player
import com.rs2.game.players.PlayerAssistant
import plugin.game.content.randomevents.RandomEventSupport.CombatNpcTier

object CombatRandoms {

    private val EVIL_CHICKEN_TIERS = listOf(
        CombatNpcTier(3, 10, EVIL_CHICKEN, 19, 1, 10, 10),
        CombatNpcTier(11, 20, EVIL_CHICKEN_2464, 40, 1, 30, 30),
        CombatNpcTier(21, 40, EVIL_CHICKEN_2465, 60, 2, 60, 60),
        CombatNpcTier(41, 60, EVIL_CHICKEN_2466, 80, 3, 80, 80),
        CombatNpcTier(61, 90, EVIL_CHICKEN_2467, 105, 4, 100, 100),
        CombatNpcTier(91, 138, EVIL_CHICKEN_2468, 120, 5, 120, 120)
    )

    private val RIVER_TROLL_TIERS = listOf(
        CombatNpcTier(3, 10, RIVER_TROLL, 19, 1),
        CombatNpcTier(11, 20, RIVER_TROLL_392, 40, 1),
        CombatNpcTier(21, 60, RIVER_TROLL_393, 80, 3),
        CombatNpcTier(61, 90, RIVER_TROLL_394, 105, 4),
        CombatNpcTier(91, 110, RIVER_TROLL_395, 120, 5),
        CombatNpcTier(111, 138, RIVER_TROLL_396, 150, 7)
    )

    private val ROCK_GOLEM_TIERS = listOf(
        CombatNpcTier(3, 10, ROCK_GOLEM, 19, 1),
        CombatNpcTier(11, 20, ROCK_GOLEM_414, 40, 1),
        CombatNpcTier(21, 60, ROCK_GOLEM_415, 80, 3),
        CombatNpcTier(61, 90, ROCK_GOLEM_416, 105, 4),
        CombatNpcTier(91, 110, ROCK_GOLEM_417, 120, 5),
        CombatNpcTier(111, 138, ROCK_GOLEM_418, 150, 7)
    )

    private val TREE_SPIRIT_TIERS = listOf(
        CombatNpcTier(3, 10, TREE_SPIRIT, 28, 1),
        CombatNpcTier(11, 20, TREE_SPIRIT_439, 36, 1),
        CombatNpcTier(21, 60, TREE_SPIRIT_440, 57, 3),
        CombatNpcTier(61, 90, TREE_SPIRIT_441, 90, 4),
        CombatNpcTier(91, 110, TREE_SPIRIT_442, 130, 5),
        CombatNpcTier(111, 138, TREE_SPIRIT_443, 160, 7)
    )

    private val SHADE_TIERS = listOf(
        CombatNpcTier(3, 10, SHADE, 19, 1),
        CombatNpcTier(11, 20, SHADE_426, 40, 3),
        CombatNpcTier(21, 40, SHADE_427, 60, 5),
        CombatNpcTier(41, 60, SHADE_428, 80, 8),
        CombatNpcTier(61, 90, SHADE_429, 105, 11),
        CombatNpcTier(91, 138, SHADE_430, 120, 13)
    )

    private val ZOMBIE_TIERS = listOf(
        CombatNpcTier(3, 10, ZOMBIE_419, 28, 2, 10, 10),
        CombatNpcTier(11, 20, ZOMBIE_420, 36, 4, 20, 20),
        CombatNpcTier(21, 60, ZOMBIE_421, 57, 6, 30, 30),
        CombatNpcTier(61, 90, ZOMBIE_422, 90, 8, 40, 40),
        CombatNpcTier(91, 110, ZOMBIE_423, 130, 10, 50, 50),
        CombatNpcTier(111, 138, ZOMBIE_424, 160, 12, 60, 60)
    )

    fun spawnEvilChicken(player: Player): Boolean {
        val state = RandomEventSupport.state(player)
        if (RandomEventSupport.isNpcActive(player, state.chickenNpcSlot)) return false
        val npc = RandomEventSupport.spawnScaledCombatNpc(
            player,
            EVIL_CHICKEN_TIERS,
            forceChat = "Bwuk bwuk bwuk!"
        ) ?: return false
        state.chickenNpcSlot = npc.npcId
        RandomEventSupport.resetRandomActions(player)
        return true
    }

    fun spawnRiverTroll(player: Player): Boolean {
        val state = RandomEventSupport.state(player)
        if (RandomEventSupport.isNpcActive(player, state.riverTrollNpcSlot)) return false
        val npc = RandomEventSupport.spawnScaledCombatNpc(
            player,
            RIVER_TROLL_TIERS,
            forceChat = "Fishies be mine! Leave dem fishies!",
            attackOverride = { p, _ -> p.playerLevel[Constants.ATTACK] * 2 },
            defenceOverride = { p, _ -> p.playerLevel[Constants.DEFENCE] * 2 }
        ) ?: return false
        state.riverTrollNpcSlot = npc.npcId
        RandomEventSupport.resetRandomActions(player)
        return true
    }

    fun spawnRockGolem(player: Player): Boolean {
        val state = RandomEventSupport.state(player)
        if (RandomEventSupport.isNpcActive(player, state.rockGolemNpcSlot)) return false
        val npc = RandomEventSupport.spawnScaledCombatNpc(
            player,
            ROCK_GOLEM_TIERS,
            forceChat = "Raarrrgghh! Flee human!"
        ) ?: return false
        state.rockGolemNpcSlot = npc.npcId
        RandomEventSupport.resetRandomActions(player)
        return true
    }

    fun spawnTreeSpirit(player: Player): Boolean {
        val state = RandomEventSupport.state(player)
        if (RandomEventSupport.isNpcActive(player, state.treeSpiritNpcSlot)) return false
        val npc = RandomEventSupport.spawnScaledCombatNpc(
            player,
            TREE_SPIRIT_TIERS,
            forceChat = "Leave these woods and never return!",
            attackOverride = { p, _ -> PlayerAssistant.getLevelForXP(p.playerXP[Constants.HITPOINTS]) * 2 },
            defenceOverride = { p, _ -> p.playerLevel[Constants.DEFENCE] * 2 }
        ) ?: return false
        state.treeSpiritNpcSlot = npc.npcId
        RandomEventSupport.resetRandomActions(player)
        return true
    }

    fun spawnShade(player: Player): Boolean {
        val state = RandomEventSupport.state(player)
        if (RandomEventSupport.isNpcActive(player, state.shadeNpcSlot)) return false
        val npc = RandomEventSupport.spawnScaledCombatNpc(
            player,
            SHADE_TIERS,
            attackOverride = { _, tier -> (NpcHandler.getNpcListCombat(tier.npcId) * 1.5).toInt().coerceAtLeast(10) },
            defenceOverride = { _, tier -> (NpcHandler.getNpcListCombat(tier.npcId) * 1.5).toInt().coerceAtLeast(10) }
        ) ?: return false
        state.shadeNpcSlot = npc.npcId
        RandomEventSupport.resetRandomActions(player)
        return true
    }

    fun spawnZombie(player: Player): Boolean {
        val state = RandomEventSupport.state(player)
        if (RandomEventSupport.isNpcActive(player, state.zombieNpcSlot)) return false
        val npc = RandomEventSupport.spawnScaledCombatNpc(
            player,
            ZOMBIE_TIERS,
            forceChat = "Braaaainssss!"
        ) ?: return false
        state.zombieNpcSlot = npc.npcId
        RandomEventSupport.resetRandomActions(player)
        return true
    }

    fun spawnSwarm(player: Player) {
        val hpLevel = PlayerAssistant.getLevelForXP(player.playerXP[Constants.HITPOINTS])
        val (spawnX, spawnY) = RandomEventSupport.findSpawnTile(player)
        NpcHandler.spawnNpcReturn(
            player,
            SWARM,
            spawnX,
            spawnY,
            player.heightLevel,
            0,
            1,
            2,
            hpLevel * 2,
            3 * player.combatLevel,
            true,
            false
        )
        player.autoRet = 0
    }

    fun onNpcDeath(player: Player, npcType: Int) {
        val state = RandomEventSupport.state(player)
        when (npcType) {
            in EVIL_CHICKEN..EVIL_CHICKEN_2468 -> state.chickenNpcSlot = -1
            in RIVER_TROLL..RIVER_TROLL_396 -> state.riverTrollNpcSlot = -1
            in ROCK_GOLEM..ROCK_GOLEM_418 -> state.rockGolemNpcSlot = -1
            in TREE_SPIRIT..TREE_SPIRIT_443 -> state.treeSpiritNpcSlot = -1
            in SHADE..SHADE_430 -> state.shadeNpcSlot = -1
            in ZOMBIE_419..ZOMBIE_424 -> state.zombieNpcSlot = -1
        }
    }
}
