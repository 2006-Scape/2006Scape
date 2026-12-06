package org.scapegod.mobile;

/** Display metadata for the server's combat spell and teleport tables. */
final class Spellbook {
    static final class Spell {
        final int id,level;
        final String name;
        final boolean ancient,teleport;
        final int[] ingredients;
        Spell(int id,int level,String name,boolean ancient,boolean teleport,int... ingredients){
            this.id=id;this.level=level;this.name=name;this.ancient=ancient;this.teleport=teleport;
            this.ingredients=ingredients;
        }
    }
    static final Spell[] SPELLS={
        new Spell(1152, 1, "Wind Strike", false, false, 556, 1, 558, 1),
        new Spell(1154, 5, "Water Strike", false, false, 555, 1, 556, 1, 558, 1),
        new Spell(1156, 9, "Earth Strike", false, false, 557, 2, 556, 1, 558, 1),
        new Spell(1158, 13, "Fire Strike", false, false, 554, 3, 556, 2, 558, 1),
        new Spell(1160, 17, "Wind Bolt", false, false, 556, 2, 562, 1),
        new Spell(1163, 23, "Water Bolt", false, false, 556, 2, 555, 2, 562, 1),
        new Spell(1166, 29, "Earth Bolt", false, false, 556, 2, 557, 3, 562, 1),
        new Spell(1169, 35, "Fire Bolt", false, false, 556, 3, 554, 4, 562, 1),
        new Spell(1172, 41, "Wind Blast", false, false, 556, 3, 560, 1),
        new Spell(1175, 47, "Water Blast", false, false, 556, 3, 555, 3, 560, 1),
        new Spell(1177, 53, "Earth Blast", false, false, 556, 3, 557, 4, 560, 1),
        new Spell(1181, 59, "Fire Blast", false, false, 556, 4, 554, 5, 560, 1),
        new Spell(1183, 62, "Wind Wave", false, false, 556, 5, 565, 1),
        new Spell(1185, 65, "Water Wave", false, false, 556, 5, 555, 7, 565, 1),
        new Spell(1188, 70, "Earth Wave", false, false, 556, 5, 557, 7, 565, 1),
        new Spell(1189, 75, "Fire Wave", false, false, 556, 5, 554, 7, 565, 1),
        new Spell(1153, 3, "Confuse", false, false, 555, 3, 557, 2, 559, 1),
        new Spell(1157, 11, "Weaken", false, false, 555, 3, 557, 2, 559, 1),
        new Spell(1161, 19, "Curse", false, false, 555, 2, 557, 3, 559, 1),
        new Spell(1542, 66, "Vulnerability", false, false, 557, 5, 555, 5, 566, 1),
        new Spell(1543, 73, "Enfeeble", false, false, 557, 8, 555, 8, 566, 1),
        new Spell(1562, 80, "Stun", false, false, 557, 12, 555, 12, 556, 1),
        new Spell(1572, 20, "Bind", false, false, 557, 3, 555, 3, 561, 2),
        new Spell(1582, 50, "Snare", false, false, 557, 4, 555, 4, 561, 3),
        new Spell(1592, 79, "Entangle", false, false, 557, 5, 555, 5, 561, 4),
        new Spell(1171, 39, "Crumble Undead", false, false, 556, 2, 557, 2, 562, 1),
        new Spell(1539, 50, "Iban Blast", false, false, 554, 5, 560, 1),
        new Spell(12037, 50, "Magic Dart", false, false, 560, 1, 558, 4),
        new Spell(1190, 60, "Saradomin Strike", false, false, 554, 2, 565, 2, 556, 4),
        new Spell(1191, 60, "Claws of Guthix", false, false, 554, 1, 565, 2, 556, 4),
        new Spell(1192, 60, "Flames of Zamorak", false, false, 554, 4, 565, 2, 556, 1),
        new Spell(12445, 85, "Tele Block", false, false, 563, 1, 562, 1, 560, 1),
        new Spell(12939, 50, "Smoke Rush", true, false, 560, 2, 562, 2, 554, 1, 556, 1),
        new Spell(12987, 52, "Shadow Rush", true, false, 560, 2, 562, 2, 566, 1, 556, 1),
        new Spell(12901, 56, "Blood Rush", true, false, 560, 2, 562, 2, 565, 1),
        new Spell(12861, 58, "Ice Rush", true, false, 560, 2, 562, 2, 555, 2),
        new Spell(12963, 62, "Smoke Burst", true, false, 560, 2, 562, 4, 556, 2, 554, 2),
        new Spell(13011, 64, "Shadow Burst", true, false, 560, 2, 562, 4, 556, 2, 566, 2),
        new Spell(12919, 68, "Blood Burst", true, false, 560, 2, 562, 4, 565, 2),
        new Spell(12881, 70, "Ice Burst", true, false, 560, 2, 562, 4, 555, 4),
        new Spell(12951, 74, "Smoke Blitz", true, false, 560, 2, 554, 2, 565, 2, 556, 2),
        new Spell(12999, 76, "Shadow Blitz", true, false, 560, 2, 565, 2, 556, 2, 566, 2),
        new Spell(12911, 80, "Blood Blitz", true, false, 560, 2, 565, 4),
        new Spell(12871, 82, "Ice Blitz", true, false, 560, 2, 565, 2, 555, 3),
        new Spell(12975, 86, "Smoke Barrage", true, false, 560, 4, 565, 2, 556, 4, 554, 4),
        new Spell(13023, 88, "Shadow Barrage", true, false, 560, 4, 565, 2, 556, 4, 566, 3),
        new Spell(12929, 92, "Blood Barrage", true, false, 560, 4, 565, 4, 566, 1),
        new Spell(12891, 94, "Ice Barrage", true, false, 560, 4, 565, 2, 555, 6),
        new Spell(4140, 25, "Varrock teleport", false, true, 563, 1, 554, 1, 556, 3),
        new Spell(4143, 31, "Lumbridge teleport", false, true, 563, 1, 557, 1, 556, 3),
        new Spell(4146, 37, "Falador teleport", false, true, 563, 1, 555, 1, 556, 3),
        new Spell(4150, 45, "Camelot teleport", false, true, 563, 1, 556, 5),
        new Spell(6004, 51, "Ardougne teleport", false, true, 563, 2, 555, 2),
        new Spell(6005, 58, "Watchtower teleport", false, true, 563, 2, 557, 2),
        new Spell(29031, 61, "Trollheim teleport", false, true, 563, 2, 554, 2),
        new Spell(72038, 64, "Ape Atoll teleport", false, true, 563, 2, 554, 2, 555, 2, 1963, 1),
        new Spell(50235, 54, "Paddewwa teleport", true, true, 563, 2, 554, 1, 556, 1),
        new Spell(50245, 60, "Senntisten teleport", true, true, 566, 1, 563, 2),
        new Spell(50253, 66, "Kharyll teleport", true, true, 565, 1, 563, 2),
        new Spell(51005, 72, "Lassar teleport", true, true, 563, 2, 555, 4),
        new Spell(51013, 78, "Dareeyak teleport", true, true, 563, 2, 554, 3, 556, 2),
        new Spell(51023, 84, "Carrallangar teleport", true, true, 566, 2, 563, 2),
        new Spell(51031, 90, "Annakarl teleport", true, true, 565, 2, 563, 2),
        new Spell(51039, 96, "Ghorrock teleport", true, true, 563, 2, 555, 8),
    };
}
