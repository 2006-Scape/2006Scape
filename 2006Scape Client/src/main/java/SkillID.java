/**
 * Skill ID constants for the 2006Scape Client Plugin & Script API.
 */
public final class SkillID {

    public static final int ATTACK = 0;
    public static final int DEFENCE = 1;
    public static final int STRENGTH = 2;
    public static final int HITPOINTS = 3;
    public static final int RANGED = 4;
    public static final int PRAYER = 5;
    public static final int MAGIC = 6;
    public static final int COOKING = 7;
    public static final int WOODCUTTING = 8;
    public static final int FLETCHING = 9;
    public static final int FISHING = 10;
    public static final int FIREMAKING = 11;
    public static final int CRAFTING = 12;
    public static final int SMITHING = 13;
    public static final int MINING = 14;
    public static final int HERBLORE = 15;
    public static final int AGILITY = 16;
    public static final int THIEVING = 17;
    public static final int SLAYER = 18;
    public static final int FARMING = 19;
    public static final int RUNECRAFTING = 20;

    public static final String[] SKILL_NAMES = {
        "Attack", "Defence", "Strength", "Hitpoints", "Ranged",
        "Prayer", "Magic", "Cooking", "Woodcutting", "Fletching",
        "Fishing", "Firemaking", "Crafting", "Smithing", "Mining",
        "Herblore", "Agility", "Thieving", "Slayer", "Farming", "Runecrafting"
    };

    public static String getSkillName(int id) {
        if (id >= 0 && id < SKILL_NAMES.length) {
            return SKILL_NAMES[id];
        }
        return "Unknown";
    }

    public static boolean isCombatSkill(int id) {
        return id == ATTACK || id == DEFENCE || id == STRENGTH
                || id == HITPOINTS || id == RANGED || id == MAGIC;
    }

    private SkillID() {}
}
