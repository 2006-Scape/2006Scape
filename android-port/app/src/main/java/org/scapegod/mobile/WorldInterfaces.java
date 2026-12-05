package org.scapegod.mobile;

import java.util.Map;

final class WorldInterfaces {
    static final int[] STYLE={9125,9128,9126,9127};
    static final String[] STYLE_NAMES={"Accurate","Aggressive","Defensive","Controlled"};
    static final int[] PRAYER={21233,21234,21235,70080,70082,21236,21237,21238,21239,
            21240,21241,70084,70086,21242,21243,21244,21245,21246,21247,70088,70090,
            2171,2172,2173,70092,70094};
    static final String[] PRAYER_NAMES={"Thick Skin","Burst of Strength","Clarity of Thought",
            "Sharp Eye","Mystic Will","Rock Skin","Superhuman Strength","Improved Reflexes",
            "Hawk Eye","Mystic Lore","Protect Item","Eagle Eye","Mystic Might","Steel Skin",
            "Ultimate Strength","Incredible Reflexes","Protect from Magic","Protect from Missiles",
            "Protect from Melee","Precision Range","Precision Magic","Retribution","Redemption",
            "Smite","Chivalry","Piety"};
    static final int[] SPELL={1152,1154,1156,1158,1160,1163,1166,1169,1172,1175,1177,1181,1183,1185,1188,1189};
    static final String[] SPELL_NAMES={"Wind Strike","Water Strike","Earth Strike","Fire Strike",
            "Wind Bolt","Water Bolt","Earth Bolt","Fire Bolt","Wind Blast","Water Blast",
            "Earth Blast","Fire Blast","Wind Wave","Water Wave","Earth Wave","Fire Wave"};
    // Quest journal buttons and labels exposed by the server quest table.
    static final int[][] QUEST={
        {28164,7332},
        {28165,7333},
        {28168,7336},
        {28172,7340},
        {28178,7346},
        {28173,7341},
        {28169,7337},
        {28167,7335},
        {28176,7344},
        {28177,7345},
        {28179,7347},
        {28180,7348},
        {28187,7355},
        {28192,7360},
        {28199,7367},
    };
    static final String[] QUEST_NAMES={
        "Black Knights' Fortress",
        "Cook's Assistant",
        "Doric's Quest",
        "Imp Catcher",
        "The Knight's Sword",
        "Pirates Treasure",
        "Restless Ghost",
        "Rune Mysteries",
        "Sheep Shearer",
        "Shield of Arrav",
        "Vampyre Slayer",
        "Witchs Potion",
        "Druidic Ritual",
        "Gertrude's Cat",
        "Lost City",
    };

    static String[] questNames(Map<Integer,String> labels) {
        String[] names=QUEST_NAMES.clone();
        if(labels!=null)for(int i=0;i<names.length;i++) {
            String label=labels.get(QUEST[i][1]);
            if(label!=null&&!label.isEmpty())names[i]=label;
        }
        return names;
    }
}
