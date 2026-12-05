package com.rs2.game.content.minigames;

import org.junit.Test;

import static org.junit.Assert.*;

public class TreasureTrailsTest {
    @Test public void checksTheCurrentStepAndPlane() {
        assertTrue(TreasureTrails.atWaypoint(0, 0, 3222, 3218, 0));
        assertFalse(TreasureTrails.atWaypoint(0, 1, 3222, 3218, 0));
        assertTrue(TreasureTrails.atWaypoint(0, 1, 3107, 3248, 0));
        assertFalse(TreasureTrails.atWaypoint(0, 1, 3108, 3248, 0));
        assertTrue(TreasureTrails.atWaypoint(2, 2, 2808, 10002, 0));
        assertFalse(TreasureTrails.atWaypoint(2, 2, 2808, 10002, 1));
    }
}
