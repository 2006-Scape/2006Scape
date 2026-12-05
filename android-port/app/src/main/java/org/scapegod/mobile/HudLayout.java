package org.scapegod.mobile;

/** HUD geometry shared by drawing and touch dispatch. */
final class HudLayout {
    enum Tab { MAP, SKILLS, INVENTORY, EQUIPMENT }

    static final int SIDEBAR_X = 545;
    static final Box MAP = new Box(574, 40, 162, 162);
    static final Box ROTATE = new Box(556, 251, 195, 42);
    static final Box CHAT = new Box(12, 375, 596, 116);
    static final Box LOGOUT = new Box(625, 438, 128, 45);
    static final int[] GEAR_IDS = {0, 1, 2, 3, 4, 5, 7, 9, 10, 12, 13};
    static final String[] GEAR_NAMES = {"Head", "Cape", "Neck", "Weapon", "Body", "Shield",
            "Legs", "Hands", "Feet", "Ring", "Ammo"};
    private static final int[] GEAR_COLUMNS = {1, 0, 2, 0, 1, 2, 1, 0, 1, 0, 2};
    private static final int[] GEAR_ROWS = {0, 0, 0, 1, 1, 1, 2, 2, 3, 3, 3};

    static Box tab(int index) {
        return new Box(550 + index * 52, 305, 49, 52);
    }

    static Box inventory(int slot) {
        return new Box(554 + slot % 4 * 50, 42 + slot / 4 * 36, 46, 33);
    }

    static Box skill(int index) {
        return new Box(552 + index % 3 * 68, 42 + index / 3 * 36, 65, 33);
    }

    static Box gear(int index) {
        return new Box(557 + GEAR_COLUMNS[index] * 67, 45 + GEAR_ROWS[index] * 61, 60, 55);
    }

    static Tab tabAt(int x, int y) {
        Tab[] tabs = Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            if (tab(i).contains(x, y)) return tabs[i];
        }
        return null;
    }

    static int itemAt(Tab tab, int x, int y) {
        if (tab == Tab.INVENTORY) {
            for (int i = 0; i < 28; i++) {
                if (inventory(i).contains(x, y)) return i;
            }
        } else if (tab == Tab.EQUIPMENT) {
            for (int i = 0; i < GEAR_IDS.length; i++) {
                if (gear(i).contains(x, y)) return GEAR_IDS[i];
            }
        }
        return -1;
    }

    static final class Box {
        final int x, y, width, height;

        Box(int x, int y, int width, int height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }

        boolean contains(int px, int py) {
            return px >= x && px < x + width && py >= y && py < y + height;
        }
    }
}
