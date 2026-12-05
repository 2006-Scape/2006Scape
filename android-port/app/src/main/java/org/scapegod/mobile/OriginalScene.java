package org.scapegod.mobile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/** Bridges the installed cache and mobile world position to the software scene graph. */
final class OriginalScene {
    private static final int REGION_SIZE = 64;
    private static final int SCENE_SIZE = 104;
    private static final int PITCH = 288;
    static final int[] VARBIT_MASKS = new int[32];
    static int[] settings;
    static int tick;
    private static OriginalScene active;
    private static final int[][] BODY_COLORS = {
        {6798, 107, 10283, 16, 4797, 7744, 5799, 4634, 33697, 22433, 2983, 54193},
        {8741, 12, 64030, 43162, 7735, 8404, 1701, 38430, 24094, 10153, 56621, 4783, 1341, 16578, 35003, 25239},
        {25238, 8742, 12, 64030, 43162, 7735, 8404, 1701, 38430, 24094, 10153, 56621, 4783, 1341, 16578, 35003},
        {4626, 11146, 6439, 12, 4758, 10270},
        {4550, 4537, 5681, 5673, 5790, 6806, 8076, 4574}
    };
    private static final int[] HAIR_COLORS = {9104, 10275, 7595, 3610, 7975, 8526, 918, 38802, 24466, 10145, 58654, 5027, 1457, 16565, 34991, 25486};
    static {
        for (int i = 0; i < VARBIT_MASKS.length; i++) {
            VARBIT_MASKS[i] = (int) ((1L << (i + 1)) - 1);
        }
    }

    private static final class ModelReadException extends RuntimeException {
        ModelReadException(IOException cause) {
            super(cause);
        }
    }

    private final File directory;
    private final Map<Integer, int[]> regions = new HashMap<>();
    private Decompressor models;
    private WorldController world;
    private byte[][][] tileFlags;
    private int[][][] heights;
    private int baseX, baseY, scenePlane = -1;
    private int viewportWidth, viewportHeight;
    private int[] pixels;
    private Model avatar;
    private int[] equipped;
    private int sequenceId = -1;
    private int frame;
    private int frameStart;
    private PlayerAppearance lastAppearance;
    private int lastActionRevision = -1;
    private int actionDelayUntil;
    private boolean actionFinished;

    OriginalScene(File directory) {
        this.directory = directory;
    }

    private RandomAccessFile open(String suffix) throws IOException {
        return new RandomAccessFile(new File(directory, "main_file_cache." + suffix), "r");
    }

    private static StreamLoader archive(Decompressor index, int id) throws IOException {
        byte[] data = index.decompress(id);
        if (data == null) {
            throw new IOException("Missing cache archive " + id);
        }
        return new StreamLoader(data);
    }

    private static byte[] unpack(Decompressor index, int id) throws IOException {
        byte[] compressed = id == 65535 ? null : index.decompress(id);
        if (compressed == null) {
            return null;
        }
        try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(compressed));
             ByteArrayOutputStream data = new ByteArrayOutputStream()) {
            byte[] chunk = new byte[8192];
            for (int read; (read = gzip.read(chunk)) != -1;) {
                data.write(chunk, 0, read);
            }
            return data.toByteArray();
        }
    }

    private void initialize(RandomAccessFile data, int modelCount) throws IOException {
        try (RandomAccessFile archives = open("idx0"); RandomAccessFile animations = open("idx2")) {
            Decompressor index = new Decompressor(data, archives, 1);
            Stream map = new Stream(archive(index, 5).getDataForName("map_index"));
            while (map.currentOffset + 7 <= map.buffer.length) {
                int key = map.readUnsignedWord();
                regions.put(key, new int[]{map.readUnsignedWord(), map.readUnsignedWord()});
                map.readUnsignedByte();
            }
            StreamLoader config = archive(index, 2);
            Flo.unpackConfig(config);
            Animation.unpackConfig(config);
            ObjectDef.unpackConfig(config);
            IDK.unpackConfig(config);
            Varp.unpackConfig(config);
            VarBit.unpackConfig(config);
            settings = new int[Varp.cache.length];
            Class36.method528(65535);
            Decompressor animationIndex = new Decompressor(data, animations, 3);
            for (int i = 0; i < animations.length() / 6; i++) {
                byte[] animation = unpack(animationIndex, i);
                if (animation != null) {
                    Class36.method529(animation);
                }
            }
            Texture.lowMem = false;
            WorldController.lowMem = false;
            ObjectManager.lowMem = false;
            ObjectDef.lowMem = false;
            Texture.method366();
            Texture.method368(archive(index, 6));
            Texture.method372(0.8);
            Texture.method367();
            Model.method459(modelCount, new OnDemandFetcherParent() {
                @Override public void method548(int id) {
                    try {
                        byte[] model = unpack(models, id);
                        if (model != null) {
                            Model.method460(model, id);
                        }
                    } catch (IOException error) {
                        throw new ModelReadException(error);
                    }
                }
            });
            ObjectDef.mruNodes1.unlinkAll();
            ObjectDef.mruNodes2.unlinkAll();
            scenePlane = -1;
            viewportWidth = 0;
            avatar = null;
        }
    }

    private void loadRegion(RandomAccessFile data, int x, int y, int plane) throws IOException {
        baseX = (x / 8 - 6) * 8;
        baseY = (y / 8 - 6) * 8;
        tileFlags = new byte[4][SCENE_SIZE][SCENE_SIZE];
        heights = new int[4][SCENE_SIZE + 1][SCENE_SIZE + 1];
        world = new WorldController(heights);
        world.initToNull();
        ObjectManager builder = new ObjectManager(tileFlags, heights);
        ObjectManager.anInt131 = plane;
        CollisionMap[] collision = {new CollisionMap(), new CollisionMap(), new CollisionMap(), new CollisionMap()};
        List<byte[]> locations = new ArrayList<>();
        List<int[]> offsets = new ArrayList<>();
        List<int[]> missing = new ArrayList<>();
        boolean loaded = false;
        try (RandomAccessFile mapFile = open("idx4")) {
            Decompressor mapIndex = new Decompressor(data, mapFile, 5);
            for (int rx = baseX >> 6; rx <= (baseX + SCENE_SIZE - 1) >> 6; rx++) {
                for (int ry = baseY >> 6; ry <= (baseY + SCENE_SIZE - 1) >> 6; ry++) {
                    int dx = rx * REGION_SIZE - baseX;
                    int dy = ry * REGION_SIZE - baseY;
                    int[] ids = regions.get(rx << 8 | ry);
                    byte[] land = ids == null ? null : unpack(mapIndex, ids[0]);
                    if (land == null) {
                        missing.add(new int[]{dx, dy});
                        continue;
                    }
                    builder.method180(land, dy, dx, baseX, baseY, collision);
                    loaded = true;
                    byte[] objects = unpack(mapIndex, ids[1]);
                    if (objects != null) {
                        locations.add(objects);
                        offsets.add(new int[]{dx, dy});
                    }
                }
            }
        }
        if (!loaded) {
            throw new IOException("No cached terrain near " + x + "," + y);
        }
        for (int[] offset : missing) {
            builder.method174(offset[1], REGION_SIZE, REGION_SIZE, offset[0]);
        }
        for (int i = 0; i < locations.size(); i++) {
            int[] offset = offsets.get(i);
            builder.method190(offset[0], collision, offset[1], world, locations.get(i));
        }
        builder.method171(collision, world);
        world.method275(0);
        scenePlane = plane;
    }

    private int groundHeight(int x, int y, int plane) {
        int tx = x >> 7;
        int ty = y >> 7;
        if (plane < 3 && (tileFlags[1][tx][ty] & 2) != 0) {
            plane++;
        }
        int[][] height = heights[plane];
        int fx = x & 127;
        int fy = y & 127;
        int south = (height[tx][ty] * (128 - fx) + height[tx + 1][ty] * fx) >> 7;
        int north = (height[tx][ty + 1] * (128 - fx) + height[tx + 1][ty + 1] * fx) >> 7;
        return (south * (128 - fy) + north * fy) >> 7;
    }

    private int visiblePlane(int cameraX, int cameraY, int playerX, int playerY, int plane) {
        int x = Math.max(0, Math.min(SCENE_SIZE - 1, cameraX >> 7));
        int y = Math.max(0, Math.min(SCENE_SIZE - 1, cameraY >> 7));
        int endX = playerX >> 7;
        int endY = playerY >> 7;
        int dx = Math.abs(endX - x);
        int dy = Math.abs(endY - y);
        int error = dx - dy;
        while (true) {
            if ((tileFlags[plane][x][y] & 4) != 0) return plane;
            if (x == endX && y == endY) return 3;
            int twiceError = 2 * error;
            if (twiceError > -dy) {
                error -= dy;
                x += Integer.compare(endX, x);
            }
            if (twiceError < dx) {
                error += dx;
                y += Integer.compare(endY, y);
            }
        }
    }

    private Model player(int[] gear, WorldState.Actor actor, int[][] wornParts) {
        PlayerAppearance appearance = actor == null ? null : actor.appearance;
        if (avatar == null || lastAppearance != appearance || (appearance == null && !Arrays.equals(equipped, gear))) {
            List<Model> parts = new ArrayList<>();
            if (appearance != null && appearance.parts[0] != 65535) {
                for (int i = 0; i < appearance.parts.length; i++) {
                    int id = appearance.parts[i];
                    if (id >= 256 && id < 512 && id - 256 < IDK.cache.length) {
                        IDK kit = IDK.cache[id - 256];
                        if (kit.method537()) {
                            Model part = kit.method538();
                            if (part != null) parts.add(part);
                        }
                    } else if (i < wornParts.length && wornParts[i] != null) {
                        int[] worn = wornParts[i];
                        List<Model> itemParts = new ArrayList<>(3);
                        for (int j = 1; j < worn.length; j++) {
                            Model part = Model.method462(worn[j]);
                            if (part != null) itemParts.add(part);
                        }
                        if (!itemParts.isEmpty()) {
                            Model item = new Model(itemParts.size(), itemParts.toArray(new Model[0]));
                            item.method475(0, worn[0], 0);
                            parts.add(item);
                        }
                    }
                }
            }
            if (parts.isEmpty()) {
                boolean[] body = new boolean[7];
                for (IDK kit : IDK.cache) {
                    int type = kit.anInt657;
                    if (type >= 0 && type < body.length && !body[type] && !kit.aBoolean662 && kit.method537()) {
                        Model part = kit.method538();
                        if (part != null) {
                            parts.add(part);
                            body[type] = true;
                        }
                    }
                }
                for (int id : gear) {
                    Model part = Model.method462(id);
                    if (part != null) parts.add(part);
                }
            }
            if (parts.isEmpty()) return null;
            avatar = new Model(parts.size(), parts.toArray(new Model[0]));
            if (appearance != null) {
                for (int i = 0; i < BODY_COLORS.length; i++) {
                    int color = appearance.colors[i];
                    if (color > 0 && color < BODY_COLORS[i].length) {
                        avatar.method476(BODY_COLORS[i][0], BODY_COLORS[i][color]);
                        if (i == 1) avatar.method476(HAIR_COLORS[0], HAIR_COLORS[color]);
                    }
                }
            }
            avatar.method469();
            avatar.method479(64, 850, -30, -50, -30, true);
            lastAppearance = appearance;
            equipped = gear.clone();
        }

        int motion = actor == null ? 0 : actor.motion;
        int movement = motion == 2 ? 824 : motion == 1 ? 819 : 808;
        if (appearance != null) {
            int id = motion == 2 ? appearance.run : motion == 1 ? appearance.walk : appearance.stand;
            if (id >= 0 && id < Animation.anims.length) movement = id;
        }
        boolean useAction = false;
        if (actor != null) {
            if (actor.revision != lastActionRevision) {
                lastActionRevision = actor.revision;
                actionDelayUntil = tick + actor.delay;
                actionFinished = false;
                sequenceId = -1;
            }
            useAction = !actionFinished && tick >= actionDelayUntil && actor.animation >= 0
                    && actor.animation < Animation.anims.length;
        }
        int animation = useAction ? actor.animation : movement;
        if (animation != sequenceId) {
            sequenceId = animation;
            frame = 0;
            frameStart = tick;
        }
        Animation sequence = Animation.anims[animation];
        if (tick - frameStart > 100 || tick < frameStart) {
            frameStart = tick;
        }
        while (tick - frameStart > sequence.method258(frame)) {
            frameStart += sequence.method258(frame) + 1;
            frame++;
            if (frame == sequence.anInt352) {
                frame = 0;
                if (useAction) {
                    actionFinished = true;
                    return player(gear, actor, wornParts);
                }
            }
        }
        int transform = sequence.anIntArray353[frame];
        Model pose = Model.aModel_1621;
        pose.method464(avatar, Class36.method532(transform));
        pose.method470(transform);
        pose.method466();
        return pose;
    }

    int[] render(int x, int y, int plane, int radius, int rotation, float heading,
                 int[] gear, WorldState.Actor actor, int[][] wornParts, int width, int height, int cycle,
                 int pickX, int pickY) throws IOException {
        // The original renderer owns static raster, texture, model and visibility state.
        synchronized (OriginalScene.class) {
            return renderFrame(x, y, plane, radius, rotation, heading, gear, actor, wornParts,
                    width, height, cycle, pickX, pickY);
        }
    }

    private int[] renderFrame(int x, int y, int plane, int radius, int rotation, float heading,
                              int[] gear, WorldState.Actor actor, int[][] wornParts, int width, int height,
                              int cycle, int pickX, int pickY) throws IOException {
        tick = cycle;
        try (RandomAccessFile data = open("dat"); RandomAccessFile modelFile = open("idx1")) {
            models = new Decompressor(data, modelFile, 2);
            if (active != this) {
                active = null;
                initialize(data, (int) (modelFile.length() / 6));
                active = this;
            }
            if (scenePlane != plane || x < baseX + 24 || x >= baseX + 80 || y < baseY + 24 || y >= baseY + 80) {
                scenePlane = -1;
                loadRegion(data, x, y, plane);
            }
            if (width != viewportWidth || height != viewportHeight) {
                viewportWidth = width;
                viewportHeight = height;
                pixels = new int[width * height];
                DrawingArea.initDrawingArea(height, width, pixels);
                Texture.method365(width, height);
                int[] samples = new int[9];
                for (int i = 0; i < samples.length; i++) {
                    int pitch = 143 + i * 32;
                    samples[i] = (600 + pitch * 3) * Model.modelIntArray1[pitch] >> 16;
                }
                WorldController.method310(500, 800, width, height, samples);
            }

            int playerX = ((x - baseX) << 7) + 64;
            int playerY = ((y - baseY) << 7) + 64;
            int elevation = groundHeight(playerX, playerY, plane);
            int distance = 500 + radius * 54;
            int yaw = (rotation * 512 + 256) & 2047;
            int horizontal = distance * Model.modelIntArray2[PITCH] >> 16;
            int cameraX = playerX + (horizontal * Model.modelIntArray1[yaw] >> 16);
            int cameraY = playerY - (horizontal * Model.modelIntArray2[yaw] >> 16);
            int cameraZ = elevation - 96 - (distance * Model.modelIntArray1[PITCH] >> 16);
            int orientation = Math.round(heading * (1024f / (float) Math.PI)) & 2047;
            Arrays.fill(pixels, 0x101412);
            if (pickX >= 0) {
                world.method312(pickY, pickX);
            }
            world.method285(plane, orientation, elevation, -1, playerY, 60, playerX, player(gear, actor, wornParts), false);
            try {
                world.method313(cameraX, cameraY, yaw, cameraZ,
                        visiblePlane(cameraX, cameraY, playerX, playerY, plane), PITCH);
            } finally {
                world.clearObj5Cache();
            }
            if (pickX >= 0) {
                return WorldController.anInt470 < 0 ? null
                        : new int[]{baseX + WorldController.anInt470, baseY + WorldController.anInt471, plane};
            }
            int[] framePixels = pixels.clone();
            for (int i = 0; i < framePixels.length; i++) {
                framePixels[i] |= 0xff000000;
            }
            return framePixels;
        } catch (ModelReadException error) {
            throw (IOException) error.getCause();
        } finally {
            models = null;
        }
    }
}
