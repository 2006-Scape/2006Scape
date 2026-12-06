package org.scapegod.mobile;

/** Immutable local appearance and movement sequences from the player update block. */
final class PlayerAppearance {
    final int gender, prayerIcon, skullIcon;
    final String name;
    final int npcId,combatLevel;
    final int[] parts = new int[12];
    final int[] colors = new int[5];
    final int stand;
    final int standTurn, turnAround, turnRight, turnLeft;
    final int walk;
    final int run;

    PlayerAppearance(byte[] data) {
        Stream stream = new Stream(data);
        gender = stream.readUnsignedByte();
        prayerIcon=stream.readSignedByte();
        skullIcon=stream.readSignedByte();
        int morph = -1;
        for (int i = 0; i < parts.length; i++) {
            int prefix = stream.readUnsignedByte();
            if (prefix != 0) {
                parts[i] = prefix << 8 | stream.readUnsignedByte();
                if (i == 0 && parts[i] == 65535) {
                    morph = stream.readUnsignedWord();
                    break;
                }
            }
        }
        for (int i = 0; i < colors.length; i++) {
            colors[i] = stream.readUnsignedByte();
        }
        stand = stream.readUnsignedWord();
        standTurn = stream.readUnsignedWord();
        walk = stream.readUnsignedWord();
        turnAround = stream.readUnsignedWord();
        turnRight = stream.readUnsignedWord();
        turnLeft = stream.readUnsignedWord();
        run = stream.readUnsignedWord();
        npcId = morph;
        long encoded = data.length - stream.currentOffset >= 8 ? stream.readQWord() : 0;
        combatLevel=data.length>stream.currentOffset?stream.readUnsignedByte():-1;
        StringBuilder decoded = new StringBuilder();
        while (encoded > 0) {
            decoded.append("_abcdefghijklmnopqrstuvwxyz0123456789".charAt((int)(encoded % 37)));
            encoded /= 37;
        }
        name = decoded.reverse().toString().replace('_',' ');
    }
}
