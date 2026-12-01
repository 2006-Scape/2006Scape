package com.rs2.game.objects.impl;

import com.rs2.GameEngine;
import com.rs2.game.objects.ObjectDefaults;
import com.rs2.game.objects.Objects;
import com.rs2.game.players.Player;
import com.rs2.world.clip.Region;

/**
 * Feb 17, 2018 : 6:44:26 AM
 * OpenObject.java
 *
 * @author Andrew (Mr Extremez)
 */
public class OpenObject {

    /**
     * Object old
     * Object new
     */
    private static final int[][] OBJECT_DATA = {
            { 375, 378 }, { 6910, 378 }, { 3193, 3194 },
            { 2693, 3194 }, { 388, 389 }, { 350, 351 },
            { 348, 349 }, { 5622, 5623 }, { 2612, 2613 },
            { 352, 353 }, { 398, 399 }, { 376, 379 }
    };

    public static void interactObject(Player player, int objectType) {
        for (final int[] element : OBJECT_DATA) {
            int newId = -1;
            if (objectType == element[0]) {
                newId = element[1];
            } else if (objectType == element[1]) {
                newId = element[0];
            }
            if (newId != -1) {
                int x = player.objectX;
                int y = player.objectY;
                int h = player.getH();
                int face = ObjectDefaults.getObjectFace(player, objectType);
                Objects regionObj = Region.getObject(objectType, x, y, h);
                int type = regionObj != null ? regionObj.objectType : 10;
                Objects existing = GameEngine.objectHandler.objectExists(x, y, h);
                if (existing != null) {
                    GameEngine.objectHandler.removeObject(existing);
                }
                Objects newObj = new Objects(newId, x, y, h, face, type, 0);
                GameEngine.objectHandler.addObject(newObj);
                GameEngine.objectHandler.placeObject(newObj);
                Region.removeObject(objectType, x, y, h, type, face);
                Region.addObject(newId, x, y, h, type, face, false);
                player.startAnimation(832);
                return;
            }
        }
    }
}
