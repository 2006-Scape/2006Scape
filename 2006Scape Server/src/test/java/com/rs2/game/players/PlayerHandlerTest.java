package com.rs2.game.players;

import com.rs2.game.npcs.Npc;
import com.rs2.game.npcs.NpcHandler;
import com.rs2.util.Stream;
import org.apollo.util.security.IsaacRandom;
import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.*;

public class PlayerHandlerTest {
    @Test public void reservesAnAccountAndDoesNotOverwriteADisconnectingSlot() {
        Player[] saved = PlayerHandler.players;
        PlayerHandler.players = new Player[saved.length];
        try {
            PlayerHandler handler = new PlayerHandler();
            Client first = new Client(null);
            first.playerName = "example";
            assertTrue(handler.newPlayerClient(first));
            first.disconnected = true;
            Client duplicate = new Client(null);
            duplicate.playerName = "EXAMPLE";
            assertFalse(handler.newPlayerClient(duplicate));
            Client distinct = new Client(null);
            distinct.playerName = "different";
            assertTrue(handler.newPlayerClient(distinct));
            assertSame(first, PlayerHandler.players[first.playerId]);
            assertNotEquals(first.playerId, distinct.playerId);
        } finally {
            PlayerHandler.players = saved;
        }
    }

    @Test public void crowdedNpcUpdatesRespectTheWireCountAndDropReplacedIdentities() {
        Npc[] saved = NpcHandler.npcs;
        NpcHandler.npcs = new Npc[saved.length];
        try {
            PlayerHandler handler = new PlayerHandler();
            Client viewer = new Client(null);
            viewer.absX = 3200;
            viewer.absY = 3200;
            for (int i = 1; i <= 260; i++) {
                Npc npc = new Npc(i, 1);
                npc.absX = 3202;
                npc.absY = 3202;
                NpcHandler.npcs[i] = npc;
            }
            handler.updateNPC(viewer, updateStream());
            assertEquals(255, viewer.npcListSize);
            Npc removed = viewer.npcList[0];
            NpcHandler.npcs[removed.npcId] = null;
            Stream update = updateStream();
            handler.updateNPC(viewer, update);
            assertEquals(255, update.buffer[3] & 0xff);
            assertEquals(255, viewer.npcListSize);
            assertFalse(Arrays.asList(viewer.npcList).subList(0, viewer.npcListSize).contains(removed));
        } finally {
            NpcHandler.npcs = saved;
        }
    }

    private static Stream updateStream() {
        Stream stream = new Stream(new byte[8192]);
        stream.packetEncryption = new IsaacRandom(new int[4]);
        return stream;
    }
}
