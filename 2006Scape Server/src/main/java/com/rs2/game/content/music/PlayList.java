package com.rs2.game.content.music;

import java.util.HashMap;
import java.util.Map;
import com.rs2.game.players.Player;

public class PlayList {

	private final Player player;

	@SuppressWarnings("unused")
	private final int[] songs = { 2, 3, 12, 14, 9, 157, 76, 57, 419, 15, 18,
			327, 125, 106, 123, 177, 169, 98, 141, 36, 50, 72, 186, 151, 35,
			180, 105, 127, 62, 175, 54, 96, 8, 34, 1, 69, 537, 558, 559, 560,
			93, 143, 337, 64, 85, 65, 158, 190, 325 };

	@SuppressWarnings("unused")
	private final int[] buttons = { 41, 155, 99, 167, 296, 105, 81, 123, 2,
			170, 83, 59, 73, 63, 29, 24, 53, 71, 251, 28, 25, 66, 33, 171, 130,
			40, 187, 113, 112, 135, 183, 86, 248, 168, 84, 61, 435, 436, 437,
			434, 116, 253, 263, 47, 159, 108, 117, 199, 49 };

	@SuppressWarnings("unused")
	private final int[] configs = { 20, 21, 22, 23, 24, 25, 298, 311, 346, 414,
			464, 598, 662, 721, 906, 1009 };

	@SuppressWarnings("unused")
	private final int[] values = { 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
			0 };

	private final String[] names = {
			"Autumn Voyage", "Unknown Land", "Long Way Home", "Witching", "Kingdom",
			"Medieval", "Harmony", "Rune Essence", "Pheasant Peasant", "Workshop",
			"Horizon", "Dream", "Garden", "Expanse", "Arabian 2",
			"Adventure", "Crystal Sword", "Forever", "Barbarianism", "Arabian",
			"Al Kharid", "Fanfare", "Arrival", "Start", "Sea Shanty 2",
			"Attention", "Tomorrow", "Nightfall", "Newbie Melody", "Spirit",
			"Scape Soft", "Inspiration", "Wildwood", "Wonder", "Iban",
			"Egypt", "Dogs of War", "Food for Thought", "Malady", "Dance of Death",
			"Parade", "Down To Earth", "Faithless", "Book Of Spells", "Vision",
			"Miracle Dance", "Quest", "Heart and Mind", "Cave Background", "Talking Forest",
			"Jolly-R", "Overture", "Attack 1", "Attack 5", "Baroque",
			"Gnome Village", "Wilderness 3", "Duel Arena", "Morytania", "Wander",
			"Lightwalk", "Soundscape", "Waterfall", "Big Chords", "Jungly 2",
			"Fishing", "Shine", "Gnome King", "Gnomeball", "Harmony 2",
			"Underground", "Emotion", "Ballad Of Enchantment", "In the Manor", "Island Life",
			"Jungle Island", "Landlubber", "Mad Eadgar", "Magic Dance", "Marooned",
			"Knightly", "Monkey Madness", "Scape Sad", "Stillness", "Theme",
			"March", "Tree Spirits", "Waterlogged", "Troubled", "Village",
			"TzHaar!", "Faerie", "Scape Main", "Scape Original", "Scape Santa",
			"Scape Scared", "7th Realm", "Alone", "Ambient Jungle", "Anywhere",
			"Arabian 3", "Arabique", "Army Of Darkness", "Artistry", "Attack 2",
			"Attack 3", "Attack 4", "Attack 6", "Aye Car Rum Ba", "Aztec",
			"Background", "Bandit Camp", "Barking Mad", "Beyond", "Blistering Barnacles",
			"Body Parts", "Bone Dance", "Bone Dry", "Borderland", "Breeze",
			"Brew Hoo Hoo!", "Bubble and Squeak", "Cabin Fever", "Camelot", "Castlewars",
			"Catch me if you can", "Cave of Beasts", "Cave of the Goblins", "Cavern", "Cellar Song",
			"Chain Of Command", "Chamber", "Chef Surprise", "Chickened Out", "Chompy Hunt",
			"City of the Dead", "Claustrophobia", "Close Quarters", "Competition", "Complication",
			"Contest", "Corporal Punishment", "Courage", "Crystal Castle", "Crystal Cave",
			"Cursed", "Dagannoth Dawn", "Dance of the Undead", "Dangerous", "Dangerous Road",
			"Dangerous Way", "Dark", "Davy Jones' Locker", "Dead Can Dance", "Dead Quiet",
			"Deadlands", "Deep Down", "Deep Wildy", "Desert Heat", "Desert Voyage",
			"Diango's Little Helpers", "Distant Land", "Doorways", "Down Below", "Dragontooth Island",
			"Dunjun", "Dynasty", "Elven Mist", "Emperor", "Escape",
			"Etceteria", "Everlasting Fire", "Everywhere", "Evil Bob's Island", "Expecting",
			"Expedition", "Exposed", "Fanfare 2", "Fanfare 3", "Fangs for the Memory",
			"Far Away", "Fear and Loathing", "Fenkenstrain's Refrain", "Fight or Flight", "Find My Way",
			"Fire and Brimstone", "Flute Salad", "Forbidden", "Forest", "Forgettable Melody",
			"Forgotten", "Frogland", "Frostbite", "Fruits de Mer", "Funny Bunnies",
			"Gaol", "Gnome", "Gnome Theme", "Gnome Village 2", "Goblin Game",
			"Golden Touch", "Greatness", "Grip of the Talon", "Grotto", "Ground Scape",
			"Grumpy", "Haunted Mine", "Have A Blast", "Hells Bells", "Hermit",
			"High Seas", "Hypnotized", "Ice Melody", "In Between", "In the Brine",
			"In the Clink", "In the Pits", "Incantation", "Insect Queen", "Into the Abyss",
			"Intrepid", "Jungle Troubles", "Jungly 1", "Jungly 3", "Karamja Jam",
			"La Mort", "Lair", "Lament", "Land of the Dwarves", "Last Stand",
			"Lasting", "Legend", "Legion", "Lighthouse", "Lightness",
			"Lonesome", "Long Ago", "Lost Soul", "Lullaby", "Mage Arena",
			"Magical Journey", "Making Waves", "Marzipan", "Masquerade", "Mastermindless",
			"Mausoleum", "Mellow", "Melodrama", "Meridian", "Method of Madness",
			"Miles Away", "Mind over Matter", "Mirage", "Miscellania", "Monarch Waltz",
			"Monster Melee", "Moody", "Mudskipper Melody", "Narnode's Theme", "Natural",
			"Neverland", "No Way Out", "Nomad", "Null and Void", "Oriental",
			"Out of the Deep", "Over to Nardah", "Overpass", "Path of Peril", "Pathways",
			"Pest Control", "Pharaoh's Tomb", "Phasmatys", "Pirates of Peril", "Principality",
			"Rat a Tat Tat", "Rat Hunt", "Ready for Battle", "Regal", "Reggae",
			"Reggae 2", "Rellekka", "Right on Track", "Righteousness", "Riverside",
			"Roll the Bones", "Romancing the Crone", "Romper Chomper", "Royale", "Sad Meadow",
			"Saga", "Sarcophagus", "Sarim's Vermin", "Scape Cave", "Scape Wild",
			"Scarab", "Sea Shanty", "Serenade", "Serene", "Settlement",
			"Shadowland", "Shining", "Shipwrecked", "Showdown", "Sojourn",
			"Sphinx", "Spirits of the Elid", "Splendour", "Spooky", "Spooky 2",
			"Spooky Jungle", "Stagnant", "Starlight", "Still Night", "Storm Brew",
			"Stranded", "Strange Place", "Stratosphere", "Subterranea", "Sunburn",
			"Superstition", "Suspicious", "Tale of Keldagrim", "Tears of Guthix", "Technology",
			"Temple", "Temple of Light", "The Cellar Dwellers", "The Chosen", "The Desert",
			"The Desolate Isle", "The Enchanter", "The Far Side", "The Genie", "The Golem",
			"The Lost Melody", "The Lost Tribe", "The Mad Mole", "The Monsters Below", "The Navigator",
			"The Noble Rodent", "The Other Side", "The Power of Tears", "The Quizmaster", "The Rogues Den",
			"The Shadow", "The Slayer", "The Terrible Tower", "The Tower", "Throne of the Demon",
			"Time Out", "Time to Mine", "Tiptoe", "Title Fight", "Too Many Cooks...",
			"Trawler", "Trawler Minor", "Tremble", "Tribal", "Tribal 2",
			"Tribal Background", "Trinity", "Twilight", "Undercurrent", "Underground Pass",
			"Understanding", "Upcoming", "Venture", "Venture 2", "Victory is Mine",
			"Voodoo Cult", "Voyage", "Warrior", "Wayward", "Well of Voyage",
			"Wild Side", "Wilderness", "Wilderness 2", "Woe of the Wyvern", "Wolf Mountain",
			"Wonderous", "Woodland", "Wrath and Ruin", "Xenophobe", "Yesteryear",
			"Zealot", "Zogre Dance"
	};

	public boolean[] unlocked = new boolean[names.length];
	{
		unlocked[28] = true; // Newbie Melody
		unlocked[92] = true; // Scape Main
		unlocked[93] = true; // Scape Original
		unlocked[94] = true; // Scape Santa
		unlocked[95] = true; // Scape Scared
		unlocked[204] = true; // Ground Scape
		unlocked[316] = true; // Strange Place
	}

	private boolean loop = false;

	public boolean auto = true;

	public PlayList(Player player2) {
		player = player2;
	}

	private static enum Songs {
		// action id, songid, child id, song number
		AUTUMN_VOYAGE(16208, 2, 4304, 0, 20, 17),
		UNKNOWN_LAND(17066, 3, 4418, 1, 24, 5),
		LONG_WAY_HOME(17010, 12, 4362, 2, 22, 12),
		WITCHING(17078, 14, 4430, 3, 24, 17),
		KINGDOM(32243, 9, 8435, 4, 25, 30),
		MEDIEVAL(17016, 157, 4368, 5, 22, 18),
		HARMONY(16248, 76, 4344, 6, 21, 26),
		RUNE_ESSENCE(17034, 57, 4386, 7, 23, 4),
		PHEASANT_PEASANT(55108, 419, 14188, 8, 464, 1),
		WORKSHOP(17081, 15, 4433, 9, 24, 20),
		HORIZON(16250, 18, 4346, 10, 21, 28),
		DREAM(35014, 327, 8974, 11, 21, 3),
		GARDEN(16240, 125, 4336, 12, 21, 18),
		EXPANSE(16230, 106, 4326, 13, 21, 8),
		ARABIAN_2(16196, 123, 4292, 14, 20, 5),
		ADVENTURE(16191, 177, 4287, 15, 20, 0),
		CRYSTAL_SWORD(16220, 169, 4316, 16, 20, 29),
		FOREVER(16238, 98, 4334, 17, 21, 16),
		BARBARIANISM(19000, 141, 4864, 18, 346, 1),
		ARABIAN(16195, 36, 4291, 19, 20, 4),
		AL_KHARID(16192, 50, 4288, 20, 20, 1),
		FANFARE(16233, 72, 4329, 21, 21, 12),
		ARRIVAL(16200, 186, 4296, 22, 20, 9),
		START(17082, 151, 4434, 23, 23, 21),
		SEA_SHANTY_2(17041, 35, 4393, 24, 23, 11),
		ATTENTION(16207, 180, 4303, 25, 20, 16),
		TOMORROW(24153, 105, 6297, 26, 25, 3),
		NIGHTFALL(17024, 127, 4376, 27, 22, 26),
		NEWBIE_MELODY(17023, 62, 4375, 28, -1, 0),
		SPIRIT(17046, 175, 4398, 29, 23, 16),
		SCAPE_SOFT(23100, 54, 5988, 30, 24, 31),
		INSPIRATION(16253, 96, 4349, 31, 21, 31),
		WILDWOOD(27071, 8, 6983, 32, 346, 0),
		WONDER(17079, 34, 4431, 33, 24, 18),
		IBAN(16251, 1, 4347, 34, 21, 29),
		EGYPT(16228, 69, 4324, 35, 21, 5),
		PARADE(17027, 93, 4379, 40, 22, 29),
		DOWN_TO_EARTH(19015, 143, 4879, 41, 346, 3),
		FAITHLESS(39145, 337, 10129, 42, 346, 9),
		BOOK_OF_SPELLS(16214, 64, 4310, 43, 20, 23),
		VISION(17070, 85, 4422, 44, 24, 9),
		MIRACLE_DANCE(17019, 65, 4371, 45, 22, 21),
		QUEST(17028, 158, 4380, 46, 22, 30),
		HEART_AND_MIND(27033, 190, 6945, 47, 25, 14),
		CAVE_BACKGROUND(35012, 325, 8972, 48, 20, 25),
		TALKING_FOREST(17083, 140, 4435, 49, 23, 23),
		JOLLY_R(16255, 6, 4351, 50, 22, 1),
		OVERTURE(17026, 7, 4378, 51, 22, 28),
		ATTACK_1(16201, 24, 4297, 52, 20, 10),
		ATTACK_5(16205, 28, 4301, 53, 20, 14),
		BAROQUE(16211, 99, 4307, 54, 20, 20),
		GNOME_VILLAGE(16243, 33, 4339, 55, 21, 21),
		WILDERNESS_3(17076, 43, 4428, 56, 24, 16),
		DUEL_ARENA(24154, 47, 6298, 57, 25, 4),
		MORYTANIA(31181, 48, 8117, 58, 25, 20),
		WANDER(17073, 49, 4425, 59, 24, 12),
		LIGHTWALK(17008, 74, 4360, 60, 22, 10),
		SOUNDSCAPE(17045, 80, 4397, 61, 23, 15),
		WATERFALL(17074, 82, 4426, 62, 24, 13),
		BIG_CHORDS(16213, 83, 4309, 63, 20, 22),
		JUNGLY_2(17002, 115, 4354, 64, 22, 4),
		FISHING(16236, 119, 4332, 65, 21, 14),
		SHINE(17044, 122, 4396, 66, 23, 14),
		GNOME_KING(16241, 22, 4337, 67, 21, 19),
		GNOMEBALL(16246, 112, 4342, 68, 21, 24),
		HARMONY_2(26187, 46, 6843, 69, 25, 7),
		UNDERGROUND(17063, 179, 4415, 70, 24, 4),
		EMOTION(16229, 148, 4325, 71, 21, 6),
		BALLAD_OF_ENCHANTMENT(16210, 152, 4306, 72, 20, 19),
		IN_THE_MANOR(16252, 188, 4348, 73, 21, 30),
		ISLAND_LIFE(43130, 306, 11138, 74, 311, 18),
		JUNGLE_ISLAND(17000, 172, 4352, 75, 22, 2),
		LANDLUBBER(7091, 164, 1883, 76, 25, 9),
		MAD_EADGAR(189, 264, 189, 77, 298, 21),
		MAGIC_DANCE(17014, 185, 4366, 78, 22, 15),
		MAROONED(43129, 304, 11137, 79, 311, 17),
		KNIGHTLY(17004, 191, 4356, 80, 22, 6),
		MONKEY_MADNESS(43128, 303, 11136, 81, 311, 15),
		SCAPE_SAD(35017, 331, 8977, 82, 23, 8),
		STILLNESS(46130, 319, 11906, 83, 311, 26),
		THEME(17084, 109, 4436, 84, 23, 27),
		MARCH(35015, 328, 8975, 85, 22, 17),
		TREE_SPIRITS(17057, 130, 4409, 86, 23, 30),
		WATERLOGGED(31204, 244, 8140, 87, 298, 7),
		TROUBLED(17062, 183, 4414, 88, 24, 3),
		VILLAGE(31182, 61, 8118, 89, 25, 22),
		TZHAAR(23125, 473, 6013, 90, 464, 19),
		FAERIE(16232, 118, 4328, 91, 21, 11),
		SCAPE_MAIN(17037, 0, 4389, 92, -1, 0),
		SCAPE_ORIGINAL(50040, 400, 12840, 93, -1, 0),
		SCAPE_SANTA(46104, 547, 11880, 94, -1, 0),
		SCAPE_SCARED(39142, 321, 10126, 95, -1, 0),
		TRACK_7TH_REALM(46165, 363, 11941, 96, 346, 29),
		ALONE(16193, 102, 4289, 97, 20, 2),
		AMBIENT_JUNGLE(16194, 90, 4290, 98, 20, 3),
		ANYWHERE(43126, 305, 11134, 99, 311, 16),
		ARABIAN_3(16197, 124, 4293, 100, 20, 6),
		ARABIQUE(16198, 19, 4294, 101, 20, 7),
		ARMY_OF_DARKNESS(16199, 160, 4295, 102, 20, 8),
		ARTISTRY(34231, 247, 8935, 103, 298, 8),
		ATTACK_2(16202, 25, 4298, 104, 20, 11),
		ATTACK_3(16203, 26, 4299, 105, 20, 12),
		ATTACK_4(16204, 27, 4300, 106, 20, 13),
		ATTACK_6(16206, 29, 4302, 107, 20, 15),
		AYE_CAR_RUM_BA(58024, 497, 14872, 108, 464, 31),
		AZTEC(2152, 248, 664, 109, 298, 9),
		BACKGROUND(35011, 324, 8971, 110, 20, 18),
		BANDIT_CAMP(29030, 263, 7454, 111, 298, 22),
		BARKING_MAD(47096, 345, 12128, 112, 346, 18),
		BEYOND(16212, 100, 4308, 113, 20, 21),
		BLISTERING_BARNACLES(58023, 498, 14871, 114, 598, 0),
		BODY_PARTS(47095, 342, 12127, 115, 346, 14),
		BONE_DANCE(35008, 154, 8968, 116, 25, 23),
		BONE_DRY(50044, 266, 12844, 117, 298, 24),
		BORDERLAND(39127, 291, 10111, 118, 311, 9),
		BREEZE(33117, 132, 8565, 119, 298, 2),
		BREW_HOO_HOO(55162, 471, 14242, 120, 464, 18),
		BUBBLE_AND_SQUEAK(60134, 489, 15494, 121, 464, 27),
		CABIN_FEVER(68100, 545, 17508, 122, 598, 27),
		CAMELOT(16215, 104, 4311, 123, 20, 24),
		CASTLEWARS(44212, 314, 11476, 124, 311, 23),
		CATCH_ME_IF_YOU_CAN(60133, 481, 15493, 125, 464, 24),
		CAVE_OF_BEASTS(48102, 357, 12390, 126, 346, 24),
		CAVE_OF_THE_GOBLINS(49040, 389, 12584, 127, 414, 16),
		CAVERN(16217, 68, 4313, 128, 20, 26),
		CELLAR_SONG(35020, 330, 8980, 129, 25, 13),
		CHAIN_OF_COMMAND(16218, 63, 4314, 130, 20, 27),
		CHAMBER(44220, 282, 11484, 131, 311, 1),
		CHEF_SURPRISE(246, 583, 246, 132, 662, 15),
		CHICKENED_OUT(71126, 575, 18302, 133, 662, 11),
		CHOMPY_HUNT(2162, 71, 674, 134, 25, 18),
		CITY_OF_THE_DEAD(50049, 383, 12849, 135, 414, 12),
		CLAUSTROPHOBIA(50010, 373, 12810, 136, 414, 3),
		CLOSE_QUARTERS(27032, 67, 6944, 137, 25, 15),
		COMPETITION(42231, 269, 10983, 138, 298, 25),
		COMPLICATION(19006, 142, 4870, 139, 346, 2),
		CONTEST(32244, 258, 8436, 140, 298, 16),
		CORPORAL_PUNISHMENT(24007, 418, 6151, 141, 464, 3),
		COURAGE(19016, 178, 4880, 142, 346, 4),
		CRYSTAL_CASTLE(33119, 259, 8567, 143, 298, 18),
		CRYSTAL_CAVE(16219, 181, 4315, 144, 20, 28),
		CURSED(2165, 59, 677, 145, 25, 26),
		DAGANNOTH_DAWN(52073, 198, 13385, 146, 598, 13),
		DANCE_OF_THE_UNDEAD(52040, 380, 13352, 147, 414, 10),
		DANGEROUS(16221, 182, 4317, 148, 20, 30),
		DANGEROUS_ROAD(39144, 336, 10128, 149, 346, 7),
		DANGEROUS_WAY(52041, 381, 13353, 150, 414, 11),
		DARK(35013, 326, 8973, 151, 20, 31),
		DAVY_JONES_LOCKER(71099, 576, 18275, 152, 662, 10),
		DEAD_CAN_DANCE(56117, 476, 14453, 153, 464, 21),
		DEAD_QUIET(31206, 84, 8142, 154, 25, 21),
		DEADLANDS(34232, 288, 8936, 155, 311, 6),
		DEEP_DOWN(44219, 278, 11483, 156, 311, 0),
		DEEP_WILDY(16223, 37, 4319, 157, 21, 0),
		DESERT_HEAT(23108, 465, 5996, 158, 464, 13),
		DESERT_VOYAGE(16224, 174, 4320, 159, 21, 1),
		DIANGOS_LITTLE_HELPERS(61226, 532, 15842, 160, 598, 19),
		DISTANT_LAND(12248, 501, 3320, 161, 598, 1),
		DOORWAYS(16225, 56, 4321, 162, 21, 2),
		DOWN_BELOW(50048, 361, 12848, 163, 346, 28),
		DRAGONTOOTH_ISLAND(48001, 358, 12289, 164, 346, 25),
		DUNJUN(16227, 173, 4323, 165, 21, 4),
		DYNASTY(50035, 351, 12835, 166, 346, 19),
		ELVEN_MIST(33127, 252, 8575, 167, 298, 10),
		EMPEROR(17089, 138, 4441, 168, 21, 7),
		ESCAPE(27031, 17, 6943, 169, 25, 16),
		ETCETERIA(43100, 285, 11108, 170, 311, 3),
		EVERLASTING_FIRE(73096, 586, 18784, 171, 721, 1),
		EVERYWHERE(33124, 268, 8572, 172, 298, 27),
		EVIL_BOBS_ISLAND(55163, 411, 14243, 173, 414, 28),
		EXPECTING(16231, 41, 4327, 174, 21, 9),
		EXPEDITION(17085, 153, 4437, 175, 21, 10),
		EXPOSED(33120, 270, 8568, 176, 298, 28),
		FANFARE_2(16234, 166, 4330, 177, 25, 2),
		FANFARE_3(16235, 167, 4331, 178, 21, 13),
		FANGS_FOR_THE_MEMORY(72084, 504, 18516, 179, 598, 2),
		FAR_AWAY(27118, 372, 7030, 180, 414, 4),
		FEAR_AND_LOATHING(58222, 602, 15070, 181, 662, 21),
		FENKENSTRAINS_REFRAIN(47094, 344, 12126, 182, 346, 15),
		FIGHT_OR_FLIGHT(27132, 375, 7044, 183, 414, 5),
		FIND_MY_WAY(43134, 312, 11142, 184, 311, 22),
		FIRE_AND_BRIMSTONE(10242, 463, 2802, 185, 464, 14),
		FLUTE_SALAD(16237, 163, 4333, 186, 21, 15),
		FORBIDDEN(2164, 121, 676, 187, 25, 25),
		FOREST(33126, 251, 8574, 188, 298, 11),
		FORGETTABLE_MELODY(55087, 436, 14167, 189, 464, 6),
		FORGOTTEN(50042, 378, 12842, 190, 414, 8),
		FROGLAND(55109, 409, 14189, 191, 464, 16),
		FROSTBITE(50047, 294, 12847, 192, 311, 12),
		FRUITS_DE_MER(43099, 347, 11107, 193, 346, 17),
		FUNNY_BUNNIES(72253, 603, 18685, 194, 662, 22),
		GAOL(16239, 159, 4335, 195, 21, 17),
		GNOME(16245, 23, 4341, 196, 21, 23),
		GNOME_THEME(16242, 150, 4338, 197, 21, 20),
		GNOME_VILLAGE_2(16244, 101, 4340, 198, 21, 22),
		GOBLIN_GAME(43098, 346, 11106, 199, 311, 28),
		GOLDEN_TOUCH(62016, 535, 15888, 200, 598, 22),
		GREATNESS(16247, 116, 4343, 201, 21, 25),
		GRIP_OF_THE_TALON(59246, 520, 15350, 202, 598, 12),
		GROTTO(31202, 246, 8138, 203, 298, 6),
		GROUND_SCAPE(54148, 466, 13972, 204, -1, 0),
		GRUMPY(2163, 128, 675, 205, 25, 17),
		HAUNTED_MINE(44217, 277, 11481, 206, 298, 30),
		HAVE_A_BLAST(57010, 434, 14602, 207, 464, 5),
		HELLS_BELLS(46105, 4, 11881, 208, 311, 30),
		HERMIT(32242, 97, 8434, 209, 25, 31),
		HIGH_SEAS(16249, 55, 4345, 210, 21, 27),
		HYPNOTIZED(17154, 384, 4506, 211, 414, 13),
		ICE_MELODY(3193, 87, 961, 212, 25, 5),
		IN_BETWEEN(50009, 370, 12809, 213, 414, 2),
		IN_THE_BRINE(68101, 530, 17509, 214, 598, 18),
		IN_THE_CLINK(63018, 511, 16146, 215, 598, 8),
		IN_THE_PITS(10243, 469, 2803, 216, 464, 15),
		INCANTATION(59251, 519, 15355, 217, 598, 11),
		INSECT_QUEEN(6203, 260, 1739, 218, 298, 20),
		INTO_THE_ABYSS(53144, 412, 13712, 219, 414, 29),
		INTREPID(16254, 95, 4350, 220, 22, 0),
		JUNGLE_TROUBLES(57011, 479, 14603, 221, 464, 23),
		JUNGLY_1(17001, 114, 4353, 222, 22, 3),
		JUNGLY_3(17003, 117, 4355, 223, 22, 5),
		KARAMJA_JAM(46163, 362, 11939, 224, 346, 30),
		LA_MORT(23138, 134, 6026, 225, 298, 0),
		LAIR(35007, 287, 8967, 226, 311, 5),
		LAMENT(63020, 542, 16148, 227, 598, 29),
		LAND_OF_THE_DWARVES(53008, 396, 13576, 228, 414, 22),
		LAST_STAND(247, 546, 247, 229, 598, 28),
		LASTING(17005, 60, 4357, 230, 22, 7),
		LEGEND(29028, 293, 7452, 231, 311, 11),
		LEGION(17006, 66, 4358, 232, 22, 8),
		LIGHTHOUSE(39147, 320, 10131, 233, 311, 27),
		LIGHTNESS(17007, 113, 4359, 234, 22, 9),
		LONESOME(24041, 168, 6185, 235, 24, 21),
		LONG_AGO(17009, 161, 4361, 236, 22, 11),
		LOST_SOUL(33121, 253, 8569, 237, 298, 12),
		LULLABY(17012, 20, 4364, 238, 22, 13),
		MAGE_ARENA(17013, 13, 4365, 239, 22, 14),
		MAGICAL_JOURNEY(17015, 184, 4367, 240, 22, 16),
		MAKING_WAVES(248, 544, 248, 241, 598, 26),
		MARZIPAN(190, 261, 190, 242, 298, 19),
		MASQUERADE(47015, 340, 12047, 243, 346, 12),
		MASTERMINDLESS(71128, 577, 18304, 244, 662, 13),
		MAUSOLEUM(31180, 156, 8116, 245, 25, 24),
		MELLOW(17017, 193, 4369, 246, 22, 19),
		MELODRAMA(44213, 317, 11477, 247, 311, 24),
		MERIDIAN(33122, 254, 8570, 248, 298, 13),
		METHOD_OF_MADNESS(58226, 600, 15074, 249, 662, 20),
		MILES_AWAY(17018, 107, 4370, 250, 22, 20),
		MIND_OVER_MATTER(62017, 534, 15889, 251, 598, 21),
		MIRAGE(17155, 388, 4507, 252, 414, 15),
		MISCELLANIA(43101, 284, 11109, 253, 311, 2),
		MONARCH_WALTZ(17020, 21, 4372, 254, 22, 22),
		MONSTER_MELEE(48048, 343, 12336, 255, 346, 16),
		MOODY(17021, 10, 4373, 256, 22, 23),
		MUDSKIPPER_MELODY(59189, 515, 15293, 257, 598, 9),
		NARNODES_THEME(43125, 348, 11133, 258, 346, 18),
		NATURAL(31203, 245, 8139, 259, 298, 5),
		NEVERLAND(17022, 155, 4374, 260, 22, 24),
		NO_WAY_OUT(58229, 594, 15077, 261, 662, 19),
		NOMAD(7101, 58, 1893, 262, 25, 11),
		NULL_AND_VOID(72034, 587, 18466, 263, 662, 16),
		ORIENTAL(17025, 103, 4377, 264, 22, 27),
		OUT_OF_THE_DEEP(39148, 322, 10132, 265, 311, 29),
		OVER_TO_NARDAH(60230, 447, 15590, 266, 464, 8),
		OVERPASS(33125, 256, 8573, 267, 298, 15),
		PATH_OF_PERIL(50045, 393, 12845, 268, 414, 19),
		PATHWAYS(46164, 364, 11940, 269, 346, 31),
		PEST_CONTROL(73002, 588, 18690, 270, 662, 17),
		PHARAOHS_TOMB(63019, 505, 16147, 271, 598, 3),
		PHASMATYS(47255, 354, 12287, 272, 346, 21),
		PIRATES_OF_PERIL(39143, 334, 10127, 273, 346, 6),
		PRINCIPALITY(32241, 149, 8433, 274, 25, 28),
		RAT_A_TAT_TAT(60136, 482, 15496, 275, 464, 25),
		RAT_HUNT(60137, 491, 15497, 276, 464, 29),
		READY_FOR_BATTLE(44214, 318, 11478, 277, 311, 25),
		REGAL(35016, 329, 8976, 278, 22, 31),
		REGGAE(17030, 78, 4382, 279, 23, 0),
		REGGAE_2(17031, 89, 4383, 280, 23, 1),
		RELLEKKA(39128, 289, 10112, 281, 311, 7),
		RIGHT_ON_TRACK(55088, 44, 14168, 282, 464, 7),
		RIGHTEOUSNESS(192, 262, 192, 283, 298, 31),
		RIVERSIDE(17032, 91, 4384, 284, 23, 2),
		ROLL_THE_BONES(62018, 533, 15890, 285, 598, 20),
		ROMANCING_THE_CRONE(46106, 335, 11882, 286, 346, 8),
		ROMPER_CHOMPER(52047, 390, 13359, 287, 414, 24),
		ROYALE(17033, 53, 4385, 288, 23, 3),
		SAD_MEADOW(17035, 5, 4387, 289, 23, 5),
		SAGA(29027, 290, 7451, 290, 311, 8),
		SARCOPHAGUS(50046, 359, 12846, 291, 346, 27),
		SARIMS_VERMIN(60138, 490, 15498, 292, 464, 28),
		SCAPE_CAVE(17036, 144, 4388, 293, 23, 6),
		SCAPE_WILD(35018, 332, 8978, 294, 23, 9),
		SCARAB(50050, 352, 12850, 295, 346, 26),
		SEA_SHANTY(17040, 92, 4392, 296, 23, 10),
		SERENADE(17042, 110, 4394, 297, 23, 12),
		SERENE(17043, 52, 4395, 298, 23, 13),
		SETTLEMENT(48103, 356, 12391, 299, 346, 23),
		SHADOWLAND(35010, 286, 8970, 300, 311, 4),
		SHINING(23102, 120, 5990, 301, 25, 0),
		SHIPWRECKED(47254, 353, 12286, 302, 346, 20),
		SHOWDOWN(43133, 311, 11141, 303, 311, 21),
		SOJOURN(188, 257, 188, 304, 298, 17),
		SPHINX(50051, 387, 12851, 305, 414, 14),
		SPIRITS_OF_THE_ELID(60231, 462, 15591, 306, 464, 11),
		SPLENDOUR(17047, 77, 4399, 307, 23, 17),
		SPOOKY(35019, 333, 8979, 308, 23, 18),
		SPOOKY_2(44218, 11, 11482, 309, 298, 26),
		SPOOKY_JUNGLE(17049, 129, 4401, 310, 23, 19),
		STAGNANT(31205, 241, 8141, 311, 298, 1),
		STARLIGHT(17050, 108, 4402, 312, 23, 20),
		STILL_NIGHT(17051, 111, 4403, 313, 23, 22),
		STORM_BREW(68116, 568, 17524, 314, 662, 8),
		STRANDED(46107, 292, 11883, 315, 311, 10),
		STRANGE_PLACE(59130, 470, 15234, 316, 464, 17),
		STRATOSPHERE(29036, 243, 7460, 317, 298, 3),
		SUBTERRANEA(59076, 517, 15180, 318, 598, 10),
		SUNBURN(29029, 267, 7453, 319, 298, 23),
		SUPERSTITION(19017, 265, 4881, 320, 346, 5),
		SUSPICIOUS(43132, 308, 11140, 321, 311, 20),
		TALE_OF_KELDAGRIM(53007, 395, 13575, 322, 414, 21),
		TEARS_OF_GUTHIX(12204, 397, 3276, 323, 414, 23),
		TECHNOLOGY(43127, 296, 11135, 324, 311, 14),
		TEMPLE(43131, 307, 11139, 325, 311, 19),
		TEMPLE_OF_LIGHT(23137, 376, 6025, 326, 414, 6),
		THE_CELLAR_DWELLERS(56119, 478, 14455, 327, 464, 22),
		THE_CHOSEN(54076, 425, 13900, 328, 464, 4),
		THE_DESERT(17052, 79, 4404, 329, 23, 24),
		THE_DESOLATE_ISLE(43087, 461, 11095, 330, 464, 10),
		THE_ENCHANTER(62015, 541, 15887, 331, 598, 24),
		THE_FAR_SIDE(53212, 403, 13780, 332, 414, 26),
		THE_GENIE(23109, 464, 5997, 333, 464, 12),
		THE_GOLEM(50041, 377, 12841, 334, 414, 7),
		THE_LOST_MELODY(52048, 407, 13360, 335, 414, 27),
		THE_LOST_TRIBE(52049, 420, 13361, 336, 464, 2),
		THE_MAD_MOLE(70255, 573, 18175, 337, 662, 9),
		THE_MONSTERS_BELOW(55106, 448, 14186, 338, 464, 9),
		THE_NAVIGATOR(39130, 316, 10114, 339, 311, 31),
		THE_NOBLE_RODENT(60135, 485, 15495, 340, 464, 26),
		THE_OTHER_SIDE(48000, 355, 12288, 341, 346, 22),
		THE_POWER_OF_TEARS(12205, 398, 3277, 342, 414, 31),
		THE_QUIZMASTER(55110, 413, 14190, 343, 414, 30),
		THE_ROGUES_DEN(53211, 402, 13779, 344, 414, 25),
		THE_SHADOW(17053, 170, 4405, 345, 23, 25),
		THE_SLAYER(47017, 341, 12049, 346, 346, 13),
		THE_TERRIBLE_TOWER(47016, 339, 12048, 347, 346, 11),
		THE_TOWER(17054, 133, 4406, 348, 23, 26),
		THRONE_OF_THE_DEMON(50043, 379, 12843, 349, 414, 9),
		TIME_OUT(32240, 242, 8432, 350, 298, 4),
		TIME_TO_MINE(50008, 369, 12808, 351, 414, 1),
		TIPTOE(39149, 338, 10133, 352, 346, 10),
		TITLE_FIGHT(61210, 525, 15826, 353, 598, 15),
		TOO_MANY_COOKS(71129, 386, 18305, 354, 662, 14),
		TRAWLER(17055, 38, 4407, 355, 23, 28),
		TRAWLER_MINOR(17056, 51, 4408, 356, 23, 29),
		TREMBLE(32245, 187, 8437, 357, 25, 29),
		TRIBAL(17059, 165, 4411, 358, 24, 0),
		TRIBAL_2(17060, 94, 4412, 359, 24, 1),
		TRIBAL_BACKGROUND(17058, 162, 4410, 360, 23, 31),
		TRINITY(17061, 192, 4413, 361, 24, 2),
		TWILIGHT(29037, 88, 7461, 362, 25, 19),
		UNDERCURRENT(7098, 176, 1890, 363, 25, 10),
		UNDERGROUND_PASS(28214, 323, 7382, 364, 24, 6),
		UNDERSTANDING(2166, 131, 678, 365, 25, 27),
		UPCOMING(17068, 70, 4420, 366, 24, 7),
		VENTURE(17069, 75, 4421, 367, 24, 8),
		VENTURE_2(26211, 45, 6867, 368, 25, 8),
		VICTORY_IS_MINE(61213, 528, 15829, 369, 598, 16),
		VOODOO_CULT(17071, 30, 4423, 370, 24, 10),
		VOYAGE(17072, 32, 4424, 371, 24, 11),
		WARRIOR(39129, 295, 10113, 372, 311, 13),
		WAYWARD(52042, 394, 13354, 373, 414, 20),
		WELL_OF_VOYAGE(33118, 271, 8566, 374, 298, 29),
		WILD_SIDE(56118, 475, 14454, 375, 464, 20),
		WILDERNESS(53145, 435, 13713, 376, 24, 14),
		WILDERNESS_2(17075, 42, 4427, 377, 24, 15),
		WOE_OF_THE_WYVERN(61214, 529, 15830, 378, 598, 17),
		WOLF_MOUNTAIN(26186, 189, 6842, 379, 25, 6),
		WONDEROUS(17080, 81, 4432, 380, 24, 19),
		WOODLAND(33123, 255, 8571, 381, 298, 14),
		WRATH_AND_RUIN(58233, 565, 15081, 382, 662, 7),
		XENOPHOBE(59242, 524, 15346, 383, 598, 14),
		YESTERYEAR(23101, 145, 5989, 384, 25, 1),
		ZEALOT(7106, 146, 1898, 385, 25, 12),
		ZOGRE_DANCE(52043, 392, 13355, 386, 414, 18);

		private int songId;
		private int buttonId;
		private int childId;
		private int arraySlot;
		private int varpId;
		private int varpBit;

		public int songId() {
			return songId;
		}

		@SuppressWarnings("unused")
		public int configId() {
			return varpId;
		}

		@SuppressWarnings("unused")
		public int configNumber() {
			return varpBit;
		}

		@SuppressWarnings("unused")
		public int arraySlot() {
			return arraySlot;
		}

		Songs(int buttonId, int songId, int childId, int arraySlot, int varpId, int varpBit) {
			this.buttonId = buttonId;
			this.songId = songId;
			this.childId = childId;
			this.arraySlot = arraySlot;
			this.varpId = varpId;
			this.varpBit = varpBit;
		}

		private static Map<Integer, Songs> songs = new HashMap<Integer, Songs>();
		static {
			for (Songs songId : Songs.values()) {
				songs.put(songId.songId(), songId);
			}
		}

		public static Songs get(int id) {
			return songs.get(id);
		}

	}

	private static final int[] MUSIC_VARPS = { 20, 21, 22, 23, 24, 25, 298, 311,
			346, 414, 464, 598, 662, 721 };

	private int getVarpMask(int varpId) {
		int mask = 0;
		for (Songs song : Songs.values()) {
			if (song.varpId == varpId && unlocked[song.arraySlot]) {
				mask |= (1 << song.varpBit);
			}
		}
		return mask;
	}

	private void sendMusicVarp(int varpId) {
		if (varpId != -1) {
			player.getPacketSender().sendConfig(varpId, getVarpMask(varpId));
		}
	}

	public void sendMusicConfigs() {
		for (int varpId : MUSIC_VARPS) {
			player.getPacketSender().sendConfig(varpId, getVarpMask(varpId));
		}
		player.getPacketSender().sendConfig(18, auto ? 1 : 0);
		player.getPacketSender().sendConfig(19, loop ? 1 : 0);
	}

	public void playSong(int songID) {
		// System.out.println("songId = "+songID);
		try {
			Songs song = Songs.get(songID);
			if (song == null) {
				// player.sendMessage("This song has not yet been added to the playlist. - Song ID = "+songID);
				if (auto) {
					player.getPacketSender().sendString("Song Unavailable!",
							4439);
					updateList(4439);
				}
				return;
			}
			if (!unlocked[song.arraySlot]) {
				player.getPacketSender().sendMessage(
						"You have unlocked the song "
								+ names[song.arraySlot] + ".");
				unlocked[song.arraySlot] = true;
				sendMusicVarp(song.varpId);
				player.getPacketSender().sendString(
						names[song.arraySlot], 4439);
				updateList(4439);
			} else {
				if (auto) {
					player.getPacketSender().sendString(
							names[song.arraySlot], 4439);
					updateList(4439);
				}
			}
		} catch (Exception e) {
			System.out.println("Exception: " + e);
		}
	}

	public void updateList(int id) {
		player.getPacketSender().sendColor(id, 0 << 10 | 31 << 5 | 0);
	}

	public void handleButton(int button) {
		if (button == 38197) {
			loop = !loop;
			player.getPacketSender().sendConfig(19, loop ? 1 : 0);
		} else if (button == 24125) {
			auto = true;
			player.getPacketSender().sendConfig(18, 1);
			Music.playMusic(player);
		} else if (button == 24126) {
			auto = false;
			player.getPacketSender().sendConfig(18, 0);
		} else {
			int songId = -1;
			for (Songs song : Songs.values()) {
				if (song.buttonId == button) {
					songId = song.songId;
					break;
				}
			}
			if (songId == -1) {
				// Song not yet mapped in playlist
			} else if (!unlocked[Songs.get(songId).arraySlot]) {
				player.getPacketSender().sendMessage(
						"You have to unlock that song first!");
			} else {
				auto = false;
				player.getPacketSender().sendConfig(18, 0);
				player.addTemporary("CURRENT_SONG", songId);
				playSong(songId);
				player.getPacketSender().sendSong(songId);
				player.getPacketSender().sendString(
						names[Songs.get(songId).arraySlot], 4439);
				updateList(4439);
			}
		}
	}
}