package com.rs2.game.npcs.drops;

import com.google.gson.Gson;
import com.rs2.util.Misc;
import com.rs2.util.NpcDrop;

import java.io.IOException;
import java.io.FileReader;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Npc Drops Handler
 *
 * @author Andrew (Mr Extremez), SandroC
 */

public class NPCDropsHandler {
    private static volatile Map<Integer, NpcDrop> npcDrops = Collections.emptyMap();
    /*public static int // found on http://runescape.wikia.com/wiki/Drop rate
            ALWAYS    = 0,
            COINSRATE = 3,
            COMMON    = 32,
            UNCOMMON  = 64,
            RARE      = 256,
            VERY_RARE = 512;*/

    public static void loadItemDropData() {
        try (FileReader reader = new FileReader("./data/cfg/npcdrops.json")) {
            NpcDrop[] entries = new Gson().fromJson(reader, NpcDrop[].class);
            if (entries == null) throw new IOException("Missing NPC drop data");
            Map<Integer, NpcDrop> indexed = new LinkedHashMap<>();
            for (NpcDrop entry : entries) {
                if (entry == null || entry.getItems() == null || indexed.putIfAbsent(entry.getId(), entry) != null) {
                    throw new IOException("Invalid or duplicate NPC drop table");
                }
            }
            npcDrops = Collections.unmodifiableMap(indexed);
        } catch (IOException | com.google.gson.JsonParseException error) {
            System.err.println("Unable to load NPC drop tables: " + error.getMessage());
        }
    }

    /**
     * Handles the npc drops for the npc id.
     *
     * @param npcId id of the npc
     *
     * @return Items dropped by that npc
     */
    public static ItemDrop[] getNpcDrops(String npc, int npcId) {
        NpcDrop npcDrop = npcDrops.get(npcId);
        if (npcDrop != null) {
            return npcDrop.getItems();
        }

        return new ItemDrop[]{
                new ItemDrop(526, 1, 0),
                new ItemDrop(995, new int[]{ 1, 10 }, 3),
                new ItemDrop(2677, 1, 512) };
    }

    /**
     * Misc.random in shorter form
     *
     * @param max max number
     *
     * @return random number from 0->max
     */
    public static int r(int max) {
        return Misc.random(max);
    }

    public static NpcDrop[] getNpcDrops() {
        return npcDrops.values().toArray(new NpcDrop[0]);
    }

}
