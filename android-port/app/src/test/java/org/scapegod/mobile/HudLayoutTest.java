package org.scapegod.mobile;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class HudLayoutTest {
    @Test public void navigationTargetsMatchTheirDrawnButtons() {
        HudLayout.Tab[] tabs = HudLayout.Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            HudLayout.Box box = HudLayout.tab(i);
            assertEquals(tabs[i], HudLayout.tabAt(box.x, box.y));
            assertEquals(tabs[i], HudLayout.tabAt(box.x + box.width - 1, box.y + box.height - 1));
            assertNull(HudLayout.tabAt(box.x + box.width, box.y));
        }
    }

    @Test public void inventoryAndEquipmentHitTargetsUseServerSlotIds() {
        for (int slot = 0; slot < 28; slot++) {
            HudLayout.Box box = HudLayout.inventory(slot);
            assertEquals(slot, HudLayout.itemAt(HudLayout.Tab.INVENTORY, box.x + 4, box.y + 4));
            assertEquals(-1, HudLayout.itemAt(HudLayout.Tab.INVENTORY, box.x + box.width, box.y));
        }
        int[] expected = {0, 1, 2, 3, 4, 5, 7, 9, 10, 12, 13};
        for (int i = 0; i < expected.length; i++) {
            HudLayout.Box box = HudLayout.gear(i);
            assertEquals(expected[i], HudLayout.itemAt(HudLayout.Tab.EQUIPMENT, box.x + 4, box.y + 4));
            assertEquals(-1, HudLayout.itemAt(HudLayout.Tab.SKILLS, box.x + 4, box.y + 4));
        }
    }

    @Test public void onlyValidOccupiedSlotsAreActionable() {
        String status = "WORLD: Player 1,2 | Inventory 0:7,-1:0,17:0,broken | Equipment pending";
        String[] items = MobileHud.field(status, "Inventory ").split(",");
        assertEquals(0, MobileHud.slot(items, 0).id);
        assertEquals(7, MobileHud.slot(items, 0).quantity);
        assertNull(MobileHud.slot(items, 1));
        assertNull(MobileHud.slot(items, 2));
        assertNull(MobileHud.slot(items, 3));
        assertNull(MobileHud.slot(items, 4));
        assertNull(MobileHud.slot(MobileHud.field(status, "Equipment ").split(","), 0));
    }
}
