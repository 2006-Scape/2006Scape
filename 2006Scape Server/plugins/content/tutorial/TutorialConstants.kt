package plugin.content.tutorial

import com.rs2.Constants
import com.rs2.event.CycleEvent
import com.rs2.event.CycleEventContainer
import com.rs2.event.CycleEventHandler
import com.rs2.game.players.Player
import com.rs2.world.Boundary

/**
 * Shared constants and state helpers for the Tutorial Island plugin suite.
 */
object TutorialConstants {
    const val PLUGIN_ID = "tutorial_island"
    const val STAGE_KEY = "stage"
    const val SHRIMP_BURNED_KEY = "shrimp_burned"
    const val WAITING_PROMPT_KEY = "waiting_prompt"
    const val SPLASHED_WIND_STRIKE_KEY = "splashed_wind_strike"
    const val CAN_WALK_KEY = "can_walk"
    const val CLOSE_INTERFACE_KEY = "close_interface"

    // Authentic 2006 RS2 Tutorial Island varp 281 progression stages (0..1000)
    const val STAGE_APPEARANCE = 0
    const val STAGE_START = 1
    const val STAGE_OPEN_WRENCH = 2
    const val STAGE_OPEN_WRENCH_DONE = 3
    const val STAGE_LEAVE_GUIDE_HOUSE = 7
    const val STAGE_MOVING_AROUND = 10
    const val STAGE_OPEN_BACKPACK = 20
    const val STAGE_CHOP_TREE = 30
    const val STAGE_LIGHT_FIRE = 40
    const val STAGE_OPEN_SKILLS_TAB = 50
    const val STAGE_SURVIVAL_EXPERT_COOK = 60
    const val STAGE_FISH_SHRIMP = 70
    const val STAGE_COOK_SHRIMP = 80
    const val STAGE_LEAVE_SURVIVAL_AREA = 90
    const val STAGE_FIND_MASTER_CHEF = 120
    const val STAGE_MAKE_DOUGH = 130
    const val STAGE_BAKE_BREAD = 140
    const val STAGE_OPEN_MUSIC_TAB = 150
    const val STAGE_LEAVE_CHEF_HOUSE = 160
    const val STAGE_OPEN_EMOTES_TAB = 170
    const val STAGE_PERFORM_EMOTE = 180
    const val STAGE_TURN_RUN_ON = 190
    const val STAGE_RUN_TO_QUEST_GUIDE = 200
    const val STAGE_OPEN_QUEST_TAB = 210
    const val STAGE_CLICK_QUEST_TAB = 220
    const val STAGE_TALK_QUEST_GUIDE_AGAIN = 230
    const val STAGE_DESCEND_LADDER = 240
    const val STAGE_MEET_MINING_INSTRUCTOR = 250
    const val STAGE_PROSPECT_TIN = 260
    const val STAGE_PROSPECT_COPPER = 270
    const val STAGE_PROSPECT_TIN_AFTER_COPPER = 280
    const val STAGE_TALK_MINING_AFTER_PROSPECT = 290
    const val STAGE_MINE_TIN = 300
    const val STAGE_MINE_COPPER = 310
    const val STAGE_MINE_TIN_AFTER_COPPER = 315
    const val STAGE_SMELT_BRONZE = 320
    const val STAGE_TALK_MINING_AFTER_SMELT = 330
    const val STAGE_SMITH_DAGGER = 340
    const val STAGE_OPEN_COMBAT_GATE = 360
    const val STAGE_TALK_COMBAT_INSTRUCTOR = 370
    const val STAGE_OPEN_WORN_EQUIPMENT = 390
    const val STAGE_EQUIP_DAGGER = 400
    const val STAGE_TALK_COMBAT_SWORD_SHIELD = 410
    const val STAGE_EQUIP_SWORD_SHIELD = 420
    const val STAGE_OPEN_COMBAT_TAB = 430
    const val STAGE_ATTACK_RAT_MELEE = 440
    const val STAGE_RAT_MELEE_KILLED = 470
    const val STAGE_ATTACK_RAT_RANGED = 480
    const val STAGE_CLIMB_BANK_LADDER = 500
    const val STAGE_USE_BANK_BOOTH = 510
    const val STAGE_LEAVE_BANK_FOR_FINANCIAL = 520
    const val STAGE_FINANCIAL_ADVISOR = 530
    const val STAGE_EXIT_FINANCIAL = 540
    const val STAGE_GO_TO_CHAPEL = 550
    const val STAGE_OPEN_PRAYER_TAB = 560
    const val STAGE_PRAY_AT_ALTAR = 570
    const val STAGE_OPEN_FRIENDS_TAB = 580
    const val STAGE_OPEN_IGNORE_TAB = 590
    const val STAGE_TALK_BROTHER_BRACE_AGAIN = 600
    const val STAGE_EXIT_CHAPEL = 605
    const val STAGE_GO_TO_MAGIC_INSTRUCTOR = 610
    const val STAGE_OPEN_MAGIC_TAB = 620
    const val STAGE_TALK_MAGIC_INSTRUCTOR = 640
    const val STAGE_CAST_WIND_STRIKE = 650
    const val STAGE_TALK_MAGIC_FINISH = 670
    const val STAGE_COMPLETE = 1000
    const val LEGACY_STAGE_COMPLETE = 36

    // Varps
    const val VARP_TUTORIAL_PROGRESS = 281
    const val VARP_TUTORIAL_PROGRESS_BAR = 406

    private const val VARP_406_START = 0
    private const val VARP_406_SURVIVAL = 2
    private const val VARP_406_SHRIMP = 4
    private const val VARP_406_CHEF = 5
    private const val VARP_406_BREAD = 6
    private const val VARP_406_QUEST = 8
    private const val VARP_406_MINING = 9
    private const val VARP_406_COMBAT = 11
    private const val VARP_406_BANK = 13
    private const val VARP_406_FINANCIAL = 14
    private const val VARP_406_PRAYER = 15
    private const val VARP_406_FRIENDS = 16
    private const val VARP_406_MAGIC = 17
    private const val VARP_406_COMPLETE = 20

    // Interfaces & chatboxes
    const val INTERFACE_NONE = -1
    const val INTERFACE_TUTORIAL_PROGRESS = 8680
    const val INTERFACE_TUTORIAL_PROGRESS_TEXT = 12224
    const val INTERFACE_TUTORIAL_BANNER = 12227
    private const val PROGRESS_PERCENT_PER_STEP = 5
    private const val REMINDER_EVENT_ID = 2810
    private const val REMINDER_DELAY_TICKS = 500
    private const val TUT_CAVE_MIN_X = 3060
    private const val TUT_CAVE_MAX_X = 3125
    private const val TUT_CAVE_MIN_Y = 9485
    private const val TUT_CAVE_MAX_Y = 9530
    const val CHATBOX_TUTORIAL_TEXT = 6180
    const val CHATBOX_TUTORIAL_CLOSE = 6179
    const val INTERFACE_COOK_AMOUNT = 1743
    const val INTERFACE_COOK_ITEM_MODEL = 13716
    const val INTERFACE_COOK_ITEM_NAME = 13717
    const val INTERFACE_COOK_ZOOM = 190
    const val BUTTON_COOK_1 = 53152
    const val BUTTON_COOK_5 = 53151
    const val BUTTON_COOK_10 = 53150
    const val BUTTON_COOK_ALL = 53149
    const val BUTTON_RUN_OFF = 152
    const val BUTTON_RUN_ON = 153
    const val BUTTON_RUN_ORB = 74192
    const val SPELL_WIND_STRIKE_INDEX = 0
    const val SIDEBAR_COMBAT = 0
    const val FLASH_COMBAT_TAB = 0
    const val SIDEBAR_SKILLS = 1
    const val INTERFACE_SKILLS = 3917
    const val FLASH_SKILLS_TAB = -1
    const val SIDEBAR_QUEST = 2
    const val INTERFACE_QUEST = 638
    const val FLASH_QUEST_TAB = -2
    const val SIDEBAR_BACKPACK = 3
    const val INTERFACE_BACKPACK = 3213
    const val FLASH_BACKPACK_TAB = -3
    const val SIDEBAR_EQUIPMENT = 4
    const val INTERFACE_EQUIPMENT = 1644
    const val FLASH_EQUIPMENT_TAB = -4
    const val SIDEBAR_PRAYER = 5
    const val INTERFACE_PRAYER = 5608
    const val FLASH_PRAYER_TAB = -5
    const val SIDEBAR_MAGIC = 6
    const val INTERFACE_MAGIC = 1151
    const val FLASH_MAGIC_TAB = -6
    const val SIDEBAR_FRIENDS = 8
    const val INTERFACE_FRIENDS = 5065
    const val FLASH_FRIENDS_TAB = -8
    const val SIDEBAR_IGNORE = 9
    const val SIDEBAR_WRENCH = 11
    const val INTERFACE_WRENCH = 904
    const val FLASH_WRENCH_TAB = -11
    const val SIDEBAR_EMOTES = 12
    const val INTERFACE_EMOTES = 147
    const val FLASH_EMOTES_TAB = -12
    const val SIDEBAR_MUSIC = 13
    const val INTERFACE_MUSIC = 962
    const val FLASH_MUSIC_TAB = -13
    const val INTERFACE_IGNORE_LIST = 5715
    const val FLASH_IGNORE_TAB = -9
    const val INTERFACE_CHARACTER_DESIGN = 3559
    const val DIALOGUE_VARIABLE_XP_RATE = 10001
    const val TAB_CLICK_PACKET_LENGTH = 1

    // Animations, sounds, and skill indices
    const val ANIM_CLIMB_LADDER = 828
    const val ANIM_PRAY = 645
    const val ANIM_COOK_FIRE = 897
    const val ANIM_COOK_RANGE = 896
    const val ANIM_SMELT = 899
    const val SOUND_SMELT = 352
    const val SOUND_VOLUME_FULL = 100
    const val SOUND_DELAY_NONE = 0
    const val SOUND_DELAY_SHORT = 1
    const val COOKING_SHRIMP_XP = 30
    const val COOKING_BREAD_XP = 40
    const val COOKING_SHRIMP_LEVEL = 1
    const val COOKING_GAUNTLETS_BONUS = 8
    const val COOKING_MAX_RANDOM_CHANCE = 5
    const val COOKING_CYCLE_TICKS = 4
    const val SKILL_PROP_ITEM_ID = 0
    const val SKILL_PROP_XP = 1
    const val SKILL_PROP_LEVEL = 2
    const val SKILL_PROP_BURNT_ID = 3
    const val SKILL_PROP_COOKED_ID = 4
    const val SKILL_PROP_OBJECT_ID = 5
    const val SKILL_PROP_CHANCE = 6
    const val SKILL_PROP_COUNT = 6

    // Hint arrows & headicons
    const val HINT_ARROW_POSITION = 2
    const val HINT_ARROW_WEST = 3
    const val HINT_ARROW_EAST = 4
    const val HINT_ARROW_SOUTH = 5
    const val DOOR_ARROW_HEIGHT = 120
    const val TREE_ARROW_HEIGHT = 120
    const val RANGE_ARROW_HEIGHT = 55
    const val FURNACE_ARROW_HEIGHT = 80
    const val ANVIL_ARROW_HEIGHT = 50
    const val BANK_ARROW_HEIGHT = 65
    const val GUIDE_NPC_INDEX = 1
    const val SURVIVAL_EXPERT_NPC_INDEX = 2
    const val HEADICON_CHEF_INDEX = 3
    const val HEADICON_QUEST_INDEX = 4
    const val HEADICON_MINING_INDEX = 5
    const val HEADICON_COMBAT_INDEX = 6
    const val HEADICON_FINANCIAL_INDEX = 7
    const val HEADICON_PRAYER_INDEX = 8
    const val HEADICON_MAGIC_INDEX = 9
    const val HEADICON_RAT_INDEX = 13
    const val HEADICON_CHICKEN_INDEX = 20
    const val HEADICON_UNUSED = 0

    // Dialogues
    const val DIALOGUE_BANK_BOOTH = 1013
    const val DIALOGUE_NPC_BANKER = 494
    const val DIALOGUE_NPC_NONE = -1
    const val ITEM_CHAT_ZOOM = 150
    const val ITEM_CHAT_ZOOM_LARGE = 300
    const val DIALOGUE_NEXT_NONE = 0

    // Coordinates
    const val GROUND_HEIGHT = 0
    const val TUTORIAL_SPAWN_X = 3094
    const val TUTORIAL_SPAWN_Y = 3107
    const val GUIDE_DOOR_X = 3097
    const val GUIDE_DOOR_Y = 3107
    const val GUIDE_DOOR_ARROW_X = 3097
    const val GUIDE_DOOR_ARROW_Y = 3107
    const val TREE_ARROW_X = 3100
    const val TREE_ARROW_Y = 3095
    const val FISHING_SPOT_ARROW_X = 3101
    const val FISHING_SPOT_ARROW_Y = 3092
    const val SURVIVAL_GATE_ARROW_X = 3089
    const val SURVIVAL_GATE_ARROW_Y = 3092
    const val CHEF_ENTER_ARROW_X = 3078
    const val CHEF_ENTER_ARROW_Y = 3084
    const val CHEF_ENTER_DOOR_X = 3079
    const val CHEF_ENTER_DOOR_Y = 3084
    const val CHEF_DOOR_ARROW_X = 3073
    const val CHEF_DOOR_ARROW_Y = 3090
    const val CHEF_EXIT_ARROW_X = 3072
    const val CHEF_EXIT_ARROW_Y = 3090
    const val RANGE_ARROW_X = 3075
    const val RANGE_ARROW_Y = 3081
    const val QUEST_DOOR_X = 3086
    const val QUEST_DOOR_Y = 3126
    const val QUEST_DOOR_ARROW_X = 3086
    const val QUEST_DOOR_ARROW_Y = 3126
    const val QUEST_NPC_ARROW_X = 3088
    const val QUEST_NPC_ARROW_Y = 3119
    const val MINING_ROCK_ARROW_X = 3076
    const val MINING_ROCK_ARROW_Y = 9504
    const val COPPER_ROCK_ARROW_X = 3086
    const val COPPER_ROCK_ARROW_Y = 9501
    const val FURNACE_ARROW_X = 3079
    const val FURNACE_ARROW_Y = 9496
    const val ANVIL_ARROW_X = 3083
    const val ANVIL_ARROW_Y = 9499
    const val MINE_LADDER_DEST_X = 3088
    const val MINE_LADDER_DEST_Y = 9520
    const val COMBAT_GATE_ARROW_X = 3094
    const val COMBAT_GATE_ARROW_Y = 9503
    const val COMBAT_GATE_Y_SOUTH = 9502
    const val COMBAT_GATE_Y_NORTH = 9503
    const val COMBAT_GATE_OPEN_X = 3095
    const val RAT_GATE_X = 3111
    const val RAT_GATE_OPEN_X = 3110
    const val RAT_GATE_ARROW_X = 3111
    const val RAT_GATE_ARROW_Y = 9518
    const val RAT_GATE_Y_NORTH = 9519
    const val BANK_LADDER_ARROW_X = 3111
    const val BANK_LADDER_ARROW_Y = 9525
    const val BANK_LADDER_DEST_X = 3111
    const val BANK_LADDER_DEST_Y = 3125
    const val BANK_BOOTH_ARROW_X = 3122
    const val BANK_BOOTH_ARROW_Y = 3124
    const val BANK_DOOR_ARROW_X = 3125
    const val BANK_DOOR_ARROW_Y = 3124
    const val BANK_DOOR_X = 3124
    const val BANK_DOOR_Y = 3124
    const val FINANCIAL_DOOR_X = 3129
    const val FINANCIAL_DOOR_Y = 3124
    const val CHAPEL_DOOR_X_EAST = 3129
    const val CHAPEL_DOOR_X_WEST = 3128
    const val MAGE_DOOR_X = 3122
    const val MAGE_DOOR_Y = 3103
    const val LUMBRIDGE_SPAWN_X = 3233
    const val LUMBRIDGE_SPAWN_Y = 3229

    // Player defaults
    const val AUTO_RETALIATE_ON = 1

    fun getStage(player: Player): Int {
        val stored = player.pluginData.getInt(PLUGIN_ID, STAGE_KEY, -1)
        val stage = if (stored >= 0) stored else player.tutorialProgress
        return if (stage == LEGACY_STAGE_COMPLETE) STAGE_COMPLETE else stage
    }

    fun setStage(player: Player, stage: Int) {
        setWaitingPrompt(player, false)
        player.pluginData.putInt(PLUGIN_ID, STAGE_KEY, stage)
        player.tutorialProgress = stage
        syncTutorialVarps(player, stage)
    }

    fun setWaitingPrompt(player: Player, waiting: Boolean) {
        player.pluginData.putInt(PLUGIN_ID, WAITING_PROMPT_KEY, if (waiting) 1 else 0)
    }

    fun isWaitingPrompt(player: Player): Boolean =
        player.pluginData.getInt(PLUGIN_ID, WAITING_PROMPT_KEY, 0) == 1

    fun setSplashedWindStrike(player: Player, splashed: Boolean) {
        player.pluginData.putInt(PLUGIN_ID, SPLASHED_WIND_STRIKE_KEY, if (splashed) 1 else 0)
    }

    fun completeTutorialToLumbridge(player: Player) {
        setStage(player, STAGE_COMPLETE)
        player.canWalkTutorial = true
        player.packetSender.chatbox(INTERFACE_NONE)
        val dialogue = player.dialogueFactory
        dialogue.clear()
        dialogue.sendStatement(
            "Welcome to Lumbridge! To get more help, simply click on the",
            "Lumbridge Guide or one of the Tutors - these can be found by",
            "looking for the question mark icon on your mini-map. If you find",
            "you are lost at any time, look for a signpost."
        ).onAction {
            openLumbridgePostWalk(player)
        }.execute()
    }

    fun openLumbridgePostWalk(player: Player) {
        player.dialogueFactory.clear()
        player.nextChat = DIALOGUE_NEXT_NONE
        player.packetSender.chatbox(INTERFACE_NONE)
        if (Constants.VARIABLE_XP_RATE) {
            player.closeTutorialInterface = Constants.TUTORIAL_ISLAND
            player.dialogueHandler.sendDialogues(DIALOGUE_VARIABLE_XP_RATE, DIALOGUE_NPC_NONE)
        } else {
            player.closeTutorialInterface = true
            if (!Constants.TUTORIAL_ISLAND) {
                player.canChangeAppearance = true
                player.packetSender.showInterface(INTERFACE_CHARACTER_DESIGN)
            } else {
                player.packetSender.closeAllWindows()
            }
        }
    }

    fun syncTutorialVarps(player: Player, stage: Int) {
        val barStep = stageToVarp406(stage)
        CycleEventHandler.getSingleton().stopEvents(player, REMINDER_EVENT_ID)
        player.packetSender.sendConfig(VARP_TUTORIAL_PROGRESS, stage)
        player.packetSender.sendConfig(VARP_TUTORIAL_PROGRESS_BAR, barStep)
        if (stage < STAGE_COMPLETE && Constants.TUTORIAL_ISLAND && isOnTutorialIsland(player)) {
            player.packetSender.walkableInterface(INTERFACE_TUTORIAL_PROGRESS)
            player.packetSender.sendHideInterfaceLayer(INTERFACE_TUTORIAL_BANNER, true)
            player.packetSender.sendString("${barStep * PROGRESS_PERCENT_PER_STEP}% Done", INTERFACE_TUTORIAL_PROGRESS_TEXT)
            if (stage >= STAGE_START) {
                CycleEventHandler.getSingleton().addEvent(REMINDER_EVENT_ID, player, object : CycleEvent() {
                    override fun execute(container: CycleEventContainer) {
                        if (!player.disconnected && getStage(player) == stage) {
                            player.packetSender.sendHideInterfaceLayer(INTERFACE_TUTORIAL_BANNER, false)
                        }
                        container.stop()
                    }

                    override fun stop() {}
                }, REMINDER_DELAY_TICKS)
            }
        } else {
            player.packetSender.walkableInterface(INTERFACE_NONE)
        }
    }

    private fun stageToVarp406(stage: Int): Int = when {
        stage <= STAGE_OPEN_WRENCH_DONE -> VARP_406_START
        stage <= STAGE_SURVIVAL_EXPERT_COOK -> VARP_406_SURVIVAL
        stage <= STAGE_COOK_SHRIMP -> VARP_406_SHRIMP
        stage <= STAGE_FIND_MASTER_CHEF -> VARP_406_CHEF
        stage <= STAGE_BAKE_BREAD -> VARP_406_BREAD
        stage <= STAGE_RUN_TO_QUEST_GUIDE -> VARP_406_QUEST
        stage <= STAGE_MINE_TIN_AFTER_COPPER -> VARP_406_MINING
        stage <= STAGE_OPEN_COMBAT_TAB -> VARP_406_COMBAT
        stage <= STAGE_USE_BANK_BOOTH -> VARP_406_BANK
        stage <= STAGE_LEAVE_BANK_FOR_FINANCIAL -> VARP_406_FINANCIAL
        stage <= STAGE_PRAY_AT_ALTAR -> VARP_406_PRAYER
        stage <= STAGE_TALK_BROTHER_BRACE_AGAIN -> VARP_406_FRIENDS
        stage < STAGE_COMPLETE -> VARP_406_MAGIC
        else -> VARP_406_COMPLETE
    }

    fun isOnTutorialIsland(player: Player): Boolean =
        Boundary.isIn(player, Boundary.TUTORIAL) ||
            (player.absX in TUT_CAVE_MIN_X..TUT_CAVE_MAX_X && player.absY in TUT_CAVE_MIN_Y..TUT_CAVE_MAX_Y)

    fun isCompleted(player: Player): Boolean = getStage(player) >= STAGE_COMPLETE

    fun inTutorial(player: Player): Boolean = getStage(player) < STAGE_COMPLETE

    fun showTutorialChatbox(
        player: Player,
        line1: String,
        line2: String,
        line3: String,
        line4: String,
        title: String
    ) {
        player.dialogueHandler.chatboxText(line1, line2, line3, line4, title)
        player.packetSender.chatbox(CHATBOX_TUTORIAL_CLOSE)
    }

    /**
     * Displays the canonical chatbox prompt for a Tutorial Island stage.
     * Used both when entering a stage and when restoring it on login/walk.
     */
    fun showStageChatbox(player: Player, stage: Int, openChatbox: Boolean = true) {
        val display: (String, String, String, String, String) -> Unit = { l1, l2, l3, l4, title ->
            if (openChatbox) {
                showTutorialChatbox(player, l1, l2, l3, l4, title)
            } else {
                player.dialogueHandler.chatboxText(l1, l2, l3, l4, title)
            }
        }
        when (stage) {
            STAGE_START -> display(
                "To start the tutorial use your left mouse button to click on the",
                "${Constants.SERVER_NAME} Guide in this room. He is indicated by a flashing",
                "yellow arrow above his head. If you can't see him, use your",
                "keyboard's arrow keys to rotate the view.",
                "@blu@Getting started"
            )
            STAGE_OPEN_WRENCH -> display(
                "Please click on the flashing wrench icon found at the bottom",
                "right of your screen. This will display your player controls.",
                "",
                "",
                "Player controls"
            )
            STAGE_OPEN_WRENCH_DONE -> display(
                "On the side panel you can now see a variety of options from",
                "changing your graphic settings and audio and music volume",
                "to selecting whether your player should accept help from",
                "other players. Don't worry about these too much for now.",
                "@blu@Player controls"
            )
            STAGE_LEAVE_GUIDE_HOUSE -> display(
                "You can interact with many items of scenery by simply clicking",
                "on them. Right clicking will also give more options. Feel free to",
                "try it with the things in this room, then click on the door",
                "indicated with the yellow arrow to go through to the next instructor.",
                "Interacting with scenery"
            )
            STAGE_MOVING_AROUND -> display(
                "Follow the path to find the next instructor. Clicking on the",
                "ground will walk you to that point. Talk to the Survival Expert by",
                "the pond to continue the tutorial. Remember you can rotate",
                "the view by pressing the arrow keys.",
                "Moving around"
            )
            STAGE_OPEN_BACKPACK -> display(
                "Click on the flashing backpack icons to the right hand side of",
                "the main window to view your inventory. Your inventory is a list",
                "of everything you have in your backpack.",
                "",
                "Viewing the items that you were given"
            )
            STAGE_CHOP_TREE -> display(
                "You can click on the backpack icon at any time to view the",
                "items that you currently have in your inventory. You will see",
                "that you now have an axe in your inventory. Use this to get",
                "some logs by clicking on one of the trees in the area.",
                "Cut down a tree"
            )
            STAGE_LIGHT_FIRE -> display(
                "Well done! You managed to cut some logs from the tree! Next,",
                "use the tinderbox in your inventory to light the logs.",
                "First click on the tinderbox to use it.",
                "Then click on the logs in your inventory to light them.",
                "Making a fire"
            )
            STAGE_OPEN_SKILLS_TAB -> display(
                "Click on the flashing bar graph icon near the inventory button",
                "to see your skill stats.",
                "",
                "",
                "You gained some experience."
            )
            STAGE_SURVIVAL_EXPERT_COOK -> display(
                "Here you will see how good your skills are. As you move your",
                "mouse over any of the icons in this panel, the small yellow",
                "popup box will show you the exact amount of experience you",
                "have and how much is needed. Speak to the instructor to continue.",
                "These are your stats."
            )
            STAGE_FISH_SHRIMP -> display(
                "Click on the sparkling fishing spot indicated by the flashing",
                "arrow. Remember, you can check your inventory by clicking the",
                "backpack icon.",
                "",
                "Catch some Shrimp"
            )
            STAGE_COOK_SHRIMP -> display(
                "Now right click on the shrimp and select the use option. Next",
                "left click on the fire you just lit. If while doing this you look",
                "in the top left of the screen, you will see the instruction",
                "that you're giving your character.",
                "Cooking your shrimp."
            )
            STAGE_LEAVE_SURVIVAL_AREA -> display(
                "If you'd like a recap on anything you've learnt so far, speak to",
                "the Survival Expert. You can now move on to the next",
                "instructor. Click on the gate shown and follow the path.",
                "Remember, you can move the camera with the arrow keys.",
                "Well done, you've just cooked your first ${Constants.SERVER_NAME} meal"
            )
            STAGE_FIND_MASTER_CHEF -> display(
                "Follow the path until you get to the door with the yellow arrow",
                "above it. Click on the door to open it. Notice the mini-map in",
                "the top right, this shows a top down view of the area around",
                "you. This can also be used for navigation.",
                "Find your next instructor."
            )
            STAGE_MAKE_DOUGH -> display(
                "This is the base for many of the meals. To make dough we must",
                "mix flour and water. First right click the bucket of water and",
                "select use, then left click on the pot of flour.",
                "",
                "Making dough"
            )
            STAGE_BAKE_BREAD -> display(
                "Now you have made dough, you can cook it. To cook the dough",
                "use it with the range shown by the arrow. If you lose your",
                "dough, talk to Leo - he will give you more ingredients.",
                "",
                "Cooking dough"
            )
            STAGE_OPEN_MUSIC_TAB -> display(
                "Well done! Your first loaf of bread. As you gain experience in",
                "Cooking you will be able to make other things like pies, cakes",
                "and even kebabs. Now you've got the hang of cooking, let's",
                "move on. Click on the flashing icon in the bottom right.",
                "Cooking dough"
            )
            STAGE_LEAVE_CHEF_HOUSE -> display(
                "From this interface you can control the music that is played.",
                "As you explore the world, more of the tunes will become",
                "unlocked. Once you've examined this menu use the next door",
                "to continue. If you need a recap, talk to the Master Chef.",
                "The music player"
            )
            STAGE_OPEN_EMOTES_TAB -> display(
                "",
                "Now, how about showing some feelings? You will see a flashing",
                "icon in the shape of a person. Click on that to access your",
                "emotes.",
                "Emotes"
            )
            STAGE_PERFORM_EMOTE -> display(
                "For those situations where words don't quite describe how you",
                "feel, try an emote. Go ahead, try one out! You might notice",
                "that some of the emotes are grey and cannot be used now.",
                "As you progress further into the game you'll gain more.",
                "Emotes"
            )
            STAGE_TURN_RUN_ON -> display(
                "It's only a short distance to the next guide.",
                "Why not try running there? To do this, click on the",
                "run button at the top of the Player controls panel.",
                "",
                "Running"
            )
            STAGE_RUN_TO_QUEST_GUIDE -> display(
                "Now that you have the run button turned on, follow the path",
                "until you come to the end. You may notice that the numbers on",
                "the button goes down. This is your run energy. If your run",
                "energy reaches zero, you'll stop running.",
                "Run to the next guide"
            )
            STAGE_OPEN_QUEST_TAB -> display(
                "Talk with the Quest Guide.",
                "",
                "He will tell you all about quests.",
                "",
                ""
            )
            STAGE_CLICK_QUEST_TAB -> display(
                "Open the Quest Journal.",
                "",
                "Click on the flashing icon next to your inventory.",
                "",
                ""
            )
            STAGE_TALK_QUEST_GUIDE_AGAIN -> display(
                "",
                "This is your Quest Journal, a list of all the quests in the game.",
                "Talk to the Quest Guide again for an explanation.",
                "",
                "Your Quest Journal"
            )
            STAGE_DESCEND_LADDER -> display(
                "",
                "It's time to enter some caves. Click on the ladder to go down to",
                "the next area.",
                "",
                "Moving on"
            )
            STAGE_MEET_MINING_INSTRUCTOR -> display(
                "Next let's get you a weapon or more to the point, you can",
                "make your first weapon yourself. Don't panic, the Mining",
                "Instructor will help you. Talk to him and he'll tell you all about it.",
                "",
                "Mining and Smithing"
            )
            STAGE_PROSPECT_TIN -> display(
                "To prospect a mineable rock, just right click it and select the",
                "'prospect rock' option. This will tell you the type of ore you can",
                "mine from it. Try it now on one of the rocks indicated.",
                "",
                "Prospecting"
            )
            STAGE_PROSPECT_COPPER -> display(
                "",
                "So now you know there's tin in the grey rocks. Try prospecting",
                "the brown ones next.",
                "",
                "It's tin"
            )
            STAGE_PROSPECT_TIN_AFTER_COPPER -> display(
                "",
                "So now you know there's copper in the brown rocks. Try prospecting",
                "the grey ones next.",
                "",
                "It's copper"
            )
            STAGE_TALK_MINING_AFTER_PROSPECT -> display(
                "Talk to the Mining Instructor to find out about these types of",
                "ore and how you can mine them. He'll even give you the",
                "required tools.",
                "",
                "It's copper"
            )
            STAGE_MINE_TIN -> display(
                "It's quite simple really. All you need to do is right click on the",
                "rock and select 'mine'. You can only mine when you have a",
                "pickaxe. So give a try: first mine one tin ore.",
                "",
                "Mining"
            )
            STAGE_MINE_COPPER -> display(
                "Now you have some tin ore you must need some copper ore, then",
                "you'll have all you need to create a bronze bar. As you did before",
                "right click on the copper rock and select 'mine'.",
                "",
                "Mining"
            )
            STAGE_MINE_TIN_AFTER_COPPER -> display(
                "Now you have some copper ore you must need some tin ore, then",
                "you'll have all you need to create a bronze bar. As you did before",
                "right click on the tin rock and select 'mine'.",
                "",
                "Mining"
            )
            STAGE_SMELT_BRONZE -> display(
                "You should now have both some copper and tin ore. So let's",
                "smelt them to make a bronze bar. To do this, right click on",
                "either tin or copper ore and select use, then left click on the",
                "furnace. Try it now.",
                "Smelting"
            )
            STAGE_TALK_MINING_AFTER_SMELT -> display(
                "",
                "Speak to the Mining Instructor and he'll show you how to make",
                "it into a weapon.",
                "",
                "You've made a bronze bar!"
            )
            STAGE_SMITH_DAGGER -> display(
                "To smith you'll need a hammer - like the one you were given by",
                "Dezzick - access to an anvil like the one with the arrow over it",
                "and enough metal bars to make what you are trying to smith.",
                "",
                "Smithing"
            )
            STAGE_OPEN_COMBAT_GATE -> display(
                "So let's move on. Go through the gates shown by the arrow.",
                "Remember you may need to move the camera to see your",
                "surroundings. Speak to the guide for a recap at any time.",
                "",
                "You've finished in this area"
            )
            STAGE_TALK_COMBAT_INSTRUCTOR -> display(
                "In this area you will find out about combat with swords and",
                "bows. Speak to the guide and he will tell you all about it.",
                "",
                "",
                "Combat"
            )
            STAGE_OPEN_WORN_EQUIPMENT -> display(
                "",
                "You now have access to a new interface. Click on the flashing",
                "icon of a man the one to the right of your backpack icon.",
                "",
                "Wielding weapons"
            )
            STAGE_EQUIP_DAGGER -> display(
                "You can see what items you are wearing in the worn inventory",
                "to the left of the screen with their combined statistics on the",
                "right. Let's add something. Left click your dagger to 'wield' it.",
                "",
                "Worn interface"
            )
            STAGE_TALK_COMBAT_SWORD_SHIELD -> display(
                "Clothes, armour, weapons and many other items are equipped",
                "like this. You can unequip items by clicking on the item in the",
                "worn inventory. You can close this window by clicking on the",
                "small x. Speak to the Combat Instructor to continue.",
                "You're now holding your dagger"
            )
            STAGE_EQUIP_SWORD_SHIELD -> display(
                "In your worn inventory panel, right click on the dagger and",
                "select the remove option from the drop down list. After you've",
                "unequipped the dagger, wield the sword and shield. As you",
                "pass the mouse over an item you will see its name.",
                "Unequipping items"
            )
            STAGE_OPEN_COMBAT_TAB -> display(
                "",
                "Click on the flashing crossed swords icon to see the combat",
                "interface.",
                "",
                "Combat interface"
            )
            STAGE_ATTACK_RAT_MELEE -> display(
                "From this interface you can select the type of attack your",
                "character will use. Different monsters have different",
                "weaknesses. If you hover your mouse over the buttons, you",
                "will see the type of XP you'll get. Now click the gate shown.",
                "This is your combat interface"
            )
            STAGE_RAT_MELEE_KILLED -> display(
                "",
                "Pass through the gate and talk to the Combat Instructor, he",
                "will give you your next task.",
                "",
                "Well done, you've made your first kill!"
            )
            STAGE_ATTACK_RAT_RANGED -> display(
                "Now you have a bow and some arrows. Before you can use",
                "them you'll need to equip them. Remember: to attack, right",
                "click on the monster and select attack.",
                "",
                "Rat ranging"
            )
            STAGE_CLIMB_BANK_LADDER -> display(
                "You have completed the tasks here. To move on, click on the",
                "ladder shown. If you need to go over any of what you learnt",
                "here, just talk to the Combat Instructor and he'll tell you what",
                "he can.",
                "Moving on"
            )
            STAGE_USE_BANK_BOOTH -> display(
                "Follow the path and you will come to the front of the building.",
                "This is the Bank of ${Constants.SERVER_NAME}, where you can store all your",
                "most valued items. To open your bank box just right click on an",
                "open booth indicated and select 'use'.",
                "Banking"
            )
            STAGE_LEAVE_BANK_FOR_FINANCIAL -> display(
                "You can store stuff here for safekeeping. If you die anything",
                "in your bank will be saved. To deposit something, right click it",
                "and select 'store'. Once you've had a good look, close the",
                "window and move on through the door indicated.",
                "This is your bank box"
            )
            STAGE_FINANCIAL_ADVISOR -> display(
                "The guide here will tell you all about making cash. Just click on",
                "him to hear what he's got to say.",
                "",
                "",
                "Financial advice"
            )
            STAGE_EXIT_FINANCIAL -> display(
                "",
                "Continue through the next door.",
                "",
                "",
                ""
            )
            STAGE_GO_TO_CHAPEL -> display(
                "Follow the path to the chapel and enter it.",
                "Once inside talk to the monk. He'll tell you all about the skill.",
                "",
                "",
                "Prayer"
            )
            STAGE_OPEN_PRAYER_TAB -> display(
                "",
                "Click on the flashing icon to open the Prayer menu.",
                "",
                "",
                "Your Prayer menu"
            )
            STAGE_PRAY_AT_ALTAR -> display(
                "Click on the altar in the chapel to recharge your Prayer",
                "points and learn about your friends list.",
                "",
                "",
                "Prayer Altar"
            )
            STAGE_OPEN_FRIENDS_TAB -> display(
                "You should now see another new icon. Click on the flashing",
                "icon to open your friends list.",
                "",
                "",
                "Friends list"
            )
            STAGE_OPEN_IGNORE_TAB -> display(
                "This will be explained by Brother Brace shortly, but first click",
                "on the other flashing face to the right of your screen.",
                "",
                "",
                "This is your friends list"
            )
            STAGE_TALK_BROTHER_BRACE_AGAIN -> display(
                "The two lists - friends and ignore - can be very helpful for",
                "keeping track of when your friends are online or for blocking",
                "messages from people you simply don't like. Speak with",
                "Brother Brace and he will tell you more.",
                "This is your ignore list"
            )
            STAGE_EXIT_CHAPEL -> display(
                "You're almost finished on tutorial island. Pass through the",
                "door to find the path leading to your final instructor.",
                "",
                "",
                "Your final instructor!"
            )
            STAGE_GO_TO_MAGIC_INSTRUCTOR -> display(
                "Just follow the path to the wizards house,",
                "where you will be shown how to cast spells.",
                "Just talk with the mage indicated to find out more.",
                "",
                "Your final instructor!"
            )
            STAGE_OPEN_MAGIC_TAB -> display(
                "",
                "Open up the Magic menu by clicking on the flashing icon next",
                "to the Prayer button you just learned about.",
                "",
                "Open up your final menu"
            )
            STAGE_TALK_MAGIC_INSTRUCTOR -> display(
                "",
                "This is your Magic interface. All your spells can be found",
                "here. Speak to the Magic Instructor to learn how to cast them.",
                "",
                "Your Magic menu"
            )
            STAGE_CAST_WIND_STRIKE -> display(
                "Now you have runes you should see the Wind Strike icon at the",
                "top left corner of the Magic interface. Walk over to the caged",
                "chickens, click the Wind Strike icon and then select one of",
                "the chickens to cast it on. It may take several tries.",
                "Cast Wind Strike at a chicken."
            )
            STAGE_TALK_MAGIC_FINISH -> display(
                "",
                "All you need to do is move on to the mainland. Just speak",
                "with Terrova and he'll teleport you to Lumbridge Castle.",
                "",
                "You have almost completed the tutorial!"
            )
        }
    }
}
