package org.scapegod.mobile;

import org.junit.Test;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

public class WorldStateTest {
    @Test public void teleportStillUpdatesPositionWhenAppearanceAndAnimationArePresent() throws Exception {
        byte[] packet = new byte[6];
        int bit = put(packet, 0, 1, 1);
        bit = put(packet, bit, 2, 3);
        bit = put(packet, bit, 2, 1);
        bit = put(packet, bit, 1, 1);
        bit = put(packet, bit, 1, 1);
        bit = put(packet, bit, 7, 48);
        bit = put(packet, bit, 7, 50);
        bit = put(packet, bit, 8, 1);
        bit = put(packet, bit, 1, 1);
        bit = put(packet, bit, 2, 3);
        put(packet, bit, 11, 2047);

        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        DataOutputStream appearance = new DataOutputStream(buffer);
        appearance.write(new byte[]{1, -1, 0});
        appearance.writeShort(256 + 45);
        appearance.write(new byte[11]);
        appearance.write(new byte[]{1, 2, 3, 4, 5});
        for (int id : new int[]{808, 0, 819, 0, 0, 0, 824}) appearance.writeShort(id);

        ByteArrayOutputStream update = new ByteArrayOutputStream();
        update.write(packet);
        update.write(new byte[]{0x18, 0x12, 0x01, (byte) -3, (byte) -buffer.size()});
        buffer.writeTo(update);

        WorldState world = new WorldState();
        world.packet(81, update.toByteArray());
        assertEquals(50, world.x);
        assertEquals(48, world.y);
        assertEquals(1, world.plane);
        WorldState.Actor actor = world.actor();
        assertEquals(274, actor.animation);
        assertEquals(3, actor.delay);
        assertNotNull(actor.appearance);
        assertEquals(301, actor.appearance.parts[0]);
        assertEquals(824, actor.appearance.run);
    }

    private static int put(byte[] data, int start, int bits, int value) {
        for (int i = bits - 1; i >= 0; i--, start++) {
            data[start >> 3] |= ((value >> i) & 1) << (7 - (start & 7));
        }
        return start;
    }
}
