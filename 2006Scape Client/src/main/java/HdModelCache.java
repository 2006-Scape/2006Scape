import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Bounded LRU cache of pre-transformed 317HD model vertices for {@link HdSceneUploader}.
 */
final class HdModelCache {

    private static final int MAX_CACHED_MODEL_FLOATS = 2000000; // 8 MB hard cap

    static final class CachedModel {
        float[] opaque;
        int opaqueVerts;
        float[] trans;
        int transVerts;
        int surfType;
        int version;
        int totalFloats;
    }

    private final LinkedHashMap<Model, CachedModel> cache = new LinkedHashMap<>(256, 0.75f, true);
    private int cachedModelFloats = 0;

    void clear() {
        cache.clear();
        cachedModelFloats = 0;
    }

    CachedModel getIfValid(Model model, int cacheTypeKey) {
        CachedModel cached = cache.get(model);
        if (cached != null && cached.version == model.hdCacheVersion && cached.surfType == cacheTypeKey) {
            return cached;
        }
        if (cached != null) {
            cache.remove(model);
            cachedModelFloats -= cached.totalFloats;
        }
        return null;
    }

    CachedModel storeFromStaging(Model model, int cacheTypeKey,
                                 float[] opaqueStaging, int startOpaque, int endOpaque,
                                 float[] transStaging, int startTrans, int endTrans,
                                 int floatsPerVertex) {
        int oVerts = endOpaque - startOpaque;
        int tVerts = endTrans - startTrans;
        int totalFloats = (oVerts + tVerts) * floatsPerVertex;
        if (totalFloats <= 0 || totalFloats > MAX_CACHED_MODEL_FLOATS) {
            return null;
        }
        while (cachedModelFloats + totalFloats > MAX_CACHED_MODEL_FLOATS && !cache.isEmpty()) {
            Iterator<Map.Entry<Model, CachedModel>> it = cache.entrySet().iterator();
            if (!it.hasNext()) break;
            CachedModel evicted = it.next().getValue();
            it.remove();
            cachedModelFloats -= evicted.totalFloats;
        }
        CachedModel entry = new CachedModel();
        entry.opaqueVerts = oVerts;
        entry.opaque = (oVerts > 0)
                ? Arrays.copyOfRange(opaqueStaging, startOpaque * floatsPerVertex, endOpaque * floatsPerVertex)
                : null;
        entry.transVerts = tVerts;
        entry.trans = (tVerts > 0)
                ? Arrays.copyOfRange(transStaging, startTrans * floatsPerVertex, endTrans * floatsPerVertex)
                : null;
        entry.surfType = cacheTypeKey;
        entry.version = model.hdCacheVersion;
        entry.totalFloats = totalFloats;
        cache.put(model, entry);
        cachedModelFloats += totalFloats;
        return entry;
    }

    static void emitCachedArray(float[] src, int vertCount, float[] dst, int dstVertOffset,
                                int floatsPerVertex, int orientation, int sin, int cos,
                                float worldX, float worldY, float worldZ) {
        int floatCount = vertCount * floatsPerVertex;
        int dstBase = dstVertOffset * floatsPerVertex;
        System.arraycopy(src, 0, dst, dstBase, floatCount);
        int end = dstBase + floatCount;
        if (orientation == 0) {
            for (int i = dstBase; i < end; i += floatsPerVertex) {
                dst[i]     += worldX;
                dst[i + 1] += worldY;
                dst[i + 2] += worldZ;
            }
        } else {
            float fSin = sin / 65536.0f;
            float fCos = cos / 65536.0f;
            for (int i = dstBase; i < end; i += floatsPerVertex) {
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
}
