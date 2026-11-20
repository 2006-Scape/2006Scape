// 117HD / RLHD Pure-Java Bridge for 2006Scape Client
// Strictly isolated for Android Mobile; compiles safely across all targets with zero Android imports.

public final class HD117Pipeline {

    public interface HdRendererBackend {
        boolean isGpuReady();
        void onSceneLoad(Game game, ObjectManager objectManager, WorldController worldController);
        void beginFrame(Game game, int xCam, int yCam, int zCam, int pitch, int yaw);
        void drawSimpleTile(Class43 tile, int plane, int tileX, int tileZ);
        void drawShapedTile(Class40 tile, int plane, int tileX, int tileZ);
        void drawModel(Model model, int orientation, int sinPitch, int cosPitch, int sinYaw, int cosYaw,
                       int relX, int relY, int relZ, int uid);
        void endFrame(int[] dstPixels, int width, int height);
        void onToggle(boolean enabled);
    }

    public static volatile HdRendererBackend backend = null;

    public static boolean isGpuActive() {
        return ClientSettings.ANDROID && ClientSettings.HD_117 && backend != null && backend.isGpuReady();
    }

    public static void onSceneLoad(Game game, ObjectManager objectManager, WorldController worldController) {
        if (!ClientSettings.ANDROID) return;
        HdRendererBackend b = backend;
        if (b != null) {
            b.onSceneLoad(game, objectManager, worldController);
        }
    }

    public static void beginFrame(Game game, int xCam, int yCam, int zCam, int pitch, int yaw) {
        if (!ClientSettings.ANDROID || !ClientSettings.HD_117) return;
        HdRendererBackend b = backend;
        if (b != null) {
            b.beginFrame(game, xCam, yCam, zCam, pitch, yaw);
        }
    }

    public static void drawSimpleTile(Class43 tile, int plane, int tileX, int tileZ) {
        HdRendererBackend b = backend;
        if (b != null) {
            b.drawSimpleTile(tile, plane, tileX, tileZ);
        }
    }

    public static void drawShapedTile(Class40 tile, int plane, int tileX, int tileZ) {
        HdRendererBackend b = backend;
        if (b != null) {
            b.drawShapedTile(tile, plane, tileX, tileZ);
        }
    }

    public static void drawModel(Model model, int orientation, int sinPitch, int cosPitch, int sinYaw, int cosYaw,
                                 int relX, int relY, int relZ, int uid) {
        HdRendererBackend b = backend;
        if (b != null) {
            b.drawModel(model, orientation, sinPitch, cosPitch, sinYaw, cosYaw, relX, relY, relZ, uid);
        }
    }

    public static void endFrame(int[] dstPixels, int width, int height) {
        if (!ClientSettings.ANDROID || !ClientSettings.HD_117) return;
        HdRendererBackend b = backend;
        if (b != null) {
            b.endFrame(dstPixels, width, height);
        }
    }

    public static void onToggle(boolean enabled) {
        if (!ClientSettings.ANDROID) return;
        HdRendererBackend b = backend;
        if (b != null) {
            b.onToggle(enabled);
        }
    }
}
