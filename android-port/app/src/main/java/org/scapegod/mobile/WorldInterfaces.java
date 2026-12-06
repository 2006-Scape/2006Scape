package org.scapegod.mobile;

import java.util.Map;

final class WorldInterfaces {
    static final int[] STYLE={9125,9128,9126,9127};
    static final String[] STYLE_NAMES={"Accurate","Aggressive","Defensive","Controlled"};
    static final int[] PRAYER={21233,21234,21235,70080,70082,21236,21237,21238,21239,
            21240,21241,70084,70086,21242,21243,21244,21245,21246,21247,70088,70090,
            2171,2172,2173,70092,70094};
    static final int[] PRAYER_LEVEL={1,4,7,8,9,10,13,16,19,22,25,26,27,28,31,34,37,40,43,44,45,46,49,52,60,70};
    static final int[] PRAYER_GLOW={83,84,85,601,602,86,87,88,89,90,91,603,604,92,93,94,95,96,97,605,606,98,99,100,607,608};
    static final String[] PRAYER_NAMES={"Thick Skin","Burst of Strength","Clarity of Thought",
            "Sharp Eye","Mystic Will","Rock Skin","Superhuman Strength","Improved Reflexes",
            "Rapid Restore","Rapid Heal","Protect Item","Hawk Eye","Mystic Lore","Steel Skin",
            "Ultimate Strength","Incredible Reflexes","Protect from Magic","Protect from Missiles",
            "Protect from Melee","Eagle Eye","Mystic Might","Retribution","Redemption",
            "Smite","Chivalry","Piety"};
    static final int[][] SPECIAL={
        {4151,48023,12335},{859,29113,7561},{861,29113,7561},{4587,29163,7611},
        {1377,29063,7511},{4153,29038,7486},{1249,29238,7686},{1215,29138,7586},
        {1231,29138,7586},{5680,29138,7586},{5698,29138,7586},{1305,29138,7586},{1434,29188,7636}
    };
    // Quest journal buttons and labels exposed by the server quest table.
    static final int[][] QUEST={
        {28164,7332},
        {28165,7333},
        {28168,7336},
        {28172,7340},
        {28178,7346},
        {28173,7341},
        {28175,7343},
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
        "Pirate's Treasure",
        "Romeo and Juliet",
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
            if(label!=null&&!label.isEmpty()) {
                String state=label.startsWith("@gre@")?"Completed":label.startsWith("@yel@")?"In progress":"Not started";
                names[i]=label.replaceAll("@[a-zA-Z0-9]{3}@","")+" — "+state;
            }
        }
        return names;
    }
}
