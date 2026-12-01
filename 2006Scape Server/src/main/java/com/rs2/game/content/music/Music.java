package com.rs2.game.content.music;

import com.rs2.game.players.Player;
import com.rs2.util.Misc;

/**
 * http://runescape.wikia.com/wiki/Music Good resource song id = 2 absx/64 = 1
 * absy/64 = 0
 */

public class Music {

	public static int[][] MUSIC_DATA = {
			{ 0, 0, 282 }, // Chamber
			{ 27, 80, 573 }, // The Mad Mole
			{ 27, 81, 573 }, // The Mad Mole
			{ 28, 68, 198 }, // Dagannoth Dawn
			{ 29, 68, 524 }, // Xenophobe
			{ 29, 70, 470 }, // Strange Place
			{ 29, 72, 376 }, // Temple of Light
			{ 29, 75, 38 }, // Trawler
			{ 29, 81, 537 }, // Song 537
			{ 29, 83, 583 }, // Chef Surprise
			{ 30, 68, 198 }, // Dagannoth Dawn
			{ 30, 72, 375 }, // Fight or Flight
			{ 30, 73, 489 }, // Bubble and Squeak
			{ 30, 74, 413 }, // The Quizmaster
			{ 30, 75, 51 }, // Trawler Minor
			{ 30, 77, 434 }, // Have A Blast
			{ 30, 78, 324 }, // Background
			{ 31, 69, 532 }, // Diango's Little Helpers
			{ 31, 73, 271 }, // Well of Voyage
			{ 31, 74, 247 }, // Artistry
			{ 31, 75, 51 }, // Trawler Minor
			{ 31, 78, 244 }, // Waterlogged
			{ 31, 81, 558 }, // Song 558
			{ 32, 69, 511 }, // In the Clink
			{ 33, 48, 91 }, // Riverside
			{ 33, 49, 254 }, // Meridian
			{ 33, 50, 255 }, // Woodland
			{ 33, 51, 268 }, // Everywhere
			{ 33, 71, 1 }, // Iban
			{ 33, 72, 1 }, // Iban
			{ 33, 73, 1 }, // Iban
			{ 33, 75, 243 }, // Stratosphere
			{ 33, 78, 286 }, // Shadowland
			{ 33, 79, 497 }, // Aye Car Rum Ba
			{ 33, 80, 498 }, // Blistering Barnacles
			{ 33, 82, 559 }, // Song 559
			{ 34, 48, 270 }, // Exposed
			{ 34, 49, 254 }, // Meridian
			{ 34, 50, 255 }, // Woodland
			{ 34, 51, 268 }, // Everywhere
			{ 34, 75, 158 }, // Quest
			{ 34, 77, 269 }, // Competition
			{ 34, 78, 241 }, // Stagnant
			{ 35, 48, 253 }, // Lost Soul
			{ 35, 49, 251 }, // Forest
			{ 35, 50, 132 }, // Breeze
			{ 35, 51, 259 }, // Crystal Castle
			{ 35, 52, 259 }, // Crystal Castle
			{ 35, 73, 28 }, // Attack 5
			{ 35, 74, 97 }, // Hermit
			{ 35, 75, 142 }, // Complication
			{ 35, 78, 245 }, // Natural
			{ 36, 47, 390 }, // Romper Chomper
			{ 36, 48, 253 }, // Lost Soul
			{ 36, 49, 372 }, // Far Away
			{ 36, 50, 252 }, // Elven Mist
			{ 36, 51, 256 }, // Overpass
			{ 36, 52, 130 }, // Tree Spirits
			{ 36, 53, 101 }, // Gnome Village 2
			{ 36, 54, 112 }, // Gnomeball
			{ 36, 56, 544 }, // Making Waves
			{ 36, 57, 544 }, // Making Waves
			{ 36, 77, 373 }, // Claustrophobia
			{ 36, 78, 84 }, // Dead Quiet
			{ 36, 81, 560 }, // Song 560
			{ 36, 149, 271 }, // Well of Voyage
			{ 36, 150, 271 }, // Well of Voyage
			{ 36, 153, 95 }, // Intrepid
			{ 36, 154, 95 }, // Intrepid
			{ 37, 48, 314 }, // Castlewars
			{ 37, 49, 110 }, // Serenade
			{ 37, 50, 41 }, // Expecting
			{ 37, 51, 10 }, // Moody
			{ 37, 52, 130 }, // Tree Spirits
			{ 37, 53, 101 }, // Gnome Village 2
			{ 37, 54, 112 }, // Gnomeball
			{ 37, 55, 112 }, // Gnomeball
			{ 37, 68, 118 }, // Faerie
			{ 37, 69, 118 }, // Faerie
			{ 37, 73, 30 }, // Voodoo Cult
			{ 37, 75, 131 }, // Understanding
			{ 37, 78, 84 }, // Dead Quiet
			{ 37, 79, 473 }, // TzHaar!
			{ 37, 80, 463 }, // Fire and Brimstone
			{ 37, 147, 153 }, // Expedition
			{ 37, 148, 28 }, // Attack 5
			{ 37, 149, 323 }, // Underground Pass
			{ 37, 150, 323 }, // Underground Pass
			{ 37, 151, 59 }, // Cursed
			{ 37, 154, 296 }, // Technology
			{ 38, 46, 80 }, // Soundscape
			{ 38, 47, 392 }, // Zogre Dance
			{ 38, 48, 80 }, // Soundscape
			{ 38, 49, 110 }, // Serenade
			{ 38, 50, 41 }, // Expecting
			{ 38, 51, 10 }, // Moody
			{ 38, 52, 155 }, // Neverland
			{ 38, 53, 33 }, // Gnome Village
			{ 38, 54, 22 }, // Gnome King
			{ 38, 55, 22 }, // Gnome King
			{ 38, 68, 575 }, // Chickened Out
			{ 38, 69, 118 }, // Faerie
			{ 38, 74, 409 }, // Frogland
			{ 38, 75, 262 }, // Righteousness
			{ 38, 77, 425 }, // The Chosen
			{ 38, 80, 469 }, // In the Pits
			{ 38, 82, 603 }, // Funny Bunnies
			{ 38, 146, 394 }, // Wayward
			{ 38, 147, 394 }, // Wayward
			{ 38, 150, 41 }, // Expecting
			{ 38, 151, 59 }, // Cursed
			{ 38, 154, 348 }, // Narnode's Theme
			{ 38, 158, 448 }, // The Monsters Below
			{ 39, 46, 80 }, // Soundscape
			{ 39, 47, 159 }, // Gaol
			{ 39, 48, 83 }, // Big Chords
			{ 39, 49, 148 }, // Emotion
			{ 39, 50, 24 }, // Attack 1
			{ 39, 51, 5 }, // Sad Meadow
			{ 39, 52, 328 }, // March
			{ 39, 53, 82 }, // Waterfall
			{ 39, 54, 32 }, // Voyage
			{ 39, 55, 66 }, // Legion
			{ 39, 56, 320 }, // Lighthouse
			{ 39, 58, 461 }, // The Desolate Isle
			{ 39, 60, 284 }, // Miscellania
			{ 39, 71, 129 }, // Spooky Jungle
			{ 39, 72, 322 }, // Out of the Deep
			{ 39, 73, 13 }, // Mage Arena
			{ 39, 74, 411 }, // Evil Bob's Island
			{ 39, 75, 190 }, // Heart and Mind
			{ 39, 77, 370 }, // In Between
			{ 39, 147, 159 }, // Gaol
			{ 39, 149, 148 }, // Emotion
			{ 39, 150, 331 }, // Scape Sad
			{ 39, 151, 478 }, // The Cellar Dwellers
			{ 39, 152, 133 }, // The Tower
			{ 39, 153, 82 }, // Waterfall
			{ 39, 154, 109 }, // Theme
			{ 39, 155, 66 }, // Legion
			{ 39, 156, 322 }, // Out of the Deep
			{ 39, 158, 517 }, // Subterranea
			{ 40, 46, 128 }, // Grumpy
			{ 40, 47, 188 }, // In the Manor
			{ 40, 48, 185 }, // Magic Dance
			{ 40, 49, 27 }, // Attack 4
			{ 40, 50, 152 }, // Ballad Of Enchantment
			{ 40, 51, 191 }, // Knightly
			{ 40, 52, 133 }, // The Tower
			{ 40, 53, 193 }, // Mellow
			{ 40, 54, 109 }, // Theme
			{ 40, 56, 290 }, // Saga
			{ 40, 57, 289 }, // Rellekka
			{ 40, 58, 289 }, // Rellekka
			{ 40, 60, 285 }, // Etceteria
			{ 40, 69, 148 }, // Emotion
			{ 40, 70, 296 }, // Technology
			{ 40, 71, 308 }, // Suspicious
			{ 40, 74, 419 }, // Pheasant Peasant
			{ 40, 75, 158 }, // Quest
			{ 40, 147, 29 }, // Attack 6
			{ 40, 148, 68 }, // Cavern
			{ 40, 149, 27 }, // Attack 4
			{ 40, 150, 102 }, // Alone
			{ 40, 151, 478 }, // The Cellar Dwellers
			{ 40, 153, 346 }, // Goblin Game
			{ 40, 154, 109 }, // Theme
			{ 41, 40, 588 }, // Pest Control
			{ 41, 41, 587 }, // Null and Void
			{ 41, 46, 71 }, // Chompy Hunt
			{ 41, 48, 161 }, // Long Ago
			{ 41, 49, 167 }, // Fanfare 3
			{ 41, 50, 70 }, // Upcoming
			{ 41, 51, 99 }, // Baroque
			{ 41, 52, 81 }, // Wonderous
			{ 41, 53, 60 }, // Lasting
			{ 41, 54, 140 }, // Talking Forest
			{ 41, 55, 20 }, // Lullaby
			{ 41, 56, 290 }, // Saga
			{ 41, 57, 289 }, // Rellekka
			{ 41, 58, 289 }, // Rellekka
			{ 41, 73, 107 }, // Miles Away
			{ 41, 75, 143 }, // Down To Earth
			{ 41, 79, 393 }, // Path of Peril
			{ 41, 81, 568 }, // Storm Brew
			{ 41, 146, 71 }, // Chompy Hunt
			{ 41, 148, 363 }, // 7th Realm
			{ 41, 149, 363 }, // 7th Realm
			{ 41, 150, 481 }, // Catch me if you can
			{ 41, 151, 169 }, // Crystal Sword
			{ 41, 152, 63 }, // Chain Of Command
			{ 41, 153, 63 }, // Chain Of Command
			{ 41, 154, 63 }, // Chain Of Command
			{ 41, 156, 316 }, // The Navigator
			{ 41, 157, 295 }, // Warrior
			{ 42, 42, 306 }, // Island Life
			{ 42, 43, 9 }, // Kingdom
			{ 42, 49, 164 }, // Landlubber
			{ 42, 50, 115 }, // Jungly 2
			{ 42, 51, 91 }, // Riverside
			{ 42, 52, 192 }, // Trinity
			{ 42, 53, 184 }, // Magical Journey
			{ 42, 54, 7 }, // Overture
			{ 42, 55, 21 }, // Monarch Waltz
			{ 42, 56, 293 }, // Legend
			{ 42, 57, 291 }, // Borderland
			{ 42, 58, 291 }, // Borderland
			{ 42, 59, 291 }, // Borderland
			{ 42, 69, 282 }, // Chamber
			{ 42, 70, 278 }, // Deep Down
			{ 42, 71, 278 }, // Deep Down
			{ 42, 75, 146 }, // Zealot
			{ 42, 76, 378 }, // Forgotten
			{ 42, 79, 393 }, // Path of Peril
			{ 42, 142, 312 }, // Find My Way
			{ 42, 143, 311 }, // Showdown
			{ 42, 147, 362 }, // Karamja Jam
			{ 42, 148, 362 }, // Karamja Jam
			{ 42, 149, 364 }, // Pathways
			{ 42, 151, 17 }, // Escape
			{ 42, 152, 192 }, // Trinity
			{ 42, 153, 28 }, // Attack 5
			{ 42, 154, 88 }, // Twilight
			{ 42, 156, 340 }, // Masquerade
			{ 43, 42, 160 }, // Army Of Darkness
			{ 43, 43, 303 }, // Monkey Madness
			{ 43, 44, 9 }, // Kingdom
			{ 43, 45, 129 }, // Spooky Jungle
			{ 43, 46, 114 }, // Jungly 1
			{ 43, 47, 117 }, // Jungly 3
			{ 43, 48, 58 }, // Nomad
			{ 43, 49, 55 }, // High Seas
			{ 43, 50, 6 }, // Jolly-R
			{ 43, 51, 119 }, // Fishing
			{ 43, 52, 324 }, // Background
			{ 43, 53, 74 }, // Lightwalk
			{ 43, 54, 104 }, // Camelot
			{ 43, 55, 104 }, // Camelot
			{ 43, 56, 293 }, // Legend
			{ 43, 57, 356 }, // Settlement
			{ 43, 58, 4 }, // Hells Bells
			{ 43, 60, 335 }, // Romancing the Crone
			{ 43, 69, 277 }, // Haunted Mine
			{ 43, 70, 282 }, // Chamber
			{ 43, 73, 148 }, // Emotion
			{ 43, 75, 65 }, // Miracle Dance
			{ 43, 77, 378 }, // Forgotten
			{ 43, 143, 307 }, // Temple
			{ 43, 145, 265 }, // Superstition
			{ 43, 146, 114 }, // Jungly 1
			{ 43, 149, 248 }, // Aztec
			{ 43, 153, 19 }, // Arabique
			{ 43, 156, 341 }, // The Slayer
			{ 43, 157, 357 }, // Cave of Beasts
			{ 43, 158, 261 }, // Marzipan
			{ 44, 45, 172 }, // Jungle Island
			{ 44, 46, 90 }, // Ambient Jungle
			{ 44, 47, 165 }, // Tribal
			{ 44, 48, 162 }, // Tribal Background
			{ 44, 49, 172 }, // Jungle Island
			{ 44, 50, 170 }, // The Shadow
			{ 44, 51, 170 }, // The Shadow
			{ 44, 52, 324 }, // Background
			{ 44, 53, 119 }, // Fishing
			{ 44, 54, 87 }, // Ice Melody
			{ 44, 55, 9 }, // Kingdom
			{ 44, 56, 187 }, // Tremble
			{ 44, 57, 257 }, // Sojourn
			{ 44, 58, 292 }, // Stranded
			{ 44, 59, 294 }, // Frostbite
			{ 44, 71, 504 }, // Fangs for the Memory
			{ 44, 75, 52 }, // Serene
			{ 44, 79, 491 }, // Rat Hunt
			{ 44, 148, 162 }, // Tribal Background
			{ 44, 149, 336 }, // Dangerous Road
			{ 44, 150, 25 }, // Attack 2
			{ 44, 152, 179 }, // Underground
			{ 44, 153, 19 }, // Arabique
			{ 44, 154, 100 }, // Beyond
			{ 44, 155, 100 }, // Beyond
			{ 44, 157, 261 }, // Marzipan
			{ 44, 158, 369 }, // Time to Mine
			{ 44, 159, 396 }, // Land of the Dwarves
			{ 45, 42, 190 }, // Heart and Mind
			{ 45, 45, 78 }, // Reggae
			{ 45, 46, 94 }, // Tribal 2
			{ 45, 47, 89 }, // Reggae 2
			{ 45, 48, 479 }, // Jungle Troubles
			{ 45, 49, 92 }, // Sea Shanty
			{ 45, 50, 138 }, // Emperor
			{ 45, 51, 107 }, // Miles Away
			{ 45, 52, 186 }, // Arrival
			{ 45, 53, 18 }, // Horizon
			{ 45, 54, 77 }, // Splendour
			{ 45, 55, 149 }, // Principality
			{ 45, 56, 258 }, // Contest
			{ 45, 57, 257 }, // Sojourn
			{ 45, 58, 292 }, // Stranded
			{ 45, 69, 524 }, // Xenophobe
			{ 45, 71, 242 }, // Time Out
			{ 45, 73, 83 }, // Big Chords
			{ 45, 75, 57 }, // Rune Essence
			{ 45, 79, 482 }, // Rat a Tat Tat
			{ 45, 145, 100 }, // Beyond
			{ 45, 146, 103 }, // Oriental
			{ 45, 148, 129 }, // Spooky Jungle
			{ 45, 150, 138 }, // Emperor
			{ 45, 151, 53 }, // Royale
			{ 45, 152, 173 }, // Dunjun
			{ 45, 153, 178 }, // Courage
			{ 45, 154, 178 }, // Courage
			{ 45, 156, 153 }, // Expedition
			{ 45, 157, 264 }, // Mad Eadgar
			{ 45, 158, 395 }, // Tale of Keldagrim
			{ 45, 159, 395 }, // Tale of Keldagrim
			{ 46, 45, 78 }, // Reggae
			{ 46, 46, 94 }, // Tribal 2
			{ 46, 47, 166 }, // Fanfare 2
			{ 46, 48, 515 }, // Mudskipper Melody
			{ 46, 49, 180 }, // Attention
			{ 46, 50, 12 }, // Long Way Home
			{ 46, 51, 127 }, // Nightfall
			{ 46, 52, 72 }, // Fanfare
			{ 46, 53, 54 }, // Scape Soft
			{ 46, 54, 23 }, // Gnome
			{ 46, 55, 34 }, // Wonder
			{ 46, 56, 113 }, // Lightness
			{ 46, 57, 183 }, // Troubled
			{ 46, 58, 43 }, // Wilderness 3
			{ 46, 59, 37 }, // Deep Wildy
			{ 46, 60, 5 }, // Sad Meadow
			{ 46, 61, 52 }, // Serene
			{ 46, 148, 576 }, // Davy Jones' Locker
			{ 46, 149, 108 }, // Starlight
			{ 46, 150, 490 }, // Sarim's Vermin
			{ 46, 152, 173 }, // Dunjun
			{ 46, 153, 325 }, // Cave Background
			{ 46, 161, 52 }, // Serene
			{ 47, 47, 62 }, // Newbie Melody
			{ 47, 48, 62 }, // Newbie Melody
			{ 47, 49, 105 }, // Tomorrow
			{ 47, 50, 35 }, // Sea Shanty 2
			{ 47, 51, 49 }, // Wander
			{ 47, 52, 15 }, // Workshop
			{ 47, 53, 150 }, // Gnome Theme
			{ 47, 54, 102 }, // Alone
			{ 47, 55, 96 }, // Inspiration
			{ 47, 56, 160 }, // Army Of Darkness
			{ 47, 57, 66 }, // Legion
			{ 47, 58, 159 }, // Gaol
			{ 47, 59, 43 }, // Wilderness 3
			{ 47, 60, 98 }, // Forever
			{ 47, 61, 334 }, // Pirates of Peril
			{ 47, 73, 505 }, // Pharaoh's Tomb
			{ 47, 75, 412 }, // Into the Abyss
			{ 47, 77, 402 }, // The Rogues Den
			{ 47, 79, 403 }, // The Far Side
			{ 47, 85, 304 }, // Marooned
			{ 47, 149, 529 }, // Woe of the Wyvern
			{ 47, 152, 325 }, // Cave Background
			{ 47, 153, 325 }, // Cave Background
			{ 47, 160, 26 }, // Attack 3
			{ 47, 161, 68 }, // Cavern
			{ 48, 47, 62 }, // Newbie Melody
			{ 48, 48, 62 }, // Newbie Melody
			{ 48, 49, 85 }, // Vision
			{ 48, 50, 3 }, // Unknown Land
			{ 48, 51, 151 }, // Start
			{ 48, 52, 333 }, // Spooky
			{ 48, 53, 141 }, // Barbarianism
			{ 48, 54, 98 }, // Forever
			{ 48, 55, 182 }, // Dangerous
			{ 48, 56, 8 }, // Wildwood
			{ 48, 57, 176 }, // Undercurrent
			{ 48, 58, 435 }, // Wilderness
			{ 48, 59, 43 }, // Wilderness 3
			{ 48, 60, 98 }, // Forever
			{ 48, 61, 13 }, // Mage Arena
			{ 48, 148, 144 }, // Scape Cave
			{ 48, 149, 85 }, // Vision
			{ 48, 150, 144 }, // Scape Cave
			{ 48, 151, 144 }, // Scape Cave
			{ 48, 152, 338 }, // Tiptoe
			{ 48, 153, 141 }, // Barbarianism
			{ 48, 154, 98 }, // Forever
			{ 48, 155, 98 }, // Forever
			{ 48, 156, 98 }, // Forever
			{ 49, 45, 352 }, // Scarab
			{ 49, 46, 263 }, // Bandit Camp
			{ 49, 47, 79 }, // The Desert
			{ 49, 48, 62 }, // Newbie Melody
			{ 49, 49, 64 }, // Book Of Spells
			{ 49, 50, 327 }, // Dream
			{ 49, 51, 163 }, // Flute Salad
			{ 49, 52, 116 }, // Greatness
			{ 49, 53, 175 }, // Spirit
			{ 49, 54, 56 }, // Doorways
			{ 49, 55, 113 }, // Lightness
			{ 49, 56, 10 }, // Moody
			{ 49, 57, 43 }, // Wilderness 3
			{ 49, 58, 67 }, // Close Quarters
			{ 49, 59, 189 }, // Wolf Mountain
			{ 49, 60, 332 }, // Scape Wild
			{ 49, 61, 106 }, // Expanse
			{ 49, 75, 418 }, // Corporal Punishment
			{ 49, 149, 389 }, // Cave of the Goblins
			{ 49, 150, 343 }, // Monster Melee
			{ 49, 152, 528 }, // Victory is Mine
			{ 49, 153, 330 }, // Cellar Song
			{ 49, 154, 144 }, // Scape Cave
			{ 50, 43, 383 }, // City of the Dead
			{ 50, 46, 267 }, // Sunburn
			{ 50, 47, 79 }, // The Desert
			{ 50, 48, 124 }, // Arabian 3
			{ 50, 49, 145 }, // Yesteryear
			{ 50, 50, 76 }, // Harmony
			{ 50, 51, 2 }, // Autumn Voyage
			{ 50, 52, 106 }, // Expanse
			{ 50, 53, 125 }, // Garden
			{ 50, 54, 177 }, // Adventure
			{ 50, 55, 169 }, // Crystal Sword
			{ 50, 56, 337 }, // Faithless
			{ 50, 57, 332 }, // Scape Wild
			{ 50, 58, 120 }, // Shining
			{ 50, 59, 189 }, // Wolf Mountain
			{ 50, 60, 332 }, // Scape Wild
			{ 50, 61, 127 }, // Nightfall
			{ 50, 145, 359 }, // Sarcophagus
			{ 50, 146, 266 }, // Bone Dry
			{ 50, 148, 397 }, // Tears of Guthix
			{ 50, 149, 181 }, // Crystal Cave
			{ 50, 150, 46 }, // Harmony 2
			{ 50, 152, 125 }, // Garden
			{ 50, 153, 125 }, // Garden
			{ 50, 154, 144 }, // Scape Cave
			{ 51, 43, 383 }, // City of the Dead
			{ 51, 44, 387 }, // Sphinx
			{ 51, 46, 174 }, // Desert Voyage
			{ 51, 47, 174 }, // Desert Voyage
			{ 51, 48, 69 }, // Egypt
			{ 51, 49, 50 }, // Al Kharid
			{ 51, 50, 36 }, // Arabian
			{ 51, 51, 123 }, // Arabian 2
			{ 51, 52, 111 }, // Still Night
			{ 51, 53, 157 }, // Medieval
			{ 51, 54, 93 }, // Parade
			{ 51, 55, 121 }, // Forbidden
			{ 51, 56, 337 }, // Faithless
			{ 51, 57, 326 }, // Dark
			{ 51, 58, 14 }, // Witching
			{ 51, 59, 182 }, // Dangerous
			{ 51, 60, 331 }, // Scape Sad
			{ 51, 61, 329 }, // Regal
			{ 51, 143, 388 }, // Mirage
			{ 51, 147, 168 }, // Lonesome
			{ 51, 150, 407 }, // The Lost Melody
			{ 51, 153, 594 }, // No Way Out
			{ 51, 154, 144 }, // Scape Cave
			{ 52, 44, 505 }, // Pharaoh's Tomb
			{ 52, 45, 267 }, // Sunburn
			{ 52, 46, 351 }, // Dynasty
			{ 52, 47, 174 }, // Desert Voyage
			{ 52, 48, 69 }, // Egypt
			{ 52, 49, 50 }, // Al Kharid
			{ 52, 50, 47 }, // Duel Arena
			{ 52, 51, 122 }, // Shine
			{ 52, 52, 75 }, // Venture
			{ 52, 53, 20 }, // Lullaby
			{ 52, 54, 93 }, // Parade
			{ 52, 55, 121 }, // Forbidden
			{ 52, 56, 179 }, // Underground
			{ 52, 57, 326 }, // Dark
			{ 52, 58, 14 }, // Witching
			{ 52, 59, 182 }, // Dangerous
			{ 52, 60, 331 }, // Scape Sad
			{ 52, 61, 586 }, // Everlasting Fire
			{ 52, 62, 160 }, // Army Of Darkness
			{ 52, 145, 464 }, // The Genie
			{ 52, 149, 462 }, // Spirits of the Elid
			{ 52, 151, 534 }, // Mind over Matter
			{ 52, 152, 45 }, // Venture 2
			{ 52, 153, 45 }, // Venture 2
			{ 53, 45, 447 }, // Over to Nardah
			{ 53, 46, 465 }, // Desert Heat
			{ 53, 48, 377 }, // The Golem
			{ 53, 49, 36 }, // Arabian
			{ 53, 50, 286 }, // Shadowland
			{ 53, 51, 154 }, // Bone Dance
			{ 53, 52, 245 }, // Natural
			{ 53, 53, 84 }, // Dead Quiet
			{ 53, 54, 48 }, // Morytania
			{ 53, 55, 339 }, // The Terrible Tower
			{ 53, 150, 11 }, // Spooky 2
			{ 53, 152, 246 }, // Grotto
			{ 53, 154, 156 }, // Mausoleum
			{ 54, 48, 377 }, // The Golem
			{ 54, 49, 501 }, // Distant Land
			{ 54, 51, 286 }, // Shadowland
			{ 54, 52, 241 }, // Stagnant
			{ 54, 53, 244 }, // Waterlogged
			{ 54, 54, 61 }, // Village
			{ 54, 55, 344 }, // Fenkenstrain's Refrain
			{ 54, 148, 260 }, // Insect Queen
			{ 54, 151, 287 }, // Lair
			{ 54, 153, 319 }, // Stillness
			{ 54, 155, 342 }, // Body Parts
			{ 55, 51, 380 }, // Dance of the Undead
			{ 55, 54, 288 }, // Deadlands
			{ 55, 151, 381 }, // Dangerous Way
			{ 55, 154, 345 }, // Barking Mad
			{ 56, 54, 288 }, // Deadlands
			{ 56, 55, 353 }, // Shipwrecked
			{ 57, 46, 530 }, // In the Brine
			{ 57, 54, 355 }, // The Other Side
			{ 57, 154, 354 }, // Phasmatys
			{ 57, 155, 471 }, // Brew Hoo Hoo!
			{ 59, 55, 358 } // Dragontooth Island
	};

	/**
	 * Checks how many areas we have loaded.
	 * 
	 * @param c
	 *            Client.
	 */
	public static void checkMusic(Player c) {
		for (int[] aMUSIC_DATA : MUSIC_DATA) {
			if (c.getX() / 64 == aMUSIC_DATA[0]
					&& c.getY() / 64 == aMUSIC_DATA[1]) {
				if (c.getTemporary("CURRENT_SONG") == null
						|| (Integer) c.getTemporary("CURRENT_SONG") != aMUSIC_DATA[2]) {
					c.getPacketSender().sendMessage(
							"@gre@Play Music Has Music:@bla@ " + aMUSIC_DATA[0]
									+ " : " + aMUSIC_DATA[1]);
				}
				return;
			}
		}
		c.getPacketSender().sendMessage(
				"@red@Play Music No Music:@bla@ " + c.getX() / 64 + " : "
						+ c.getY() / 64);
	}

	/**
	 * Checks which song is played in which region.
	 * 
	 * @param c
	 *            the player.
	 */
	public static void playMusic(Player c) {
		int regionX = c.getX() / 64;
		int regionY = c.getY() / 64;
		for (int[] aMUSIC_DATA : MUSIC_DATA) {
			if (regionX == aMUSIC_DATA[0] && regionY == aMUSIC_DATA[1]) {
				int songId = aMUSIC_DATA[2];
				if (regionX == 48 && regionY == 54) {
					int[] edgeVilleSongs = { 98, 111, 127, 157, 106 };
					songId = edgeVilleSongs[Misc.random(edgeVilleSongs.length - 1)];
				} else if (regionX == 43 && regionY == 50) {
					int[] karamjaSongs = { 327, 6 };
					songId = karamjaSongs[Misc.random(karamjaSongs.length - 1)];
				} else if (regionX == 39 && regionY == 54) {
					int[] waterfall = { 82, 32 };
					songId = waterfall[Misc.random(waterfall.length - 1)];
				}

				Integer currentSong = (Integer) c.getTemporary("CURRENT_SONG");
				if (currentSong == null || currentSong != songId) {
					if (c.getPlayList().auto) {
						c.addTemporary("CURRENT_SONG", songId);
						c.getPacketSender().sendSong(songId);
					}
					c.getPlayList().playSong(songId);
				}
				return;
			}
		}
	}
}
