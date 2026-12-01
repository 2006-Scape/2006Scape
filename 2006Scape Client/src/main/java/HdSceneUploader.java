import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Direct port of 317HD / RLHD's SceneUploader:
 *  - Separates Opaque (shadow-casting, depth-writing) and Translucent (depth-tested, non-shadow-casting) geometry.
 *  - Converts visible RS2 ground tiles (Class43 & Class40) into 3D GPU vertices with
 *    smooth terrain normals, 3-vertex multi-material IDs (matA, matB, matC) for height-splatting,
 *    and world-space UVs.
 *  - Converts 3D Models (walls, roofs, trees, bushes, fountains, players, NPCs) into GPU vertices
 *    using uncorrupted hdVertexNormals and exact (P, M, N) texture triangle UV projection.
 */
public final class HdSceneUploader {

    // 16 floats (64 bytes, cache-line aligned) per vertex:
    // [0..2]  vec3 aPos         (worldX, worldY, worldZ)
    // [3..5]  vec3 aNormal      (nx, ny, nz)
    // [6..7]  vec2 aUv          (u, v)
    // [8..11] vec4 aColor       (r, g, b, alpha)
    // [12..15]vec4 aMatAndBary  (matA, matB, matC, baryIndex + surfaceType * 4.0)
    public static final int FLOATS_PER_VERTEX = 16;
    public static final int BYTES_PER_VERTEX = FLOATS_PER_VERTEX * 4;

    // Surface type constants encoded into aMatAndBary.w = baryIndex + surfaceType * 4.0
    public static final int SURF_TERRAIN = 0;
    public static final int SURF_MODEL = 1;
    public static final int SURF_WATER = 2;
    public static final int SURF_ACTOR = 3;
    public static final int SURF_WALL = 4;

    private static final float[] WATER_NORMAL = {0.0f, -1.0f, 0.0f};

    private static final int MAX_TERRAIN_VERTICES = 120000;
    private static final int MAX_OPAQUE_VERTICES = 400000;
    private static final int MAX_TRANS_VERTICES = 80000;
    private static final int MAX_CACHED_MODEL_FLOATS = 2000000; // 8 MB hard cap

    private static final class CachedModel {
        float[] opaque;
        int opaqueVerts;
        float[] trans;
        int transVerts;
        int surfType;
        int version;
        int totalFloats;
    }

    private final LinkedHashMap<Model, CachedModel> modelCache = new LinkedHashMap<>(256, 0.75f, true);
    private int cachedModelFloats = 0;

    private final float[] terrainStaging = new float[MAX_TERRAIN_VERTICES * FLOATS_PER_VERTEX];
    private final float[] opaqueStaging = new float[MAX_OPAQUE_VERTICES * FLOATS_PER_VERTEX];
    private final float[] transStaging = new float[MAX_TRANS_VERTICES * FLOATS_PER_VERTEX];
    private final FloatBuffer terrainBuffer;
    private final FloatBuffer opaqueBuffer;
    private final FloatBuffer transBuffer;
    private int terrainVertexCount = 0;
    private int opaqueVertexCount = 0;
    private int transVertexCount = 0;

    private final boolean[] vertexTouchesUnderlay = new boolean[16];
    private final boolean[] vertexTouchesOverlay = new boolean[16];

    private HdProceduralGenerator procGen;
    private WorldController worldController;

    public HdSceneUploader() {
        this.terrainBuffer = ByteBuffer.allocateDirect(MAX_TERRAIN_VERTICES * BYTES_PER_VERTEX)
                .order(ByteOrder.nativeOrder()).asFloatBuffer();
        this.opaqueBuffer = ByteBuffer.allocateDirect(MAX_OPAQUE_VERTICES * BYTES_PER_VERTEX)
                .order(ByteOrder.nativeOrder()).asFloatBuffer();
        this.transBuffer = ByteBuffer.allocateDirect(MAX_TRANS_VERTICES * BYTES_PER_VERTEX)
                .order(ByteOrder.nativeOrder()).asFloatBuffer();
    }

    public static final int CHUNKS_PER_AXIS = 4;
    public static final int CHUNKS_PER_PLANE = CHUNKS_PER_AXIS * CHUNKS_PER_AXIS; // 16 chunks (26x26 tiles each)
    public static final int CHUNK_TILE_SIZE = 26;
    public static final float CHUNK_RADIUS = 19.0f * 128.0f;

    private final float[][] staticTerrainBuckets = new float[4][];
    private final int[] staticTerrainVertCount = new int[4];
    private final float[][][] staticSceneryOpaqueBuckets = new float[4][CHUNKS_PER_PLANE][];
    private final int[][] staticSceneryOpaqueVertCount = new int[4][CHUNKS_PER_PLANE];
    private final float[][][] staticSceneryTransBuckets = new float[4][CHUNKS_PER_PLANE][];
    private final int[][] staticSceneryTransVertCount = new int[4][CHUNKS_PER_PLANE];
    private final int[][] staticSceneryChunkGen = new int[4][CHUNKS_PER_PLANE];
    private final boolean[] dirtyChunks = new boolean[CHUNKS_PER_PLANE];
    private int terrainGenerationId = 0;
    private boolean staticTerrainBuilt = false;
    private boolean staticSceneryBuilt = false;
    private boolean buildingStaticScenery = false;

    public void setSceneContext(HdProceduralGenerator procGen, WorldController worldController) {
        this.procGen = procGen;
        this.worldController = worldController;
        clearModelCache();
        buildStaticTerrain();
    }

    public int getTerrainGenerationId() {
        return terrainGenerationId;
    }

    public int getStaticTerrainVertexCount(int bucket) {
        return (bucket >= 0 && bucket < 4) ? staticTerrainVertCount[bucket] : 0;
    }

    public float[] getStaticTerrainBucket(int bucket) {
        return (bucket >= 0 && bucket < 4) ? staticTerrainBuckets[bucket] : null;
    }

    public float[] getOpaqueStaging() {
        return opaqueStaging;
    }

    public float[] getTransStaging() {
        return transStaging;
    }

    public int getStaticSceneryOpaqueCount(int bucket, int chunk) {
        return (bucket >= 0 && bucket < 4 && chunk >= 0 && chunk < CHUNKS_PER_PLANE) ? staticSceneryOpaqueVertCount[bucket][chunk] : 0;
    }

    public int getStaticSceneryTransCount(int bucket, int chunk) {
        return (bucket >= 0 && bucket < 4 && chunk >= 0 && chunk < CHUNKS_PER_PLANE) ? staticSceneryTransVertCount[bucket][chunk] : 0;
    }

    public float[] getStaticSceneryOpaqueBucket(int bucket, int chunk) {
        return (bucket >= 0 && bucket < 4 && chunk >= 0 && chunk < CHUNKS_PER_PLANE) ? staticSceneryOpaqueBuckets[bucket][chunk] : null;
    }

    public float[] getStaticSceneryTransBucket(int bucket, int chunk) {
        return (bucket >= 0 && bucket < 4 && chunk >= 0 && chunk < CHUNKS_PER_PLANE) ? staticSceneryTransBuckets[bucket][chunk] : null;
    }

    public int getStaticSceneryChunkGen(int bucket, int chunk) {
        return (bucket >= 0 && bucket < 4 && chunk >= 0 && chunk < CHUNKS_PER_PLANE) ? staticSceneryChunkGen[bucket][chunk] : 0;
    }

    public void invalidateChunk(int tx, int tz) {
        if (!staticSceneryBuilt || tx < 0 || tz < 0 || tx >= 104 || tz >= 104) return;
        int cx = Math.min(CHUNKS_PER_AXIS - 1, tx / CHUNK_TILE_SIZE);
        int cz = Math.min(CHUNKS_PER_AXIS - 1, tz / CHUNK_TILE_SIZE);
        dirtyChunks[cx * CHUNKS_PER_AXIS + cz] = true;
    }

    public void rebuildDirtyChunks() {
        if (!staticSceneryBuilt || worldController == null || worldController.groundArray == null) return;
        for (int c = 0; c < CHUNKS_PER_PLANE; c++) {
            if (dirtyChunks[c]) {
                dirtyChunks[c] = false;
                buildSingleSceneryChunk(c);
            }
        }
    }

    public FloatBuffer prepareStaticBuffer(float[] data, int vertexCount) {
        if (data == null || vertexCount <= 0) return null;
        int floatCount = vertexCount * FLOATS_PER_VERTEX;
        FloatBuffer fb = ByteBuffer.allocateDirect(floatCount * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        fb.put(data, 0, floatCount);
        ((Buffer) fb).position(0);
        return fb;
    }

    public FloatBuffer prepareStaticTerrainBucket(int bucket) {
        int count = getStaticTerrainVertexCount(bucket);
        if (count <= 0 || staticTerrainBuckets[bucket] == null) return null;
        ((Buffer) terrainBuffer).position(0);
        terrainBuffer.put(staticTerrainBuckets[bucket], 0, count * FLOATS_PER_VERTEX);
        ((Buffer) terrainBuffer).position(0);
        return terrainBuffer;
    }

    private void buildStaticTerrain() {
        staticTerrainBuilt = false;
        if (procGen == null || worldController == null || worldController.groundArray == null) {
            for (int b = 0; b < 4; b++) {
                staticTerrainBuckets[b] = null;
                staticTerrainVertCount[b] = 0;
            }
            terrainGenerationId++;
            return;
        }
        for (int bucket = 0; bucket < 4; bucket++) {
            terrainVertexCount = 0;
            for (int p = 0; p < 4; p++) {
                Ground[][] planeGrid = worldController.groundArray[p];
                if (planeGrid == null) continue;
                for (int tx = 0; tx < 104; tx++) {
                    for (int tz = 0; tz < 104; tz++) {
                        Ground g = planeGrid[tx][tz];
                        if (g == null) continue;
                        int minVis = Math.max(0, Math.min(3, g.anInt1321));
                        if (minVis != bucket) continue;
                        if (g.aClass30_Sub3_1329 != null) {
                            Ground bridge = g.aClass30_Sub3_1329;
                            HD317Pipeline.drawingPlane = 0;
                            if (bridge.aClass43_1311 != null) {
                                appendSimpleTileInternal(bridge.aClass43_1311, 0, tx, tz);
                            } else if (bridge.aClass40_1312 != null) {
                                appendShapedTileInternal(bridge.aClass40_1312, 0, tx, tz);
                            }
                        }
                        HD317Pipeline.drawingPlane = g.anInt1310;
                        if (g.aClass43_1311 != null) {
                            appendSimpleTileInternal(g.aClass43_1311, g.anInt1310, tx, tz);
                        } else if (g.aClass40_1312 != null) {
                            appendShapedTileInternal(g.aClass40_1312, g.anInt1310, tx, tz);
                        }
                    }
                }
            }
            staticTerrainVertCount[bucket] = terrainVertexCount;
            staticTerrainBuckets[bucket] = (terrainVertexCount > 0)
                    ? Arrays.copyOf(terrainStaging, terrainVertexCount * FLOATS_PER_VERTEX)
                    : null;
        }
        terrainVertexCount = 0;
        staticTerrainBuilt = true;
        if (HD317Pipeline.useStaticScenery) {
            buildStaticScenery();
        }
        terrainGenerationId++;
    }

    private void buildStaticScenery() {
        staticSceneryBuilt = false;
        for (int c = 0; c < CHUNKS_PER_PLANE; c++) {
            dirtyChunks[c] = false;
        }
        if (worldController == null || worldController.groundArray == null) {
            for (int b = 0; b < 4; b++) {
                for (int c = 0; c < CHUNKS_PER_PLANE; c++) {
                    staticSceneryOpaqueBuckets[b][c] = null;
                    staticSceneryOpaqueVertCount[b][c] = 0;
                    staticSceneryTransBuckets[b][c] = null;
                    staticSceneryTransVertCount[b][c] = 0;
                    staticSceneryChunkGen[b][c]++;
                }
            }
            return;
        }
        for (int c = 0; c < CHUNKS_PER_PLANE; c++) {
            buildSingleSceneryChunk(c);
        }
        staticSceneryBuilt = true;
    }

    private void buildSingleSceneryChunk(int chunkIdx) {
        int cx = chunkIdx / CHUNKS_PER_AXIS;
        int cz = chunkIdx % CHUNKS_PER_AXIS;
        int startX = cx * CHUNK_TILE_SIZE;
        int endX = (cx == CHUNKS_PER_AXIS - 1) ? 104 : startX + CHUNK_TILE_SIZE;
        int startZ = cz * CHUNK_TILE_SIZE;
        int endZ = (cz == CHUNKS_PER_AXIS - 1) ? 104 : startZ + CHUNK_TILE_SIZE;

        buildingStaticScenery = true;
        java.util.HashSet<Object5> seenObj5 = new java.util.HashSet<>();
        int camX = WorldController.anInt455;
        int camY = WorldController.anInt456;
        int camZ = WorldController.anInt457;
        java.util.ArrayList<float[]> opaqueChunks = new java.util.ArrayList<>();
        java.util.ArrayList<float[]> transChunks = new java.util.ArrayList<>();

        for (int bucket = 0; bucket < 4; bucket++) {
            opaqueVertexCount = 0;
            transVertexCount = 0;
            opaqueChunks.clear();
            transChunks.clear();
            for (int p = 0; p < 4; p++) {
                Ground[][] planeGrid = worldController.groundArray[p];
                if (planeGrid == null) continue;
                for (int tx = startX; tx < endX; tx++) {
                    for (int tz = startZ; tz < endZ; tz++) {
                        Ground g = planeGrid[tx][tz];
                        if (g == null) continue;
                        int minVis = Math.max(0, Math.min(3, g.anInt1321));
                        if (minVis != bucket) continue;

                        if (g.aClass30_Sub3_1329 != null) {
                            appendTileScenery(g.aClass30_Sub3_1329, 0, camX, camY, camZ, seenObj5, startX, endX, startZ, endZ);
                        }
                        appendTileScenery(g, g.anInt1310, camX, camY, camZ, seenObj5, startX, endX, startZ, endZ);

                        if (opaqueVertexCount >= MAX_OPAQUE_VERTICES - 20000) {
                            opaqueChunks.add(Arrays.copyOf(opaqueStaging, opaqueVertexCount * FLOATS_PER_VERTEX));
                            opaqueVertexCount = 0;
                        }
                        if (transVertexCount >= MAX_TRANS_VERTICES - 10000) {
                            transChunks.add(Arrays.copyOf(transStaging, transVertexCount * FLOATS_PER_VERTEX));
                            transVertexCount = 0;
                        }
                    }
                }
            }
            staticSceneryOpaqueBuckets[bucket][chunkIdx] = mergeChunks(opaqueChunks, opaqueStaging, opaqueVertexCount);
            staticSceneryOpaqueVertCount[bucket][chunkIdx] = (staticSceneryOpaqueBuckets[bucket][chunkIdx] != null)
                    ? staticSceneryOpaqueBuckets[bucket][chunkIdx].length / FLOATS_PER_VERTEX : 0;
            staticSceneryTransBuckets[bucket][chunkIdx] = mergeChunks(transChunks, transStaging, transVertexCount);
            staticSceneryTransVertCount[bucket][chunkIdx] = (staticSceneryTransBuckets[bucket][chunkIdx] != null)
                    ? staticSceneryTransBuckets[bucket][chunkIdx].length / FLOATS_PER_VERTEX : 0;
            staticSceneryChunkGen[bucket][chunkIdx]++;
        }
        opaqueVertexCount = 0;
        transVertexCount = 0;
        buildingStaticScenery = false;
    }

    private void appendTileScenery(Ground g, int plane, int camX, int camY, int camZ, java.util.HashSet<Object5> seenObj5,
                                   int startX, int endX, int startZ, int endZ) {
        HD317Pipeline.drawingPlane = plane;
        if (g.obj1 != null) {
            Object1 o1 = g.obj1;
            HD317Pipeline.drawingWall = true;
            if (o1.aClass30_Sub2_Sub4_278 instanceof Model) {
                appendModel((Model) o1.aClass30_Sub2_Sub4_278, 0, o1.anInt274 - camX, o1.anInt273 - camY, o1.anInt275 - camZ, o1.uid);
            }
            if (o1.aClass30_Sub2_Sub4_279 instanceof Model) {
                appendModel((Model) o1.aClass30_Sub2_Sub4_279, 0, o1.anInt274 - camX, o1.anInt273 - camY, o1.anInt275 - camZ, o1.uid);
            }
            HD317Pipeline.drawingWall = false;
        }
        if (g.obj2 != null && g.obj2.aClass30_Sub2_Sub4_504 instanceof Model && (g.obj2.anInt502 & 0x300) == 0) {
            Object2 o2 = g.obj2;
            appendModel((Model) o2.aClass30_Sub2_Sub4_504, o2.anInt503, o2.anInt500 - camX, o2.anInt499 - camY, o2.anInt501 - camZ, o2.uid);
        }
        if (g.obj3 != null && g.obj3.aClass30_Sub2_Sub4_814 instanceof Model) {
            Object3 o3 = g.obj3;
            appendModel((Model) o3.aClass30_Sub2_Sub4_814, 0, o3.anInt812 - camX, o3.anInt811 - camY, o3.anInt813 - camZ, o3.uid);
        }
        for (int i = 0; i < g.anInt1317; i++) {
            Object5 o5 = g.obj5Array[i];
            if (o5 != null && o5.aClass30_Sub2_Sub4_521 instanceof Model
                    && o5.anInt523 >= startX && o5.anInt523 < endX
                    && o5.anInt525 >= startZ && o5.anInt525 < endZ
                    && seenObj5.add(o5)) {
                appendModel((Model) o5.aClass30_Sub2_Sub4_521, o5.anInt522, o5.anInt519 - camX, o5.anInt518 - camY, o5.anInt520 - camZ, o5.uid);
            }
        }
    }

    private static float[] mergeChunks(java.util.ArrayList<float[]> chunks, float[] tail, int tailVerts) {
        int totalFloats = tailVerts * FLOATS_PER_VERTEX;
        for (int i = 0; i < chunks.size(); i++) {
            totalFloats += chunks.get(i).length;
        }
        if (totalFloats <= 0) return null;
        float[] merged = new float[totalFloats];
        int pos = 0;
        for (int i = 0; i < chunks.size(); i++) {
            float[] c = chunks.get(i);
            System.arraycopy(c, 0, merged, pos, c.length);
            pos += c.length;
        }
        if (tailVerts > 0) {
            System.arraycopy(tail, 0, merged, pos, tailVerts * FLOATS_PER_VERTEX);
        }
        return merged;
    }

    public void clearModelCache() {
        modelCache.clear();
        cachedModelFloats = 0;
    }

    public void resetFrame() {
        terrainVertexCount = 0;
        opaqueVertexCount = 0;
        transVertexCount = 0;
    }

    public int getTerrainVertexCount() {
        return terrainVertexCount;
    }

    public int getOpaqueVertexCount() {
        return opaqueVertexCount;
    }

    public int getTransVertexCount() {
        return transVertexCount;
    }

    public FloatBuffer prepareTerrainBuffer() {
        ((Buffer) terrainBuffer).position(0);
        terrainBuffer.put(terrainStaging, 0, terrainVertexCount * FLOATS_PER_VERTEX);
        ((Buffer) terrainBuffer).position(0);
        return terrainBuffer;
    }

    public FloatBuffer prepareOpaqueBuffer() {
        ((Buffer) opaqueBuffer).position(0);
        opaqueBuffer.put(opaqueStaging, 0, opaqueVertexCount * FLOATS_PER_VERTEX);
        ((Buffer) opaqueBuffer).position(0);
        return opaqueBuffer;
    }

    public FloatBuffer prepareTransBuffer() {
        ((Buffer) transBuffer).position(0);
        transBuffer.put(transStaging, 0, transVertexCount * FLOATS_PER_VERTEX);
        ((Buffer) transBuffer).position(0);
        return transBuffer;
    }

    private int resolveVertexGroundMaterial(int plane, int vx, int vz, int hsl, boolean isOverlay) {
        HdGroundMaterial group = HdGroundMaterial.resolve(plane, 0, hsl, isOverlay);
        int wX = (procGen != null ? procGen.baseX : 3200) + vx;
        int wZ = (procGen != null ? procGen.baseZ : 3200) + vz;
        int mat = group.getMaterialForVertex(plane, wX, wZ);
        return (mat >= 0) ? mat : HdMaterial.HD_GRASS_1;
    }

    public void appendSimpleTile(Class43 tile, int plane, int tileX, int tileZ) {
        if (staticTerrainBuilt) return;
        appendSimpleTileInternal(tile, plane, tileX, tileZ);
    }

    private void appendSimpleTileInternal(Class43 tile, int plane, int tileX, int tileZ) {
        if (tile == null || worldController == null || procGen == null) return;
        if (tileX < 0 || tileX >= 104 || tileZ < 0 || tileZ >= 104) return;
        if (terrainVertexCount + 6 > MAX_TERRAIN_VERTICES) return;

        int[][][] heights = worldController.anIntArrayArrayArray440;
        float x0 = tileX * 128.0f;
        float x1 = (tileX + 1) * 128.0f;
        float z0 = tileZ * 128.0f;
        float z1 = (tileZ + 1) * 128.0f;

        float y00 = heights[plane][tileX][tileZ];
        float y10 = heights[plane][tileX + 1][tileZ];
        float y11 = heights[plane][tileX + 1][tileZ + 1];
        float y01 = heights[plane][tileX][tileZ + 1];

        float[] n00 = procGen.tileNormals[plane][tileX][tileZ];
        float[] n10 = procGen.tileNormals[plane][tileX + 1][tileZ];
        float[] n11 = procGen.tileNormals[plane][tileX + 1][tileZ + 1];
        float[] n01 = procGen.tileNormals[plane][tileX][tileZ + 1];

        int texId = tile.anInt720;
        boolean isWater = (texId == 1 || texId == 34);
        int surfType = isWater ? SURF_WATER : SURF_TERRAIN;

        if (isWater) {
            n00 = n10 = n11 = n01 = WATER_NORMAL;
        }

        int m00, m10, m11, m01;
        if (texId >= 0) {
            m00 = m10 = m11 = m01 = texId;
        } else if (procGen.tileIsIndoor[plane][tileX][tileZ]) {
            // Indoor architectural flooring (e.g. Varrock Castle checkered marble/stone floors):
            // Use uniform smooth honed stone without outdoor Voronoi cobblestone or dirt splatting
            m00 = m10 = m11 = m01 = HdMaterial.HD_STONE_PAVERS_2;
        } else {
            boolean hasOv = tile.isOverlay;
            if (plane >= 1) {
                hasOv = true;
            }
            m00 = resolveVertexGroundMaterial(plane, tileX, tileZ, tile.anInt716, hasOv);
            m10 = resolveVertexGroundMaterial(plane, tileX + 1, tileZ, tile.anInt717, hasOv);
            m11 = resolveVertexGroundMaterial(plane, tileX + 1, tileZ + 1, tile.anInt718, hasOv);
            m01 = resolveVertexGroundMaterial(plane, tileX, tileZ + 1, tile.anInt719, hasOv);
        }

        float uvScale = (texId >= 0) ? 128.0f : 192.0f;
        boolean drawTri1 = (tile.anInt718 != 0xbc614e);
        boolean drawTri2 = (tile.anInt716 != 0xbc614e);
        if (!drawTri1 && !drawTri2) return;

        int cSE = isWater ? 0x808080 : resolveGroundRgb(tile.anInt717, texId, m10);
        int cNW = isWater ? 0x808080 : resolveGroundRgb(tile.anInt719, texId, m01);

        if (drawTri1) {
            int cNE = isWater ? 0x808080 : resolveGroundRgb(tile.anInt718, texId, m11);

            putTerrainVertex(x1, y11, z1, n11[0], n11[1], n11[2], x1 / uvScale, z1 / uvScale, cNE, 1.0f, m11, m01, m10, 0, surfType);
            putTerrainVertex(x0, y01, z1, n01[0], n01[1], n01[2], x0 / uvScale, z1 / uvScale, cNW, 1.0f, m11, m01, m10, 1, surfType);
            putTerrainVertex(x1, y10, z0, n10[0], n10[1], n10[2], x1 / uvScale, z0 / uvScale, cSE, 1.0f, m11, m01, m10, 2, surfType);
        }

        if (drawTri2) {
            int cSW = isWater ? 0x808080 : resolveGroundRgb(tile.anInt716, texId, m00);

            putTerrainVertex(x0, y00, z0, n00[0], n00[1], n00[2], x0 / uvScale, z0 / uvScale, cSW, 1.0f, m00, m10, m01, 0, surfType);
            putTerrainVertex(x1, y10, z0, n10[0], n10[1], n10[2], x1 / uvScale, z0 / uvScale, cSE, 1.0f, m00, m10, m01, 1, surfType);
            putTerrainVertex(x0, y01, z1, n01[0], n01[1], n01[2], x0 / uvScale, z1 / uvScale, cNW, 1.0f, m00, m10, m01, 2, surfType);
        }
    }

    public void appendShapedTile(Class40 tile, int plane, int tileX, int tileZ) {
        if (staticTerrainBuilt) return;
        appendShapedTileInternal(tile, plane, tileX, tileZ);
    }

    private void appendShapedTileInternal(Class40 tile, int plane, int tileX, int tileZ) {
        if (tile == null || procGen == null) return;
        if (tileX < 0 || tileX >= 104 || tileZ < 0 || tileZ >= 104) return;

        int faceCount = tile.anIntArray679.length;
        if (terrainVertexCount + faceCount * 3 > MAX_TERRAIN_VERTICES) return;

        int vertCount = Math.min(16, tile.anIntArray673.length);
        for (int v = 0; v < vertCount; v++) {
            vertexTouchesUnderlay[v] = false;
            vertexTouchesOverlay[v] = false;
        }
        int sampleUnderlayHsl = (20 << 10) | (4 << 7) | 40;
        int sampleOverlayHsl = (8 << 10) | (1 << 7) | 48;

        boolean hasUntexturedOverlay = false;
        for (int f = 0; f < faceCount; f++) {
            boolean ov = tile.isOverlayFace != null && tile.isOverlayFace[f];
            int a = tile.anIntArray679[f];
            int b = tile.anIntArray680[f];
            int c = tile.anIntArray681[f];
            int fTex = (tile.anIntArray682 != null) ? tile.anIntArray682[f] : -1;
            if (ov) {
                if (fTex < 0 && tile.anIntArray676[f] != 0xbc614e) {
                    sampleOverlayHsl = tile.anIntArray676[f];
                    hasUntexturedOverlay = true;
                }
                if (a < vertCount) vertexTouchesOverlay[a] = true;
                if (b < vertCount) vertexTouchesOverlay[b] = true;
                if (c < vertCount) vertexTouchesOverlay[c] = true;
            } else {
                if (fTex < 0 && tile.anIntArray676[f] != 0xbc614e) {
                    sampleUnderlayHsl = tile.anIntArray676[f];
                }
                if (a < vertCount) vertexTouchesUnderlay[a] = true;
                if (b < vertCount) vertexTouchesUnderlay[b] = true;
                if (c < vertCount) vertexTouchesUnderlay[c] = true;
            }
        }

        boolean isIndoorTile = procGen.tileIsIndoor[plane][tileX][tileZ];
        int uMat = isIndoorTile ? HdMaterial.HD_STONE_PAVERS_2 : resolveVertexGroundMaterial(plane, tileX, tileZ, sampleUnderlayHsl, false);
        int oMat = hasUntexturedOverlay
                ? (isIndoorTile ? HdMaterial.HD_STONE_PAVERS_2 : resolveVertexGroundMaterial(plane, tileX, tileZ, sampleOverlayHsl, true))
                : HdMaterial.NONE;

        float[] nSW = procGen.tileNormals[plane][tileX][tileZ];
        float[] nSE = procGen.tileNormals[plane][tileX + 1][tileZ];
        float[] nNE = procGen.tileNormals[plane][tileX + 1][tileZ + 1];
        float[] nNW = procGen.tileNormals[plane][tileX][tileZ + 1];

        float baseTileX = tileX * 128.0f;
        float baseTileZ = tileZ * 128.0f;

        boolean isBridgeTile = plane >= 1
                || (worldController != null
                    && worldController.groundArray[0][tileX][tileZ] != null
                    && worldController.groundArray[0][tileX][tileZ].aClass30_Sub3_1329 != null);

        for (int f = 0; f < faceCount; f++) {
            int colA = tile.anIntArray676[f];
            if (colA == 0xbc614e) continue;
            int colB = tile.anIntArray677[f];
            int colC = tile.anIntArray678[f];

            int iA = tile.anIntArray679[f];
            int iB = tile.anIntArray680[f];
            int iC = tile.anIntArray681[f];

            float xA = tile.anIntArray673[iA], yA = tile.anIntArray674[iA], zA = tile.anIntArray675[iA];
            float xB = tile.anIntArray673[iB], yB = tile.anIntArray674[iB], zB = tile.anIntArray675[iB];
            float xC = tile.anIntArray673[iC], yC = tile.anIntArray674[iC], zC = tile.anIntArray675[iC];

            int texId = (tile.anIntArray682 != null) ? tile.anIntArray682[f] : -1;
            boolean isWater = (texId == 1 || texId == 34);
            int surfType = isWater ? SURF_WATER : SURF_TERRAIN;

            boolean isOv = tile.isOverlayFace != null && tile.isOverlayFace[f];
            boolean isBridgeOrRamp = isBridgeTile && hasUntexturedOverlay && (oMat >= HdMaterial.HD_COBBLESTONE_1 && oMat <= HdMaterial.HD_STONE_PAVERS_2);
            if (!isOv && isBridgeOrRamp) {
                int oHue = (sampleOverlayHsl >> 10) & 0x3F;
                int oSat = (sampleOverlayHsl >> 7) & 0x07;
                colA = (oHue << 10) | (oSat << 7) | (colA & 0x7F);
                colB = (oHue << 10) | (oSat << 7) | (colB & 0x7F);
                colC = (oHue << 10) | (oSat << 7) | (colC & 0x7F);
                isOv = true;
            }
            int faceMat = (texId >= 0) ? texId : (isOv ? oMat : uMat);
            int mA = faceMat, mB = faceMat, mC = faceMat;

            int rgbA = isWater ? 0x808080 : resolveGroundRgb(colA, texId, mA);
            int rgbB = isWater ? 0x808080 : resolveGroundRgb(colB, texId, mB);
            int rgbC = isWater ? 0x808080 : resolveGroundRgb(colC, texId, mC);

            float[] normA, normB, normC;
            if (isWater) {
                normA = normB = normC = WATER_NORMAL;
            } else {
                normA = interpolateTileNormal((xA - baseTileX) / 128.0f, (zA - baseTileZ) / 128.0f, nSW, nSE, nNE, nNW);
                normB = interpolateTileNormal((xB - baseTileX) / 128.0f, (zB - baseTileZ) / 128.0f, nSW, nSE, nNE, nNW);
                normC = interpolateTileNormal((xC - baseTileX) / 128.0f, (zC - baseTileZ) / 128.0f, nSW, nSE, nNE, nNW);
            }

            float uvScale = (texId >= 0) ? 128.0f : 192.0f;
            putTerrainVertex(xA, yA, zA, normA[0], normA[1], normA[2], xA / uvScale, zA / uvScale, rgbA, 1.0f, mA, mB, mC, 0, surfType);
            putTerrainVertex(xB, yB, zB, normB[0], normB[1], normB[2], xB / uvScale, zB / uvScale, rgbB, 1.0f, mA, mB, mC, 1, surfType);
            putTerrainVertex(xC, yC, zC, normC[0], normC[1], normC[2], xC / uvScale, zC / uvScale, rgbC, 1.0f, mA, mB, mC, 2, surfType);
        }
    }

    public void appendModel(Model model, int orientation, int relX, int relY, int relZ, int uid) {
        if (model == null || model.anInt1630 <= 0) return;

        boolean isStaticScenery = (uid != -1) && !HD317Pipeline.drawingAnimatedObj && (uid == 0 || ((uid >>> 29) & 3) == 2);
        if (HD317Pipeline.useStaticScenery && staticSceneryBuilt && !buildingStaticScenery && isStaticScenery) {
            return;
        }
        int baseSurfType = HD317Pipeline.drawingWall ? SURF_WALL : (isStaticScenery ? SURF_MODEL : SURF_ACTOR);

        int faceCount = model.anInt1630;
        float modelWorldX = relX + WorldController.anInt455;
        float modelWorldY = relY + WorldController.anInt456 - (isStaticScenery ? 0.0f : 3.5f);
        float modelWorldZ = relZ + WorldController.anInt457;

        int sin = 0;
        int cos = 65536;
        if (orientation != 0 && Model.modelIntArray1 != null && Model.modelIntArray2 != null) {
            sin = Model.modelIntArray1[orientation & 2047];
            cos = Model.modelIntArray2[orientation & 2047];
        }

        int plane = Math.max(0, Math.min(3, HD317Pipeline.drawingPlane));
        int cacheTypeKey = baseSurfType + plane * 8;
        CachedModel cached = modelCache.get(model);
        if (cached != null && cached.version == model.hdCacheVersion && cached.surfType == cacheTypeKey) {
            emitCachedModel(cached, orientation, sin, cos, modelWorldX, modelWorldY, modelWorldZ);
            return;
        }
        if (cached != null) {
            modelCache.remove(model);
            cachedModelFloats -= cached.totalFloats;
        }

        Class33[] normals = model.hdVertexNormals;
        if (normals == null) {
            normals = (model.aClass33Array1660 != null) ? model.aClass33Array1660 : model.aClass33Array1425;
        }
        int[] palette = Texture.anIntArray1482;
        if (palette == null) return;

        boolean buildCache = false;
        int cacheStartOpaque = opaqueVertexCount;
        int cacheStartTrans = transVertexCount;
        model.hdCleanFrames++;
        if (model.hdCleanFrames >= 2
                && faceCount * 3 * FLOATS_PER_VERTEX <= 200000
                && opaqueVertexCount + faceCount * 3 <= MAX_OPAQUE_VERTICES
                && transVertexCount + faceCount * 3 <= MAX_TRANS_VERTICES) {
            buildCache = true;
        }

        int effOrientation = buildCache ? 0 : orientation;
        float effWorldX = buildCache ? 0.0f : modelWorldX;
        float effWorldY = buildCache ? 0.0f : modelWorldY;
        float effWorldZ = buildCache ? 0.0f : modelWorldZ;

        for (int f = 0; f < faceCount; f++) {
            int drawType = (model.anIntArray1637 != null) ? model.anIntArray1637[f] : 0;
            if (drawType == -1) continue;

            int cA = model.anIntArray1634[f];
            int cB = model.anIntArray1635[f];
            int cC = model.anIntArray1636[f];
            if (cC == -2) continue;

            boolean isTextured = (drawType & 2) != 0;
            boolean isFlat = (drawType & 1) != 0 || cC == -1;

            float alpha = 1.0f;
            if (model.anIntArray1639 != null && model.anIntArray1639[f] > 0) {
                alpha = Math.max(0.05f, (255 - (model.anIntArray1639[f] & 0xFF)) / 255.0f);
            }

            if (!isTextured && alpha < 0.88f) {
                int lumA = cA & 0x7F;
                int satA = (cA >> 7) & 0x07;
                if (lumA <= 20 && satA <= 1) {
                    continue;
                }
            }

            int vA = model.anIntArray1631[f];
            int vB = model.anIntArray1632[f];
            int vC = model.anIntArray1633[f];

            int vxA = model.anIntArray1627[vA], vyA = model.anIntArray1628[vA], vzA = model.anIntArray1629[vA];
            int vxB = model.anIntArray1627[vB], vyB = model.anIntArray1628[vB], vzB = model.anIntArray1629[vB];
            int vxC = model.anIntArray1627[vC], vyC = model.anIntArray1628[vC], vzC = model.anIntArray1629[vC];

            if (effOrientation != 0) {
                int t = vzA * sin + vxA * cos >> 16;
                vzA = vzA * cos - vxA * sin >> 16;
                vxA = t;

                t = vzB * sin + vxB * cos >> 16;
                vzB = vzB * cos - vxB * sin >> 16;
                vxB = t;

                t = vzC * sin + vxC * cos >> 16;
                vzC = vzC * cos - vxC * sin >> 16;
                vxC = t;
            }

            float wxA = vxA + effWorldX, wyA = vyA + effWorldY, wzA = vzA + effWorldZ;
            float wxB = vxB + effWorldX, wyB = vyB + effWorldY, wzB = vzB + effWorldZ;
            float wxC = vxC + effWorldX, wyC = vyC + effWorldY, wzC = vzC + effWorldZ;

            boolean isHorizontalFace = (vyA == vyB && vyB == vyC);
            float nxA, nyA, nzA, nxB, nyB, nzB, nxC, nyC, nzC;
            if (isHorizontalFace) {
                // Flat horizontal polygons (rugs, carpets, tabletops) use a pure vertical normal
                // so perimeter side-skirts never bend the lighting into a curved pillow gradient
                nxA = nxB = nxC = 0.0f;
                nyA = nyB = nyC = -1.0f;
                nzA = nzB = nzC = 0.0f;
            } else if (!isFlat && normals != null
                    && vA < normals.length && vB < normals.length && vC < normals.length
                    && normals[vA] != null && normals[vB] != null && normals[vC] != null
                    && normals[vA].anInt605 > 0 && normals[vB].anInt605 > 0 && normals[vC].anInt605 > 0) {
                Class33 nA = normals[vA], nB = normals[vB], nC = normals[vC];
                if (effOrientation != 0) {
                    nxA = (nA.anInt604 * sin + nA.anInt602 * cos) >> 16;
                    nyA = nA.anInt603;
                    nzA = (nA.anInt604 * cos - nA.anInt602 * sin) >> 16;

                    nxB = (nB.anInt604 * sin + nB.anInt602 * cos) >> 16;
                    nyB = nB.anInt603;
                    nzB = (nB.anInt604 * cos - nB.anInt602 * sin) >> 16;

                    nxC = (nC.anInt604 * sin + nC.anInt602 * cos) >> 16;
                    nyC = nC.anInt603;
                    nzC = (nC.anInt604 * cos - nC.anInt602 * sin) >> 16;
                } else {
                    nxA = nA.anInt602; nyA = nA.anInt603; nzA = nA.anInt604;
                    nxB = nB.anInt602; nyB = nB.anInt603; nzB = nB.anInt604;
                    nxC = nC.anInt602; nyC = nC.anInt603; nzC = nC.anInt604;
                }
            } else {
                float e1x = wxB - wxA, e1y = wyB - wyA, e1z = wzB - wzA;
                float e2x = wxC - wxA, e2y = wyC - wyA, e2z = wzC - wzA;
                float fnx = e1y * e2z - e1z * e2y;
                float fny = e1z * e2x - e1x * e2z;
                float fnz = e1x * e2y - e1y * e2x;
                nxA = nxB = nxC = fnx;
                nyA = nyB = nyC = fny;
                nzA = nzB = nzC = fnz;
            }

            int matId = HdMaterial.NONE;
            float uA = 0f, vUvA = 0f, uB = 1f, vUvB = 0f, uC = 0f, vUvC = 1f;
            int rgbA, rgbB, rgbC;
            int surfType = baseSurfType;

            if (isTextured && model.anIntArray1640 != null) {
                matId = model.anIntArray1640[f];

                int tIdx = drawType >> 2;
                int pIdx = vA, mIdx = vB, nIdx = vC;
                if (model.anIntArray1643 != null && tIdx >= 0 && tIdx < model.anIntArray1643.length) {
                    pIdx = model.anIntArray1643[tIdx];
                    mIdx = model.anIntArray1644[tIdx];
                    nIdx = model.anIntArray1645[tIdx];
                }

                float px = model.anIntArray1627[pIdx], py = model.anIntArray1628[pIdx], pz = model.anIntArray1629[pIdx];
                float mx = model.anIntArray1627[mIdx] - px, my = model.anIntArray1628[mIdx] - py, mz = model.anIntArray1629[mIdx] - pz;
                float nx = model.anIntArray1627[nIdx] - px, ny = model.anIntArray1628[nIdx] - py, nz = model.anIntArray1629[nIdx] - pz;

                float wx = my * nz - mz * ny;
                float wy = mz * nx - mx * nz;
                float wz = mx * ny - my * nx;

                float uPerpX = ny * wz - nz * wy;
                float uPerpY = nz * wx - nx * wz;
                float uPerpZ = nx * wy - ny * wx;
                float uDenom = uPerpX * mx + uPerpY * my + uPerpZ * mz;
                if (Math.abs(uDenom) < 1e-4f) uDenom = 1.0f;

                float vPerpX = wy * mz - wz * my;
                float vPerpY = wz * mx - wx * mz;
                float vPerpZ = wx * my - wy * mx;
                float vDenom = vPerpX * nx + vPerpY * ny + vPerpZ * nz;
                if (Math.abs(vDenom) < 1e-4f) vDenom = 1.0f;

                float dxA = model.anIntArray1627[vA] - px, dyA = model.anIntArray1628[vA] - py, dzA = model.anIntArray1629[vA] - pz;
                float dxB = model.anIntArray1627[vB] - px, dyB = model.anIntArray1628[vB] - py, dzB = model.anIntArray1629[vB] - pz;
                float dxC = model.anIntArray1627[vC] - px, dyC = model.anIntArray1628[vC] - py, dzC = model.anIntArray1629[vC] - pz;

                uA   = (uPerpX * dxA + uPerpY * dyA + uPerpZ * dzA) / uDenom;
                vUvA = (vPerpX * dxA + vPerpY * dyA + vPerpZ * dzA) / vDenom;
                uB   = (uPerpX * dxB + uPerpY * dyB + uPerpZ * dzB) / uDenom;
                vUvB = (vPerpX * dxB + vPerpY * dyB + vPerpZ * dzB) / vDenom;
                uC   = (uPerpX * dxC + uPerpY * dyC + uPerpZ * dzC) / uDenom;
                vUvC = (vPerpX * dxC + vPerpY * dyC + vPerpZ * dzC) / vDenom;

                if (matId == 24 || matId == 17 || matId == 1 || matId == 34) {
                    rgbA = 0xFFFFFF;
                    rgbB = 0xFFFFFF;
                    rgbC = 0xFFFFFF;
                } else {
                    int sA = Math.max(115, Math.min(250, 115 + (127 - (cA & 0x7F)) * 135 / 127));
                    int sB = isFlat ? sA : Math.max(115, Math.min(250, 115 + (127 - (cB & 0x7F)) * 135 / 127));
                    int sC = isFlat ? sA : Math.max(115, Math.min(250, 115 + (127 - (cC & 0x7F)) * 135 / 127));
                    rgbA = (sA << 16) | (sA << 8) | sA;
                    rgbB = (sB << 16) | (sB << 8) | sB;
                    rgbC = (sC << 16) | (sC << 8) | sC;
                }
            } else {
                int unlitHsl = (model.anIntArray1640 != null) ? model.anIntArray1640[f] : cA;
                rgbA = resolveModelVertexRgb(unlitHsl, cA, palette);
                rgbB = isFlat ? rgbA : resolveModelVertexRgb(unlitHsl, cB, palette);
                rgbC = isFlat ? rgbA : resolveModelVertexRgb(unlitHsl, cC, palette);
            }

            // Encode monotonic face priority (0..11) + face order (f / faceCount) into [0.0, 0.9375]
            // so stacked coplanar model faces (e.g. rug base -> gold border -> inner rug -> white stars)
            // always pass the hardware depth test in exact RS2 painter's order!
            int prio = (model.anIntArray1638 != null) ? (model.anIntArray1638[f] & 0xFF) : model.anInt1641;
            float faceOrder = (faceCount > 1) ? ((float) f / (float) faceCount) : 0.0f;
            float faceBias = Math.min(0.9375f, (Math.min(11, Math.max(0, prio)) + faceOrder * 0.95f) / 12.8f);

            boolean isWaterDroplet = (matId == 24 || matId == 17 || matId == 1 || matId == 34);
            if (alpha >= 0.95f && !isWaterDroplet) {
                if (opaqueVertexCount + 3 <= MAX_OPAQUE_VERTICES) {
                    putOpaqueVertex(wxA, wyA, wzA, nxA, nyA, nzA, uA, vUvA, rgbA, alpha, matId, matId, matId, 0, surfType, faceBias);
                    putOpaqueVertex(wxB, wyB, wzB, nxB, nyB, nzB, uB, vUvB, rgbB, alpha, matId, matId, matId, 1, surfType, faceBias);
                    putOpaqueVertex(wxC, wyC, wzC, nxC, nyC, nzC, uC, vUvC, rgbC, alpha, matId, matId, matId, 2, surfType, faceBias);
                }
            } else {
                if (transVertexCount + 3 <= MAX_TRANS_VERTICES) {
                    putTransVertex(wxA, wyA, wzA, nxA, nyA, nzA, uA, vUvA, rgbA, alpha, matId, matId, matId, 0, surfType, faceBias);
                    putTransVertex(wxB, wyB, wzB, nxB, nyB, nzB, uB, vUvB, rgbB, alpha, matId, matId, matId, 1, surfType, faceBias);
                    putTransVertex(wxC, wyC, wzC, nxC, nyC, nzC, uC, vUvC, rgbC, alpha, matId, matId, matId, 2, surfType, faceBias);
                }
            }
        }

        if (buildCache) {
            int oVerts = opaqueVertexCount - cacheStartOpaque;
            int tVerts = transVertexCount - cacheStartTrans;
            int totalFloats = (oVerts + tVerts) * FLOATS_PER_VERTEX;
            if (totalFloats > 0 && totalFloats <= MAX_CACHED_MODEL_FLOATS) {
                while (cachedModelFloats + totalFloats > MAX_CACHED_MODEL_FLOATS && !modelCache.isEmpty()) {
                    Iterator<Map.Entry<Model, CachedModel>> it = modelCache.entrySet().iterator();
                    if (!it.hasNext()) break;
                    CachedModel evicted = it.next().getValue();
                    it.remove();
                    cachedModelFloats -= evicted.totalFloats;
                }
                CachedModel entry = new CachedModel();
                entry.opaqueVerts = oVerts;
                entry.opaque = (oVerts > 0)
                        ? Arrays.copyOfRange(opaqueStaging, cacheStartOpaque * FLOATS_PER_VERTEX, opaqueVertexCount * FLOATS_PER_VERTEX)
                        : null;
                entry.transVerts = tVerts;
                entry.trans = (tVerts > 0)
                        ? Arrays.copyOfRange(transStaging, cacheStartTrans * FLOATS_PER_VERTEX, transVertexCount * FLOATS_PER_VERTEX)
                        : null;
                entry.surfType = cacheTypeKey;
                entry.version = model.hdCacheVersion;
                entry.totalFloats = totalFloats;
                modelCache.put(model, entry);
                cachedModelFloats += totalFloats;

                opaqueVertexCount = cacheStartOpaque;
                transVertexCount = cacheStartTrans;
                emitCachedModel(entry, orientation, sin, cos, modelWorldX, modelWorldY, modelWorldZ);
            }
        }
    }

    private void emitCachedModel(CachedModel cached, int orientation, int sin, int cos,
                                 float worldX, float worldY, float worldZ) {
        int oVerts = cached.opaqueVerts;
        if (oVerts > 0 && opaqueVertexCount + oVerts <= MAX_OPAQUE_VERTICES) {
            emitCachedArray(cached.opaque, oVerts, opaqueStaging, opaqueVertexCount, orientation, sin, cos, worldX, worldY, worldZ);
            opaqueVertexCount += oVerts;
        }
        int tVerts = cached.transVerts;
        if (tVerts > 0 && transVertexCount + tVerts <= MAX_TRANS_VERTICES) {
            emitCachedArray(cached.trans, tVerts, transStaging, transVertexCount, orientation, sin, cos, worldX, worldY, worldZ);
            transVertexCount += tVerts;
        }
    }

    private static void emitCachedArray(float[] src, int vertCount, float[] dst, int dstVertOffset,
                                        int orientation, int sin, int cos,
                                        float worldX, float worldY, float worldZ) {
        int floatCount = vertCount * FLOATS_PER_VERTEX;
        int dstBase = dstVertOffset * FLOATS_PER_VERTEX;
        System.arraycopy(src, 0, dst, dstBase, floatCount);
        int end = dstBase + floatCount;
        if (orientation == 0) {
            for (int i = dstBase; i < end; i += FLOATS_PER_VERTEX) {
                dst[i]     += worldX;
                dst[i + 1] += worldY;
                dst[i + 2] += worldZ;
            }
        } else {
            float fSin = sin / 65536.0f;
            float fCos = cos / 65536.0f;
            for (int i = dstBase; i < end; i += FLOATS_PER_VERTEX) {
                float lx = dst[i];
                float lz = dst[i + 2];
                dst[i]     = (lz * fSin + lx * fCos) + worldX;
                dst[i + 1] += worldY;
                dst[i + 2] = (lz * fCos - lx * fSin) + worldZ;

                float lnx = dst[i + 3];
                float lnz = dst[i + 5];
                dst[i + 3] = lnz * fSin + lnx * fCos;
                dst[i + 5] = lnz * fCos - lnx * fSin;
            }
        }
    }

    private int resolveGroundRgb(int hsl, int texId, int matId) {
        if (texId >= 0) {
            int shade = Math.max(95, Math.min(255, (127 - (hsl & 0x7F)) * 2));
            return (shade << 16) | (shade << 8) | shade;
        }
        int[] palette = Texture.anIntArray1482;
        if (palette == null || hsl < 0 || hsl >= palette.length) {
            return 0x808080;
        }

        int hue = (hsl >> 10) & 0x3F;
        int sat = (hsl >> 7) & 0x07;
        int lum = hsl & 0x7F;

        if (lum < 16) {
            int liftedLum = Math.max(16, 10 + (lum * 6) / 16);
            int liftedHsl = (hue << 10) | (sat << 7) | liftedLum;
            if (liftedHsl >= 0 && liftedHsl < palette.length) {
                return palette[liftedHsl];
            }
        }

        return palette[hsl];
    }

    private int resolveModelVertexRgb(int unlitHsl, int litHsl, int[] palette) {
        if (litHsl < 0 || litHsl >= palette.length) return 0x808080;
        if (unlitHsl <= 0 || unlitHsl >= palette.length) {
            return palette[litHsl];
        }
        int hs = unlitHsl & 0xFF80;
        int baseLum = unlitHsl & 0x7F;
        int litLum = litHsl & 0x7F;
        int neutralLum = Math.max(12, Math.min(124, (baseLum * 9 + litLum * 11) / 20));
        return palette[hs | neutralLum];
    }

    private final float[] tempInterpNorm = new float[3];

    private float[] interpolateTileNormal(float tx, float tz, float[] n00, float[] n10, float[] n11, float[] n01) {
        tx = Math.max(0f, Math.min(1f, tx));
        tz = Math.max(0f, Math.min(1f, tz));
        float nx = (n00[0] * (1f - tx) + n10[0] * tx) * (1f - tz) + (n01[0] * (1f - tx) + n11[0] * tx) * tz;
        float ny = (n00[1] * (1f - tx) + n10[1] * tx) * (1f - tz) + (n01[1] * (1f - tx) + n11[1] * tx) * tz;
        float nz = (n00[2] * (1f - tx) + n10[2] * tx) * (1f - tz) + (n01[2] * (1f - tx) + n11[2] * tx) * tz;
        float inv = (float) (1.0 / Math.sqrt(nx * nx + ny * ny + nz * nz + 1e-6));
        tempInterpNorm[0] = nx * inv;
        tempInterpNorm[1] = ny * inv;
        tempInterpNorm[2] = nz * inv;
        return tempInterpNorm;
    }

    private void putTerrainVertex(float x, float y, float z,
                                  float nx, float ny, float nz,
                                  float u, float v,
                                  int rgb, float alpha,
                                  int matA, int matB, int matC,
                                  int baryIndex, int surfType) {
        int base = terrainVertexCount * FLOATS_PER_VERTEX;
        writeVertexTo(terrainStaging, base, x, y, z, nx, ny, nz, u, v, rgb, alpha, matA, matB, matC, baryIndex, surfType, 0.0f, HD317Pipeline.drawingPlane);
        terrainVertexCount++;
    }

    private void putOpaqueVertex(float x, float y, float z,
                                 float nx, float ny, float nz,
                                 float u, float v,
                                 int rgb, float alpha,
                                 int matA, int matB, int matC,
                                 int baryIndex, int surfType) {
        putOpaqueVertex(x, y, z, nx, ny, nz, u, v, rgb, alpha, matA, matB, matC, baryIndex, surfType, 0.0f);
    }

    private void putOpaqueVertex(float x, float y, float z,
                                 float nx, float ny, float nz,
                                 float u, float v,
                                 int rgb, float alpha,
                                 int matA, int matB, int matC,
                                 int baryIndex, int surfType, float faceBias) {
        int base = opaqueVertexCount * FLOATS_PER_VERTEX;
        writeVertexTo(opaqueStaging, base, x, y, z, nx, ny, nz, u, v, rgb, alpha, matA, matB, matC, baryIndex, surfType, faceBias, HD317Pipeline.drawingPlane);
        opaqueVertexCount++;
    }

    private void putTransVertex(float x, float y, float z,
                                float nx, float ny, float nz,
                                float u, float v,
                                int rgb, float alpha,
                                int matA, int matB, int matC,
                                int baryIndex, int surfType, float faceBias) {
        int base = transVertexCount * FLOATS_PER_VERTEX;
        writeVertexTo(transStaging, base, x, y, z, nx, ny, nz, u, v, rgb, alpha, matA, matB, matC, baryIndex, surfType, faceBias, HD317Pipeline.drawingPlane);
        transVertexCount++;
    }

    private static void writeVertexTo(float[] arr, int base,
                                      float x, float y, float z,
                                      float nx, float ny, float nz,
                                      float u, float v,
                                      int rgb, float alpha,
                                      int matA, int matB, int matC,
                                      int baryIndex, int surfType, float faceBias, int plane) {
        arr[base]     = x;
        arr[base + 1] = y;
        arr[base + 2] = z;

        arr[base + 3] = nx;
        arr[base + 4] = ny;
        arr[base + 5] = nz;

        arr[base + 6] = u;
        arr[base + 7] = v;

        arr[base + 8]  = ((rgb >> 16) & 0xFF) / 255.0f;
        arr[base + 9]  = ((rgb >> 8) & 0xFF) / 255.0f;
        arr[base + 10] = (rgb & 0xFF) / 255.0f;
        arr[base + 11] = alpha;

        arr[base + 12] = (float) matA;
        arr[base + 13] = (float) matB;
        arr[base + 14] = (float) matC;
        int p = Math.max(0, Math.min(3, plane));
        arr[base + 15] = (float) (baryIndex + surfType * 4 + p * 32) + faceBias;
    }
}
