package org.scapegod.mobile;

/** Immutable local appearance and movement sequences from the player update block. */
final class PlayerAppearance {
    final int gender;
    final int[] parts = new int[12];
    final int[] colors = new int[5];
    final int stand;
    final int walk;
    final int run;

    PlayerAppearance(byte[] data) {
        Stream stream = new Stream(data);
        gender = stream.readUnsignedByte();
        stream.readUnsignedWord(); // Head and skull icons.
        for (int i = 0; i < parts.length; i++) {
            int prefix = stream.readUnsignedByte();
            if (prefix != 0) {
                parts[i] = prefix << 8 | stream.readUnsignedByte();
                if (i == 0 && parts[i] == 65535) {
                    stream.readUnsignedWord(); // NPC transformation ID.
                    break;
                }
            }
        }
        for (int i = 0; i < colors.length; i++) {
            colors[i] = stream.readUnsignedByte();
        }
        stand = stream.readUnsignedWord();
        stream.readUnsignedWord(); // Standing turn.
        walk = stream.readUnsignedWord();
        stream.readUnsignedWord(); // Turn around.
        stream.readUnsignedWord(); // Turn right.
        stream.readUnsignedWord(); // Turn left.
        run = stream.readUnsignedWord();
    }
}
