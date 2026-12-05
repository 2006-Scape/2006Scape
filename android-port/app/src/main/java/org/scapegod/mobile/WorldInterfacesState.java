package org.scapegod.mobile;

/** Tracks the two interface surfaces that can block world input in the original client. */
final class WorldInterfacesState {
    int main = -1;
    int chat = -1;

    boolean update(int opcode, int size, byte[] packet, int offset) {
        switch (opcode) {
            case 97:
                if (size != 2) return false;
                main = word(packet, offset);
                chat = -1;
                return true;
            case 164:
                if (size != 2) return false;
                chat = wordLE(packet, offset);
                main = -1;
                return true;
            case 248:
                if (size != 4) return false;
                main = ((packet[offset] & 255) << 8) | ((packet[offset + 1] - 128) & 255);
                if (main == 65535) main = -1;
                chat = -1;
                return true;
            case 142:
                if (size != 2) return false;
                // A sidebar overlay leaves the world viewport available.
                clear();
                return true;
            case 219:
                clear();
                return true;
            default:
                return false;
        }
    }

    void clear() {
        main = -1;
        chat = -1;
    }

    private static int word(byte[] packet, int offset) {
        int id = ((packet[offset] & 255) << 8) | (packet[offset + 1] & 255);
        return id == 65535 ? -1 : id;
    }

    private static int wordLE(byte[] packet, int offset) {
        int id = ((packet[offset + 1] & 255) << 8) | (packet[offset] & 255);
        return id == 65535 ? -1 : id;
    }
}
