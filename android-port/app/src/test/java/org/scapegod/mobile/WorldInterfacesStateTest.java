package org.scapegod.mobile;

import org.junit.Test;
import static org.junit.Assert.*;

public class WorldInterfacesStateTest {
    @Test public void npcDialogueReplacesTheWelcomeScreenAndCanClose() {
        WorldInterfacesState state = new WorldInterfacesState();
        assertTrue(state.update(97, 2, new byte[]{59, (byte) 140}, 0));
        assertEquals(15244, state.main);
        assertTrue(state.update(164, 2, new byte[]{18, 19}, 0));
        assertEquals(4882, state.chat);
        assertEquals(-1, state.main);
        assertTrue(state.update(164, 2, new byte[]{-1, -1}, 0));
        assertEquals(-1, state.chat);
        assertEquals(-1, state.main);
    }

    @Test public void inventoryOverlayReplacesBothWorldBlockingInterfaces() {
        WorldInterfacesState state = new WorldInterfacesState();
        state.update(164, 2, new byte[]{18, 19}, 0);
        assertTrue(state.update(248, 4, new byte[]{(byte) 136, (byte) 108, 0, 0}, 0));
        assertEquals(35052, state.main);
        assertEquals(-1, state.chat);
        assertTrue(state.update(142, 2, new byte[]{0, 0}, 0));
        assertEquals(-1, state.main);
        assertEquals(-1, state.chat);
    }
}
