package org.scapegod.mobile;

import org.junit.Test;

import java.io.File;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class OriginalSceneTest {
    private static final int X = 3094;
    private static final int Y = 3107;
    private static final int WIDTH = 520;
    private static final int HEIGHT = 350;

    private static OriginalScene cacheScene() {
        return new OriginalScene(new File("../../2006Scape Server/data/cache"));
    }

    @Test public void rendersCacheTerrainAndChangesCameraAndPose() throws Exception {
        OriginalScene scene = cacheScene();
        int[] stationary = frame(scene, X, Y, 0, 0, WIDTH, HEIGHT, 1, null);
        assertEquals(WIDTH * HEIGHT, stationary.length);
        assertTrue(Arrays.stream(stationary).distinct().count() > 200);
        assertTrue(Arrays.stream(stationary).allMatch(color -> color >>> 24 == 255));
        assertNotNull(Texture.aBackgroundArray1474s[0]);

        int[] rotated = frame(scene, X, Y, 0, 1, WIDTH, HEIGHT, 1, null);
        assertFalse(Arrays.equals(stationary, rotated));

        WorldState.Actor walking = new WorldState.Actor(null, 1, -1, 0, 0);
        int[] walkStart = frame(scene, X, Y, 0, 1, WIDTH, HEIGHT, 2, walking);
        int[] walkLater = frame(scene, X, Y, 0, 1, WIDTH, HEIGHT, 15, walking);
        assertFalse(Arrays.equals(walkStart, walkLater));

        int[] resized = frame(scene, 3222, 3218, 0, 3, 800, 350, 21, null);
        assertEquals(800 * 350, resized.length);
        assertTrue(Arrays.stream(resized).distinct().count() > 200);
        int[] upstairs = frame(scene, 3200, 3200, 1, 2, WIDTH, HEIGHT, 22, null);
        assertTrue(Arrays.stream(upstairs).distinct().count() > 100);
    }

    @Test public void picksWorldTileFromRenderedGround() throws Exception {
        OriginalScene scene = cacheScene();
        int[] tile = null;
        for (int y = 200; y <= 300 && tile == null; y += 10) {
            tile = scene.render(X, Y, 0, 14, 1, 0, new int[0], null,
                    new int[0][], WIDTH, HEIGHT, 1, 260, y);
        }
        assertNotNull(tile);
        assertEquals(0, tile[2]);
        assertTrue(Math.abs(tile[0] - X) <= 8 && Math.abs(tile[1] - Y) <= 8);
    }

    private static int[] frame(OriginalScene scene, int x, int y, int plane, int rotation,
                               int width, int height, int cycle, WorldState.Actor actor) throws Exception {
        return scene.render(x, y, plane, 14, rotation, 0, new int[0], actor,
                new int[0][], width, height, cycle, -1, -1);
    }
}
