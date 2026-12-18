import com.sun.jna.Function;
import com.sun.jna.Library;
import com.sun.jna.Memory;
import com.sun.jna.Native;
import com.sun.jna.NativeLibrary;
import com.sun.jna.Platform;
import com.sun.jna.Pointer;
import com.sun.jna.Structure;
import com.sun.jna.ptr.IntByReference;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Hardware-Accelerated 317HD / RLHD OpenGL Renderer for 2006Scape Desktop Client.
 * Supports:
 *  - Linux / macOS / ANGLE via JNA EGL 1.5 + OpenGL ES 3.0+ (with surfaceless fallback)
 *  - Windows via JNA WGL (opengl32.dll / gdi32.dll / user32.dll) OpenGL 3.3 Core/Compatibility
 *  - Pass 1: 2048x2048 Directional Sun Shadow Map Depth FBO
 *  - Pass 2: Main 317HD Scene FBO (3-vertex height-splatted terrain, Sobel normal mapping,
 *            9-tap PCF soft shadows, 317HD water shader, dynamic point lights, distance fog)
 *  - Pass 3: Post-Process Bloom + Tonemapping + Zero-Copy BGRA readout to DrawingArea.pixels
 */
public final class DesktopHd317Renderer implements HD317Pipeline.HdRendererBackend {

    // OpenGL Constants
    private static final int GL_DEPTH_BUFFER_BIT = 0x00000100;
    private static final int GL_COLOR_BUFFER_BIT = 0x00004000;
    private static final int GL_TRIANGLES = 0x0004;
    private static final int GL_TRIANGLE_STRIP = 0x0005;
    private static final int GL_SRC_ALPHA = 0x0302;
    private static final int GL_ONE_MINUS_SRC_ALPHA = 0x0303;
    private static final int GL_NONE = 0;
    private static final int GL_LEQUAL = 0x0203;
    private static final int GL_DEPTH_TEST = 0x0B71;
    private static final int GL_BLEND = 0x0BE2;
    private static final int GL_TEXTURE_2D = 0x0DE1;
    private static final int GL_UNSIGNED_BYTE = 0x1401;
    private static final int GL_UNSIGNED_INT = 0x1405;
    private static final int GL_FLOAT = 0x1406;
    private static final int GL_DEPTH_COMPONENT = 0x1902;
    private static final int GL_RGBA = 0x1908;
    private static final int GL_NEAREST = 0x2600;
    private static final int GL_LINEAR = 0x2601;
    private static final int GL_LINEAR_MIPMAP_LINEAR = 0x2703;
    private static final int GL_TEXTURE_MAG_FILTER = 0x2800;
    private static final int GL_TEXTURE_MIN_FILTER = 0x2801;
    private static final int GL_TEXTURE_WRAP_S = 0x2802;
    private static final int GL_TEXTURE_WRAP_T = 0x2803;
    private static final int GL_REPEAT = 0x2901;
    private static final int GL_POLYGON_OFFSET_FILL = 0x8037;
    private static final int GL_RGBA8 = 0x8058;
    private static final int GL_CLAMP_TO_EDGE = 0x812F;
    private static final int GL_DEPTH_COMPONENT24 = 0x81A6;
    private static final int GL_TEXTURE0 = 0x84C0;
    private static final int GL_TEXTURE1 = 0x84C1;
    private static final int GL_TEXTURE2 = 0x84C2;
    private static final int GL_TEXTURE_MAX_ANISOTROPY_EXT = 0x84FE;
    private static final int GL_TEXTURE_COMPARE_MODE = 0x884C;
    private static final int GL_TEXTURE_COMPARE_FUNC = 0x884D;
    private static final int GL_COMPARE_REF_TO_TEXTURE = 0x884E;
    private static final int GL_ARRAY_BUFFER = 0x8892;
    private static final int GL_PIXEL_PACK_BUFFER = 0x88EB;
    private static final int GL_STREAM_DRAW = 0x88E0;
    private static final int GL_STREAM_READ = 0x88E1;
    private static final int GL_STATIC_DRAW = 0x88E4;
    private static final int GL_MAP_READ_BIT = 0x0001;
    private static final int GL_FRAGMENT_SHADER = 0x8B30;
    private static final int GL_VERTEX_SHADER = 0x8B31;
    private static final int GL_COMPILE_STATUS = 0x8B81;
    private static final int GL_LINK_STATUS = 0x8B82;
    private static final int GL_TEXTURE_2D_ARRAY = 0x8C1A;
    private static final int GL_FRAMEBUFFER = 0x8D40;
    private static final int GL_RENDERBUFFER = 0x8D41;
    private static final int GL_COLOR_ATTACHMENT0 = 0x8CE0;
    private static final int GL_DEPTH_ATTACHMENT = 0x8D00;

    private int shadowMapSize = 2048;

    // JNA Interfaces for EGL + GLES3 (Linux / macOS / ANGLE)
    public interface EGLLibrary extends Library {
        Pointer eglGetDisplay(Pointer display_id);
        Pointer eglGetPlatformDisplay(int platform, Pointer native_display, Pointer attrib_list);
        boolean eglInitialize(Pointer dpy, int[] major, int[] minor);
        boolean eglChooseConfig(Pointer dpy, int[] attrib_list, Pointer[] configs, int config_size, int[] num_config);
        Pointer eglCreateContext(Pointer dpy, Pointer config, Pointer share_context, int[] attrib_list);
        Pointer eglCreatePbufferSurface(Pointer dpy, Pointer config, int[] attrib_list);
        boolean eglMakeCurrent(Pointer dpy, Pointer draw, Pointer read, Pointer ctx);
    }

    public interface GLES3Library extends Library {
        void glActiveTexture(int texture);
        void glAttachShader(int program, int shader);
        void glBindBuffer(int target, int buffer);
        void glBindFramebuffer(int target, int framebuffer);
        void glBindRenderbuffer(int target, int renderbuffer);
        void glBindTexture(int target, int texture);
        void glBindVertexArray(int array);
        void glBlendFunc(int sfactor, int dfactor);
        void glBufferData(int target, long size, Buffer data, int usage);
        void glBufferSubData(int target, long offset, long size, Buffer data);
        void glClear(int mask);
        void glClearColor(float red, float green, float blue, float alpha);
        void glCompileShader(int shader);
        int glCreateProgram();
        int glCreateShader(int type);
        void glDeleteBuffers(int n, int[] buffers);
        void glDeleteFramebuffers(int n, int[] framebuffers);
        void glDeleteProgram(int program);
        void glDeleteRenderbuffers(int n, int[] renderbuffers);
        void glDeleteShader(int shader);
        void glDeleteTextures(int n, int[] textures);
        void glDepthFunc(int func);
        void glDepthMask(boolean flag);
        void glDisable(int cap);
        void glDisableVertexAttribArray(int index);
        void glDrawArrays(int mode, int first, int count);
        void glDrawBuffers(int n, int[] bufs);
        void glEnable(int cap);
        void glEnableVertexAttribArray(int index);
        void glFramebufferRenderbuffer(int target, int attachment, int renderbuffertarget, int renderbuffer);
        void glFramebufferTexture2D(int target, int attachment, int textarget, int texture, int level);
        void glGenBuffers(int n, int[] buffers);
        void glGenFramebuffers(int n, int[] framebuffers);
        void glGenRenderbuffers(int n, int[] renderbuffers);
        void glGenTextures(int n, int[] textures);
        void glGenVertexArrays(int n, int[] arrays);
        void glGenerateMipmap(int target);
        void glGetProgramInfoLog(int program, int bufSize, int[] length, byte[] infoLog);
        void glGetProgramiv(int program, int pname, int[] params);
        void glGetShaderInfoLog(int shader, int bufSize, int[] length, byte[] infoLog);
        void glGetShaderiv(int shader, int pname, int[] params);
        int glGetUniformLocation(int program, String name);
        void glLinkProgram(int program);
        Pointer glMapBufferRange(int target, long offset, long length, int access);
        void glPolygonOffset(float factor, float units);
        void glReadBuffer(int src);
        void glReadPixels(int x, int y, int width, int height, int format, int type, Buffer pixels);
        void glRenderbufferStorage(int target, int internalformat, int width, int height);
        void glShaderSource(int shader, int count, String[] string, int[] length);
        void glTexImage2D(int target, int level, int internalformat, int width, int height, int border, int format, int type, Buffer pixels);
        void glTexImage3D(int target, int level, int internalformat, int width, int height, int depth, int border, int format, int type, Buffer pixels);
        void glTexParameterf(int target, int pname, float param);
        void glTexParameteri(int target, int pname, int param);
        void glUniform1f(int location, float v0);
        void glUniform1i(int location, int v0);
        void glUniform2f(int location, float v0, float v1);
        void glUniform3f(int location, float v0, float v1, float v2);
        void glUniform4fv(int location, int count, float[] value);
        void glUniformMatrix4fv(int location, int count, boolean transpose, float[] value);
        boolean glUnmapBuffer(int target);
        void glUseProgram(int program);
        void glVertexAttribPointer(int index, int size, int type, boolean normalized, int stride, Pointer pointer);
        void glViewport(int x, int y, int width, int height);
    }

    // JNA Interfaces for Windows WGL (opengl32.dll / gdi32.dll / user32.dll)
    public static class PIXELFORMATDESCRIPTOR extends Structure {
        public short nSize;
        public short nVersion;
        public int dwFlags;
        public byte iPixelType;
        public byte cColorBits;
        public byte cRedBits, cRedShift, cGreenBits, cGreenShift, cBlueBits, cBlueShift, cAlphaBits, cAlphaShift;
        public byte cAccumBits, cAccumRedBits, cAccumGreenBits, cAccumBlueBits, cAccumAlphaBits;
        public byte cDepthBits;
        public byte cStencilBits;
        public byte cAuxBuffers;
        public byte iLayerType;
        public byte bReserved;
        public int dwLayerMask, dwVisibleMask, dwDamageMask;

        @Override
        protected List<String> getFieldOrder() {
            return Arrays.asList(
                    "nSize", "nVersion", "dwFlags", "iPixelType", "cColorBits",
                    "cRedBits", "cRedShift", "cGreenBits", "cGreenShift", "cBlueBits", "cBlueShift", "cAlphaBits", "cAlphaShift",
                    "cAccumBits", "cAccumRedBits", "cAccumGreenBits", "cAccumBlueBits", "cAccumAlphaBits",
                    "cDepthBits", "cStencilBits", "cAuxBuffers", "iLayerType", "bReserved",
                    "dwLayerMask", "dwVisibleMask", "dwDamageMask"
            );
        }
    }

    public interface User32Library extends Library {
        Pointer CreateWindowExA(int dwExStyle, String lpClassName, String lpWindowName, int dwStyle,
                                int x, int y, int nWidth, int nHeight,
                                Pointer hWndParent, Pointer hMenu, Pointer hInstance, Pointer lpParam);
        Pointer GetDC(Pointer hWnd);
    }

    public interface Gdi32Library extends Library {
        int ChoosePixelFormat(Pointer hdc, PIXELFORMATDESCRIPTOR ppfd);
        boolean SetPixelFormat(Pointer hdc, int format, PIXELFORMATDESCRIPTOR ppfd);
    }

    public interface WglLibrary extends Library {
        Pointer wglCreateContext(Pointer hdc);
        boolean wglMakeCurrent(Pointer hdc, Pointer hglrc);
        Pointer wglGetProcAddress(String lpszProc);
    }

    private final HdProceduralGenerator procGen = new HdProceduralGenerator();
    private final HdSceneUploader sceneUploader = new HdSceneUploader();

    // Context & backend state
    private EGLLibrary eglLib = null;
    private GLES3Library gles = null;
    private WglLibrary wglLib = null;
    private NativeLibrary opengl32Lib = null;
    private final Map<String, Function> wglFunctions = new HashMap<>();
    private boolean useDesktopGlsl330 = false;

    private Pointer eglDisplay = Pointer.NULL;
    private Pointer eglContext = Pointer.NULL;
    private Pointer eglSurface = Pointer.NULL;
    private Pointer wglHdc = Pointer.NULL;
    private Pointer wglContext = Pointer.NULL;

    private Thread boundThread = null;
    private boolean glInitialized = false;
    private boolean glFailed = false;
    private boolean materialsInitialized = false;

    // Textures & Shader Programs
    private int diffuseArrayTex = 0;
    private int normalArrayTex = 0;
    private int shadowProgram = 0;
    private int sceneProgram = 0;
    private int postProgram = 0;
    private int vaoId = 0;

    // Uniform Locations - Shadow Program
    private int uShadowLightViewProj = -1;
    private int uShadowDiffuseArray = -1;

    // Uniform Locations - Scene Program
    private int uSceneViewProj = -1;
    private int uSceneLightViewProj = -1;
    private int uSceneDiffuseArray = -1;
    private int uSceneNormalArray = -1;
    private int uSceneShadowMap = -1;
    private int uSceneCameraPos = -1;
    private int uSceneSunDir = -1;
    private int uSceneSunColor = -1;
    private int uSceneAmbientColor = -1;
    private int uSceneSkyColor = -1;
    private int uSceneFogColor = -1;
    private int uSceneFogMin = -1;
    private int uSceneFogMax = -1;
    private int uSceneTime = -1;
    private int uSceneShadowTexelSize = -1;
    private int uSceneShadowsEnabled = -1;
    private int uSceneShadowSoftPcf = -1;
    private int uSceneGroundTextures = -1;
    private int uSceneNormalMapping = -1;
    private int uSceneWaterShader = -1;
    private int uSceneSaturation = -1;
    private int uSceneBrightness = -1;
    private int uSceneLightCount = -1;
    private int uSceneLightPosRad = -1;
    private int uSceneLightColorInt = -1;

    // Uniform Locations - Post Program
    private int uPostSceneTex = -1;
    private int uPostTexelSize = -1;
    private int uPostFxaaEnabled = -1;

    // GPU Buffers & Framebuffers
    private final int[] terrainVbos = new int[4];
    private final int[] terrainBucketCounts = new int[4];
    private final int[][] staticOpaqueVbos = new int[4][HdSceneUploader.CHUNKS_PER_PLANE];
    private final int[][] staticOpaqueCounts = new int[4][HdSceneUploader.CHUNKS_PER_PLANE];
    private final int[][] staticTransVbos = new int[4][HdSceneUploader.CHUNKS_PER_PLANE];
    private final int[][] staticTransCounts = new int[4][HdSceneUploader.CHUNKS_PER_PLANE];
    private final int[][] uploadedChunkGen = new int[4][HdSceneUploader.CHUNKS_PER_PLANE];
    private final boolean[] chunkVisible = new boolean[HdSceneUploader.CHUNKS_PER_PLANE];
    private int uploadedTerrainGenId = -1;
    private int sceneVbo = 0;
    private int transVbo = 0;
    private int quadVbo = 0;
    private long sceneVboCapacity = 0;
    private long transVboCapacity = 0;
    private int shadowFbo = 0;
    private int shadowDepthTex = 0;
    private int sceneFbo = 0;
    private int sceneColorTex = 0;
    private int sceneDepthRbo = 0;
    private int postFbo = 0;
    private int postColorTex = 0;

    private int fboWidth = 0;
    private int fboHeight = 0;
    private ByteBuffer readbackByteBuffer = null;
    private IntBuffer readbackIntBuffer = null;
    private final int[] pboIds = new int[2];
    private int pboIndex = 0;
    private boolean pboPrimed = false;

    // Camera & Environment State
    private int camX, camY, camZ, camPitch, camYaw;
    private final float[] viewProjMatrix = new float[16];
    private final float[] lightViewMatrix = new float[16];
    private final float[] lightProjMatrix = new float[16];
    private final float[] lightViewProjMatrix = new float[16];

    private final float[] sunDir = {-0.52f, -0.74f, -0.42f};
    private final float[] sunColor = {0.88f, 0.84f, 0.76f};
    private final float[] ambientColor = {0.46f, 0.52f, 0.62f};
    private final float[] skyColor = {0.62f, 0.78f, 0.94f};
    private final float[] fogColor = {0.68f, 0.81f, 0.94f};
    private float fogMin = 2100.0f;
    private float fogMax = 3500.0f;

    private static final int MAX_ACTIVE_LIGHTS = 16;
    private final float[] activeLightPosRad = new float[MAX_ACTIVE_LIGHTS * 4];
    private final float[] activeLightColorInt = new float[MAX_ACTIVE_LIGHTS * 4];
    private int activeLightCount = 0;

    private final long startTimeMs = System.currentTimeMillis();
    private boolean sceneLoaded = false;
    private Game lastGame = null;
    private ObjectManager lastObjectManager = null;
    private WorldController lastWorldController = null;

    public DesktopHd317Renderer() {
        float len = (float) Math.sqrt(sunDir[0] * sunDir[0] + sunDir[1] * sunDir[1] + sunDir[2] * sunDir[2]);
        sunDir[0] /= len;
        sunDir[1] /= len;
        sunDir[2] /= len;
    }

    @Override
    public boolean isGpuReady() {
        return !glFailed;
    }

    @Override
    public synchronized void onSceneLoad(Game game, ObjectManager objectManager, WorldController worldController) {
        this.lastGame = game;
        this.lastObjectManager = objectManager;
        this.lastWorldController = worldController;
        try {
            procGen.generateSceneData(game, objectManager, worldController);
            sceneUploader.setSceneContext(procGen, worldController);
            sceneLoaded = true;
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }

    @Override
    public void beginFrame(Game game, int xCam, int yCam, int zCam, int pitch, int yaw) {
        if (glFailed) return;

        if (!sceneLoaded && game != null && game.worldController != null) {
            procGen.generateSceneData(game, lastObjectManager, game.worldController);
            sceneUploader.setSceneContext(procGen, game.worldController);
            sceneLoaded = true;
        }

        this.camX = xCam;
        this.camY = yCam;
        this.camZ = zCam;
        this.camPitch = pitch;
        this.camYaw = yaw;

        updateEnvironmentProfile(game);
        sceneUploader.resetFrame();
    }

    @Override
    public void drawSimpleTile(Class43 tile, int plane, int tileX, int tileZ) {
        if (glFailed) return;
        sceneUploader.appendSimpleTile(tile, plane, tileX, tileZ);
    }

    @Override
    public void drawShapedTile(Class40 tile, int plane, int tileX, int tileZ) {
        if (glFailed) return;
        sceneUploader.appendShapedTile(tile, plane, tileX, tileZ);
    }

    @Override
    public void drawModel(Model model, int orientation, int sinPitch, int cosPitch, int sinYaw, int cosYaw,
                          int relX, int relY, int relZ, int uid) {
        if (glFailed) return;
        sceneUploader.appendModel(model, orientation, relX, relY, relZ, uid);
    }

    @Override
    public void endFrame(int[] dstPixels, int width, int height) {
        if (glFailed || dstPixels == null || width <= 0 || height <= 0) return;
        if (dstPixels.length < width * height) return;

        if (!ensureGlContext()) {
            return;
        }

        if (!materialsInitialized) {
            initMaterials();
        }

        ensureFramebuffers(width, height);

        this.camX = WorldController.anInt455;
        this.camY = WorldController.anInt456;
        this.camZ = WorldController.anInt457;

        if (vaoId != 0) {
            gles.glBindVertexArray(vaoId);
        }

        sceneUploader.rebuildDirtyChunks();

        int curTerrainGen = sceneUploader.getTerrainGenerationId();
        if (curTerrainGen != uploadedTerrainGenId) {
            for (int b = 0; b < 4; b++) {
                int cnt = sceneUploader.getStaticTerrainVertexCount(b);
                terrainBucketCounts[b] = cnt;
                if (cnt > 0) {
                    FloatBuffer tb = sceneUploader.prepareStaticTerrainBucket(b);
                    if (tb != null) {
                        gles.glBindBuffer(GL_ARRAY_BUFFER, terrainVbos[b]);
                        gles.glBufferData(GL_ARRAY_BUFFER, (long) cnt * HdSceneUploader.BYTES_PER_VERTEX, tb, GL_STATIC_DRAW);
                    }
                }
            }
            uploadedTerrainGenId = curTerrainGen;
        }

        for (int b = 0; b < 4; b++) {
            for (int c = 0; c < HdSceneUploader.CHUNKS_PER_PLANE; c++) {
                int gen = sceneUploader.getStaticSceneryChunkGen(b, c);
                if (gen != uploadedChunkGen[b][c]) {
                    uploadedChunkGen[b][c] = gen;
                    int soCnt = sceneUploader.getStaticSceneryOpaqueCount(b, c);
                    staticOpaqueCounts[b][c] = soCnt;
                    if (soCnt > 0) {
                        FloatBuffer sb = sceneUploader.prepareStaticBuffer(sceneUploader.getStaticSceneryOpaqueBucket(b, c), soCnt);
                        if (sb != null) {
                            gles.glBindBuffer(GL_ARRAY_BUFFER, staticOpaqueVbos[b][c]);
                            gles.glBufferData(GL_ARRAY_BUFFER, (long) soCnt * HdSceneUploader.BYTES_PER_VERTEX, sb, GL_STATIC_DRAW);
                        }
                    }
                    int stCnt = sceneUploader.getStaticSceneryTransCount(b, c);
                    staticTransCounts[b][c] = stCnt;
                    if (stCnt > 0) {
                        FloatBuffer stb = sceneUploader.prepareStaticBuffer(sceneUploader.getStaticSceneryTransBucket(b, c), stCnt);
                        if (stb != null) {
                            gles.glBindBuffer(GL_ARRAY_BUFFER, staticTransVbos[b][c]);
                            gles.glBufferData(GL_ARRAY_BUFFER, (long) stCnt * HdSceneUploader.BYTES_PER_VERTEX, stb, GL_STATIC_DRAW);
                        }
                    }
                }
            }
        }

        int opaqueCount = sceneUploader.getOpaqueVertexCount();
        int transCount = sceneUploader.getTransVertexCount();
        if (opaqueCount > 0) {
            FloatBuffer vb = sceneUploader.prepareOpaqueBuffer();
            sceneVboCapacity = uploadStreamVbo(sceneVbo, sceneVboCapacity, (long) opaqueCount * HdSceneUploader.BYTES_PER_VERTEX, vb);
        }
        if (transCount > 0) {
            FloatBuffer tvb = sceneUploader.prepareTransBuffer();
            transVboCapacity = uploadStreamVbo(transVbo, transVboCapacity, (long) transCount * HdSceneUploader.BYTES_PER_VERTEX, tvb);
        }

        computeCameraAndLightMatrices(width, height);
        selectActiveLights();

        boolean shadowsOn = HD317Pipeline.cfgShadowsEnabled;
        int desiredShadowSize = HD317Pipeline.cfgShadowResolution;
        if (shadowsOn && desiredShadowSize != shadowMapSize && (desiredShadowSize == 512 || desiredShadowSize == 1024 || desiredShadowSize == 2048)) {
            shadowMapSize = desiredShadowSize;
            gles.glBindTexture(GL_TEXTURE_2D, shadowDepthTex);
            gles.glTexImage2D(GL_TEXTURE_2D, 0, GL_DEPTH_COMPONENT24,
                    shadowMapSize, shadowMapSize, 0, GL_DEPTH_COMPONENT, GL_UNSIGNED_INT, null);
        }

        int maxPlane = WorldController.hdMaxPlane;
        float maxChunkDist = fogMax + HdSceneUploader.CHUNK_RADIUS;
        float maxChunkDistSq = maxChunkDist * maxChunkDist;
        boolean hasStaticOpaque = false;
        boolean hasStaticTrans = false;
        for (int c = 0; c < HdSceneUploader.CHUNKS_PER_PLANE; c++) {
            int cx = c / HdSceneUploader.CHUNKS_PER_AXIS;
            int cz = c % HdSceneUploader.CHUNKS_PER_AXIS;
            float centerX = (cx * HdSceneUploader.CHUNK_TILE_SIZE + HdSceneUploader.CHUNK_TILE_SIZE * 0.5f) * 128.0f;
            float centerZ = (cz * HdSceneUploader.CHUNK_TILE_SIZE + HdSceneUploader.CHUNK_TILE_SIZE * 0.5f) * 128.0f;
            float dx = centerX - camX;
            float dz = centerZ - camZ;
            boolean vis = (dx * dx + dz * dz) <= maxChunkDistSq;
            chunkVisible[c] = vis;
            if (vis) {
                for (int b = 0; b <= maxPlane; b++) {
                    if (staticOpaqueCounts[b][c] > 0) hasStaticOpaque = true;
                    if (staticTransCounts[b][c] > 0) hasStaticTrans = true;
                }
            }
        }

        // =====================================================================
        // PASS 1: Directional Sun Shadow Map Depth Pass (Models Only)
        // =====================================================================
        if (shadowsOn && (opaqueCount > 0 || hasStaticOpaque)) {
            gles.glBindFramebuffer(GL_FRAMEBUFFER, shadowFbo);
            gles.glViewport(0, 0, shadowMapSize, shadowMapSize);
            gles.glEnable(GL_DEPTH_TEST);
            gles.glDepthFunc(GL_LEQUAL);
            gles.glDepthMask(true);
            gles.glDisable(GL_BLEND);
            gles.glEnable(GL_POLYGON_OFFSET_FILL);
            gles.glPolygonOffset(1.5f, 3.0f);
            gles.glClear(GL_DEPTH_BUFFER_BIT);

            gles.glUseProgram(shadowProgram);
            gles.glUniformMatrix4fv(uShadowLightViewProj, 1, false, lightViewProjMatrix);

            gles.glActiveTexture(GL_TEXTURE0);
            gles.glBindTexture(GL_TEXTURE_2D_ARRAY, diffuseArrayTex);
            gles.glUniform1i(uShadowDiffuseArray, 0);

            for (int b = 0; b <= maxPlane; b++) {
                for (int c = 0; c < HdSceneUploader.CHUNKS_PER_PLANE; c++) {
                    if (!chunkVisible[c]) continue;
                    int soCnt = staticOpaqueCounts[b][c];
                    if (soCnt > 0) {
                        gles.glBindBuffer(GL_ARRAY_BUFFER, staticOpaqueVbos[b][c]);
                        gles.glEnableVertexAttribArray(0);
                        gles.glVertexAttribPointer(0, 3, GL_FLOAT, false, HdSceneUploader.BYTES_PER_VERTEX, Pointer.createConstant(0));
                        gles.glEnableVertexAttribArray(2);
                        gles.glVertexAttribPointer(2, 2, GL_FLOAT, false, HdSceneUploader.BYTES_PER_VERTEX, Pointer.createConstant(6 * 4));
                        gles.glEnableVertexAttribArray(4);
                        gles.glVertexAttribPointer(4, 4, GL_FLOAT, false, HdSceneUploader.BYTES_PER_VERTEX, Pointer.createConstant(12 * 4));
                        gles.glDrawArrays(GL_TRIANGLES, 0, soCnt);
                    }
                }
            }
            if (opaqueCount > 0) {
                gles.glBindBuffer(GL_ARRAY_BUFFER, sceneVbo);
                gles.glEnableVertexAttribArray(0);
                gles.glVertexAttribPointer(0, 3, GL_FLOAT, false, HdSceneUploader.BYTES_PER_VERTEX, Pointer.createConstant(0));
                gles.glEnableVertexAttribArray(2);
                gles.glVertexAttribPointer(2, 2, GL_FLOAT, false, HdSceneUploader.BYTES_PER_VERTEX, Pointer.createConstant(6 * 4));
                gles.glEnableVertexAttribArray(4);
                gles.glVertexAttribPointer(4, 4, GL_FLOAT, false, HdSceneUploader.BYTES_PER_VERTEX, Pointer.createConstant(12 * 4));
                gles.glDrawArrays(GL_TRIANGLES, 0, opaqueCount);
            }

            gles.glDisableVertexAttribArray(0);
            gles.glDisableVertexAttribArray(2);
            gles.glDisableVertexAttribArray(4);
            gles.glDisable(GL_POLYGON_OFFSET_FILL);
        }

        // =====================================================================
        // PASS 2: Main 317HD Scene Render Pass (Terrain + Models + Translucent)
        // =====================================================================
        gles.glBindFramebuffer(GL_FRAMEBUFFER, sceneFbo);
        gles.glViewport(0, 0, width, height);
        gles.glClearColor(fogColor[0], fogColor[1], fogColor[2], 0.0f);
        gles.glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        gles.glEnable(GL_DEPTH_TEST);
        gles.glDepthFunc(GL_LEQUAL);
        gles.glDepthMask(true);

        boolean hasTerrain = false;
        for (int b = 0; b <= maxPlane; b++) {
            if (terrainBucketCounts[b] > 0) { hasTerrain = true; break; }
        }

        if (hasTerrain || hasStaticOpaque || hasStaticTrans || opaqueCount > 0 || transCount > 0) {
            gles.glEnable(GL_BLEND);
            gles.glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA);

            gles.glUseProgram(sceneProgram);
            gles.glUniformMatrix4fv(uSceneViewProj, 1, false, viewProjMatrix);
            gles.glUniformMatrix4fv(uSceneLightViewProj, 1, false, lightViewProjMatrix);
            gles.glUniform3f(uSceneCameraPos, (float) camX, (float) camY, (float) camZ);
            gles.glUniform3f(uSceneSunDir, sunDir[0], sunDir[1], sunDir[2]);
            gles.glUniform3f(uSceneSunColor, sunColor[0], sunColor[1], sunColor[2]);
            gles.glUniform3f(uSceneAmbientColor, ambientColor[0], ambientColor[1], ambientColor[2]);
            gles.glUniform3f(uSceneSkyColor, skyColor[0], skyColor[1], skyColor[2]);
            gles.glUniform3f(uSceneFogColor, fogColor[0], fogColor[1], fogColor[2]);
            gles.glUniform1f(uSceneFogMin, HD317Pipeline.cfgAtmosphericFog ? fogMin : 999999.0f);
            gles.glUniform1f(uSceneFogMax, HD317Pipeline.cfgAtmosphericFog ? fogMax : 1000000.0f);
            float timeSec = (System.currentTimeMillis() - startTimeMs) * 0.001f;
            gles.glUniform1f(uSceneTime, timeSec);
            gles.glUniform1f(uSceneShadowTexelSize, 1.0f / shadowMapSize);
            gles.glUniform1i(uSceneShadowsEnabled, shadowsOn ? 1 : 0);
            gles.glUniform1i(uSceneShadowSoftPcf, HD317Pipeline.cfgShadowSoftPcf ? 1 : 0);
            gles.glUniform1i(uSceneGroundTextures, HD317Pipeline.cfgGroundTextures ? 1 : 0);
            gles.glUniform1i(uSceneNormalMapping, HD317Pipeline.cfgNormalMapping ? 1 : 0);
            gles.glUniform1i(uSceneWaterShader, HD317Pipeline.cfgWaterShader ? 1 : 0);
            gles.glUniform1f(uSceneSaturation, HD317Pipeline.cfgSaturation);
            gles.glUniform1f(uSceneBrightness, HD317Pipeline.cfgBrightness);

            gles.glUniform1i(uSceneLightCount, activeLightCount);
            if (activeLightCount > 0) {
                gles.glUniform4fv(uSceneLightPosRad, activeLightCount, activeLightPosRad);
                gles.glUniform4fv(uSceneLightColorInt, activeLightCount, activeLightColorInt);
            }

            gles.glActiveTexture(GL_TEXTURE0);
            gles.glBindTexture(GL_TEXTURE_2D_ARRAY, diffuseArrayTex);
            gles.glUniform1i(uSceneDiffuseArray, 0);

            gles.glActiveTexture(GL_TEXTURE1);
            gles.glBindTexture(GL_TEXTURE_2D_ARRAY, normalArrayTex);
            gles.glUniform1i(uSceneNormalArray, 1);

            gles.glActiveTexture(GL_TEXTURE2);
            gles.glBindTexture(GL_TEXTURE_2D, shadowDepthTex);
            gles.glUniform1i(uSceneShadowMap, 2);

            gles.glDepthMask(true);
            for (int b = 0; b <= maxPlane; b++) {
                int cnt = terrainBucketCounts[b];
                if (cnt > 0) {
                    gles.glBindBuffer(GL_ARRAY_BUFFER, terrainVbos[b]);
                    bindSceneVertexAttribs();
                    gles.glDrawArrays(GL_TRIANGLES, 0, cnt);
                }
            }

            for (int b = 0; b <= maxPlane; b++) {
                for (int c = 0; c < HdSceneUploader.CHUNKS_PER_PLANE; c++) {
                    if (!chunkVisible[c]) continue;
                    int soCnt = staticOpaqueCounts[b][c];
                    if (soCnt > 0) {
                        gles.glBindBuffer(GL_ARRAY_BUFFER, staticOpaqueVbos[b][c]);
                        bindSceneVertexAttribs();
                        gles.glDrawArrays(GL_TRIANGLES, 0, soCnt);
                    }
                }
            }

            if (opaqueCount > 0) {
                gles.glBindBuffer(GL_ARRAY_BUFFER, sceneVbo);
                bindSceneVertexAttribs();
                gles.glDepthMask(true);
                gles.glDrawArrays(GL_TRIANGLES, 0, opaqueCount);
            }

            for (int b = 0; b <= maxPlane; b++) {
                for (int c = 0; c < HdSceneUploader.CHUNKS_PER_PLANE; c++) {
                    if (!chunkVisible[c]) continue;
                    int stCnt = staticTransCounts[b][c];
                    if (stCnt > 0) {
                        gles.glBindBuffer(GL_ARRAY_BUFFER, staticTransVbos[b][c]);
                        bindSceneVertexAttribs();
                        gles.glDepthMask(false);
                        gles.glDrawArrays(GL_TRIANGLES, 0, stCnt);
                        gles.glDepthMask(true);
                    }
                }
            }

            if (transCount > 0) {
                gles.glBindBuffer(GL_ARRAY_BUFFER, transVbo);
                bindSceneVertexAttribs();
                gles.glDepthMask(false);
                gles.glDrawArrays(GL_TRIANGLES, 0, transCount);
                gles.glDepthMask(true);
            }

            unbindSceneVertexAttribs();
        }

        // =====================================================================
        // PASS 3: Post-Process Bloom + Tonemap + Zero-Copy BGRA Readout
        // =====================================================================
        gles.glBindFramebuffer(GL_FRAMEBUFFER, postFbo);
        gles.glViewport(0, 0, width, height);
        gles.glDisable(GL_DEPTH_TEST);
        gles.glDisable(GL_BLEND);

        gles.glUseProgram(postProgram);
        gles.glActiveTexture(GL_TEXTURE0);
        gles.glBindTexture(GL_TEXTURE_2D, sceneColorTex);
        gles.glUniform1i(uPostSceneTex, 0);
        gles.glUniform2f(uPostTexelSize, 1.0f / width, 1.0f / height);
        gles.glUniform1i(uPostFxaaEnabled, HD317Pipeline.cfgFxaaEnabled ? 1 : 0);

        gles.glBindBuffer(GL_ARRAY_BUFFER, quadVbo);
        gles.glEnableVertexAttribArray(0);
        gles.glVertexAttribPointer(0, 2, GL_FLOAT, false, 8, Pointer.createConstant(0));
        gles.glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
        gles.glDisableVertexAttribArray(0);

        int pixelCount = width * height;
        long byteSize = pixelCount * 4L;
        if (pboIds[0] != 0 && pboIds[1] != 0) {
            int writeIdx = pboIndex;
            int readIdx = 1 - pboIndex;

            // Enqueue async DMA readback for the current frame without stalling CPU
            gles.glBindBuffer(GL_PIXEL_PACK_BUFFER, pboIds[writeIdx]);
            gles.glReadPixels(0, 0, width, height, GL_RGBA, GL_UNSIGNED_BYTE, null);

            boolean copiedFromPbo = false;
            if (pboPrimed) {
                gles.glBindBuffer(GL_PIXEL_PACK_BUFFER, pboIds[readIdx]);
                Pointer mapped = gles.glMapBufferRange(GL_PIXEL_PACK_BUFFER, 0, byteSize, GL_MAP_READ_BIT);
                if (mapped != null && Pointer.nativeValue(mapped) != 0) {
                    ByteBuffer bb = mapped.getByteBuffer(0, byteSize).order(ByteOrder.LITTLE_ENDIAN);
                    bb.asIntBuffer().get(dstPixels, 0, pixelCount);
                    gles.glUnmapBuffer(GL_PIXEL_PACK_BUFFER);
                    copiedFromPbo = true;
                }
            }
            gles.glBindBuffer(GL_PIXEL_PACK_BUFFER, 0);
            pboPrimed = true;
            pboIndex = readIdx;

            if (!copiedFromPbo) {
                ((Buffer) readbackByteBuffer).position(0);
                gles.glReadPixels(0, 0, width, height, GL_RGBA, GL_UNSIGNED_BYTE, readbackByteBuffer);
                ((Buffer) readbackIntBuffer).position(0);
                readbackIntBuffer.get(dstPixels, 0, pixelCount);
            }
        } else {
            ((Buffer) readbackByteBuffer).position(0);
            gles.glReadPixels(0, 0, width, height, GL_RGBA, GL_UNSIGNED_BYTE, readbackByteBuffer);
            ((Buffer) readbackIntBuffer).position(0);
            readbackIntBuffer.get(dstPixels, 0, pixelCount);
        }
    }

    @Override
    public void onStaticChunkInvalidated(int tileX, int tileZ) {
        sceneUploader.invalidateChunk(tileX, tileZ);
    }

    @Override
    public void onToggle(boolean enabled) {
        if (enabled && !sceneLoaded && lastWorldController != null) {
            onSceneLoad(lastGame, lastObjectManager, lastWorldController);
        }
    }

    private long uploadStreamVbo(int vbo, long currentCapacity, long requiredBytes, FloatBuffer buf) {
        gles.glBindBuffer(GL_ARRAY_BUFFER, vbo);
        if (requiredBytes > currentCapacity) {
            long newCap = Math.max(requiredBytes, currentCapacity + (currentCapacity >> 1));
            gles.glBufferData(GL_ARRAY_BUFFER, newCap, null, GL_STREAM_DRAW);
            currentCapacity = newCap;
        }
        gles.glBufferSubData(GL_ARRAY_BUFFER, 0, requiredBytes, buf);
        return currentCapacity;
    }

    private void bindSceneVertexAttribs() {
        final int stride = HdSceneUploader.BYTES_PER_VERTEX;
        gles.glEnableVertexAttribArray(0);
        gles.glVertexAttribPointer(0, 3, GL_FLOAT, false, stride, Pointer.createConstant(0));
        gles.glEnableVertexAttribArray(1);
        gles.glVertexAttribPointer(1, 3, GL_FLOAT, false, stride, Pointer.createConstant(3 * 4));
        gles.glEnableVertexAttribArray(2);
        gles.glVertexAttribPointer(2, 2, GL_FLOAT, false, stride, Pointer.createConstant(6 * 4));
        gles.glEnableVertexAttribArray(3);
        gles.glVertexAttribPointer(3, 4, GL_FLOAT, false, stride, Pointer.createConstant(8 * 4));
        gles.glEnableVertexAttribArray(4);
        gles.glVertexAttribPointer(4, 4, GL_FLOAT, false, stride, Pointer.createConstant(12 * 4));
    }

    private void unbindSceneVertexAttribs() {
        gles.glDisableVertexAttribArray(0);
        gles.glDisableVertexAttribArray(1);
        gles.glDisableVertexAttribArray(2);
        gles.glDisableVertexAttribArray(3);
        gles.glDisableVertexAttribArray(4);
    }

    private void computeCameraAndLightMatrices(int width, int height) {
        double yawRad = (camYaw & 2047) * (2.0 * Math.PI / 2048.0);
        double pitchRad = (camPitch & 2047) * (2.0 * Math.PI / 2048.0);

        float sinY = (float) Math.sin(yawRad);
        float cosY = (float) Math.cos(yawRad);
        float sinP = (float) Math.sin(pitchRad);
        float cosP = (float) Math.cos(pitchRad);

        float r0x = cosY,         r0y = 0.0f, r0z = sinY;
        float r1x = sinP * sinY,  r1y = cosP, r1z = -sinP * cosY;
        float r2x = -cosP * sinY, r2y = sinP, r2z = cosP * cosY;

        float tx = -(r0x * camX + r0y * camY + r0z * camZ);
        float ty = -(r1x * camX + r1y * camY + r1z * camZ);
        float tz = -(r2x * camX + r2y * camY + r2z * camZ);

        float cx = Texture.textureInt1;
        float cy = Texture.textureInt2;
        float fov = 512.0f;

        float sx = (2.0f * fov) / width;
        float ox = (2.0f * cx / width) - 1.0f;
        float sy = (-2.0f * fov) / height;
        float oy = 1.0f - (2.0f * cy / height);

        float near = 50.0f;
        float far = Math.max(5400.0f, fogMax + 600.0f);
        float sz = (far + near) / (far - near);
        float oz = -(2.0f * far * near) / (far - near);

        viewProjMatrix[0]  = sx * r0x + ox * r2x;
        viewProjMatrix[4]  = sx * r0y + ox * r2y;
        viewProjMatrix[8]  = sx * r0z + ox * r2z;
        viewProjMatrix[12] = sx * tx  + ox * tz;

        viewProjMatrix[1]  = sy * r1x + oy * r2x;
        viewProjMatrix[5]  = sy * r1y + oy * r2y;
        viewProjMatrix[9]  = sy * r1z + oy * r2z;
        viewProjMatrix[13] = sy * ty  + oy * tz;

        viewProjMatrix[2]  = sz * r2x;
        viewProjMatrix[6]  = sz * r2y;
        viewProjMatrix[10] = sz * r2z;
        viewProjMatrix[14] = sz * tz + oz;

        viewProjMatrix[3]  = r2x;
        viewProjMatrix[7]  = r2y;
        viewProjMatrix[11] = r2z;
        viewProjMatrix[15] = tz;

        float focusDist = 800.0f + Math.max(0, Game.zoom) * 140.0f;
        float centerX = (float) Math.floor((camX + r2x * focusDist) / 16.0f) * 16.0f;
        float centerY = (float) Math.floor((camY + r2y * focusDist) / 16.0f) * 16.0f;
        float centerZ = (float) Math.floor((camZ + r2z * focusDist) / 16.0f) * 16.0f;

        float eyeX = centerX + sunDir[0] * 3600.0f;
        float eyeY = centerY + sunDir[1] * 3600.0f;
        float eyeZ = centerZ + sunDir[2] * 3600.0f;

        HD317Pipeline.setLookAtM(lightViewMatrix, 0, eyeX, eyeY, eyeZ, centerX, centerY, centerZ, 0.0f, -1.0f, 0.0f);
        float orthoHalf = 2600.0f + Math.max(0, Game.zoom) * 180.0f;
        HD317Pipeline.orthoM(lightProjMatrix, 0, -orthoHalf, orthoHalf, -orthoHalf, orthoHalf, 100.0f, 7200.0f);
        HD317Pipeline.multiplyMM(lightViewProjMatrix, 0, lightProjMatrix, 0, lightViewMatrix, 0);
    }

    private void selectActiveLights() {
        activeLightCount = 0;
        if (!HD317Pipeline.cfgDynamicLights) return;
        int total = procGen.sceneLightCount;
        if (total <= 0) return;

        float timeSec = (System.currentTimeMillis() - startTimeMs) * 0.001f;
        float flicker = 0.94f + 0.06f * (float) Math.sin(timeSec * 9.0);

        for (int i = 0; i < total && activeLightCount < MAX_ACTIVE_LIGHTS; i++) {
            int src = i * 4;
            float lx = procGen.sceneLightPosRad[src];
            float ly = procGen.sceneLightPosRad[src + 1];
            float lz = procGen.sceneLightPosRad[src + 2];
            float dx = lx - camX;
            float dz = lz - camZ;
            if (dx * dx + dz * dz < 3200.0f * 3200.0f) {
                int dst = activeLightCount * 4;
                activeLightPosRad[dst]     = lx;
                activeLightPosRad[dst + 1] = ly;
                activeLightPosRad[dst + 2] = lz;
                activeLightPosRad[dst + 3] = procGen.sceneLightPosRad[src + 3];

                activeLightColorInt[dst]     = procGen.sceneLightColorInt[src];
                activeLightColorInt[dst + 1] = procGen.sceneLightColorInt[src + 1];
                activeLightColorInt[dst + 2] = procGen.sceneLightColorInt[src + 2];
                activeLightColorInt[dst + 3] = procGen.sceneLightColorInt[src + 3] * flicker;
                activeLightCount++;
            }
        }
    }

    private void updateEnvironmentProfile(Game game) {
        float pX = 52.0f * 128.0f;
        float pZ = 52.0f * 128.0f;
        if (game != null && game.myPlayer != null) {
            pX = game.myPlayer.x;
            pZ = game.myPlayer.y;
        }
        float camDistToPlayer = (float) Math.hypot(camX - pX, camZ - pZ);

        float baseDist = WorldController.drawDistance * 144.0f;
        fogMax = Math.max(4800.0f, baseDist + camDistToPlayer + Math.max(0, Game.zoom) * 200.0f);
        fogMin = fogMax * 0.75f;

        int worldX = 3222;
        int worldY = 3218;
        if (game != null && game.myPlayer != null) {
            worldX = game.baseX + game.myPlayer.smallX[0];
            worldY = game.baseY + game.myPlayer.smallY[0];
        }

        if (worldY >= 6000) {
            if ((worldX >= 2360 && worldX <= 2500 && worldY >= 5000 && worldY <= 5200)
                    || (worldX >= 2800 && worldX <= 2900 && worldY >= 9500)) {
                setColors(1.10f, 0.55f, 0.28f, 0.52f, 0.24f, 0.16f, 0.34f, 0.12f, 0.06f);
                fogMin = fogMax * 0.55f;
            } else {
                setColors(0.75f, 0.74f, 0.72f, 0.38f, 0.42f, 0.50f, 0.10f, 0.12f, 0.16f);
                fogMin = fogMax * 0.60f;
            }
        } else if (worldY >= 3520 && worldY <= 4000) {
            setColors(0.82f, 0.74f, 0.68f, 0.44f, 0.40f, 0.42f, 0.25f, 0.20f, 0.20f);
        } else if (worldX >= 3400 && worldX <= 3600 && worldY >= 3150 && worldY <= 3550) {
            setColors(0.78f, 0.84f, 0.72f, 0.38f, 0.48f, 0.42f, 0.22f, 0.28f, 0.23f);
        } else {
            setColors(1.12f, 1.01f, 0.86f, 0.48f, 0.57f, 0.70f, 0.66f, 0.79f, 0.92f);
        }
    }

    private void setColors(float sr, float sg, float sb, float ar, float ag, float ab, float fr, float fg, float fb) {
        sunColor[0] = sr; sunColor[1] = sg; sunColor[2] = sb;
        ambientColor[0] = ar; ambientColor[1] = ag; ambientColor[2] = ab;
        fogColor[0] = fr; fogColor[1] = fg; fogColor[2] = fb;
        skyColor[0] = fr; skyColor[1] = fg; skyColor[2] = fb;
    }

    private boolean ensureGlContext() {
        Thread current = Thread.currentThread();
        if (glInitialized && boundThread == current) {
            return true;
        }
        try {
            if (Platform.isWindows()) {
                if (!ensureWglContext()) {
                    glFailed = true;
                    return false;
                }
            } else {
                if (!ensureEglContext()) {
                    glFailed = true;
                    return false;
                }
            }

            boundThread = current;
            if (!glInitialized) {
                initGlResources();
                glInitialized = !glFailed;
            }
            return glInitialized;
        } catch (Throwable t) {
            t.printStackTrace();
            glFailed = true;
            return false;
        }
    }

    private boolean ensureEglContext() {
        if (eglLib == null) {
            eglLib = (EGLLibrary) Native.loadLibrary("EGL", EGLLibrary.class);
            gles = (GLES3Library) Native.loadLibrary("GLESv2", GLES3Library.class);
            useDesktopGlsl330 = false;
        }

        if (eglDisplay == Pointer.NULL) {
            int[] major = new int[1];
            int[] minor = new int[1];

            Pointer dpy = eglLib.eglGetDisplay(Pointer.NULL);
            boolean ok = (dpy != Pointer.NULL) && eglLib.eglInitialize(dpy, major, minor);
            if (!ok) {
                // Fallback to EGL_PLATFORM_SURFACELESS_MESA (0x31DD)
                dpy = eglLib.eglGetPlatformDisplay(0x31DD, Pointer.NULL, Pointer.NULL);
                ok = (dpy != Pointer.NULL) && eglLib.eglInitialize(dpy, major, minor);
            }
            if (!ok) {
                return false;
            }
            eglDisplay = dpy;

            int[] configAttribs = {
                    0x3040 /* EGL_RENDERABLE_TYPE */, 0x0040 /* EGL_OPENGL_ES3_BIT_KHR */,
                    0x3033 /* EGL_SURFACE_TYPE */, 0x0001 /* EGL_PBUFFER_BIT */,
                    0x3024 /* EGL_RED_SIZE */, 8,
                    0x3023 /* EGL_GREEN_SIZE */, 8,
                    0x3022 /* EGL_BLUE_SIZE */, 8,
                    0x3021 /* EGL_ALPHA_SIZE */, 8,
                    0x3025 /* EGL_DEPTH_SIZE */, 24,
                    0x3038 /* EGL_NONE */
            };
            Pointer[] configs = new Pointer[1];
            int[] numConfigs = new int[1];
            if (!eglLib.eglChooseConfig(eglDisplay, configAttribs, configs, 1, numConfigs) || numConfigs[0] == 0) {
                int[] fallbackAttribs = {
                        0x3040 /* EGL_RENDERABLE_TYPE */, 0x0040 /* EGL_OPENGL_ES3_BIT_KHR */,
                        0x3024 /* EGL_RED_SIZE */, 8,
                        0x3023 /* EGL_GREEN_SIZE */, 8,
                        0x3022 /* EGL_BLUE_SIZE */, 8,
                        0x3025 /* EGL_DEPTH_SIZE */, 24,
                        0x3038 /* EGL_NONE */
                };
                if (!eglLib.eglChooseConfig(eglDisplay, fallbackAttribs, configs, 1, numConfigs) || numConfigs[0] == 0) {
                    return false;
                }
            }

            int[] ctxAttribs = {
                    0x3098 /* EGL_CONTEXT_CLIENT_VERSION */, 3,
                    0x3038 /* EGL_NONE */
            };
            eglContext = eglLib.eglCreateContext(eglDisplay, configs[0], Pointer.NULL, ctxAttribs);
            if (eglContext == Pointer.NULL) {
                return false;
            }

            int[] pbufAttribs = {
                    0x3057 /* EGL_WIDTH */, 16,
                    0x3056 /* EGL_HEIGHT */, 16,
                    0x3038 /* EGL_NONE */
            };
            eglSurface = eglLib.eglCreatePbufferSurface(eglDisplay, configs[0], pbufAttribs);
        }

        Pointer surf = (eglSurface != null) ? eglSurface : Pointer.NULL;
        if (!eglLib.eglMakeCurrent(eglDisplay, surf, surf, eglContext)) {
            if (!eglLib.eglMakeCurrent(eglDisplay, Pointer.NULL, Pointer.NULL, eglContext)) {
                return false;
            }
        }
        return true;
    }

    private boolean ensureWglContext() {
        if (wglLib == null) {
            User32Library user32 = (User32Library) Native.loadLibrary("user32", User32Library.class);
            Gdi32Library gdi32 = (Gdi32Library) Native.loadLibrary("gdi32", Gdi32Library.class);
            wglLib = (WglLibrary) Native.loadLibrary("opengl32", WglLibrary.class);
            opengl32Lib = NativeLibrary.getInstance("opengl32");
            useDesktopGlsl330 = true;

            Pointer hwnd = user32.CreateWindowExA(0, "STATIC", "2006Scape317HD", 0, 0, 0, 16, 16,
                    Pointer.NULL, Pointer.NULL, Pointer.NULL, Pointer.NULL);
            if (hwnd == Pointer.NULL) return false;
            wglHdc = user32.GetDC(hwnd);
            if (wglHdc == Pointer.NULL) return false;

            PIXELFORMATDESCRIPTOR pfd = new PIXELFORMATDESCRIPTOR();
            pfd.nSize = (short) pfd.size();
            pfd.nVersion = 1;
            pfd.dwFlags = 0x00000004 /* PFD_DRAW_TO_WINDOW */ | 0x00000020 /* PFD_SUPPORT_OPENGL */ | 0x00000001 /* PFD_DOUBLEBUFFER */;
            pfd.iPixelType = 0 /* PFD_TYPE_RGBA */;
            pfd.cColorBits = 32;
            pfd.cDepthBits = 24;
            pfd.write();

            int pf = gdi32.ChoosePixelFormat(wglHdc, pfd);
            if (pf == 0 || !gdi32.SetPixelFormat(wglHdc, pf, pfd)) {
                return false;
            }

            Pointer baseCtx = wglLib.wglCreateContext(wglHdc);
            if (baseCtx == Pointer.NULL || !wglLib.wglMakeCurrent(wglHdc, baseCtx)) {
                return false;
            }
            wglContext = baseCtx;

            Pointer createAttribsPtr = wglLib.wglGetProcAddress("wglCreateContextAttribsARB");
            if (createAttribsPtr != null && Pointer.nativeValue(createAttribsPtr) != 0) {
                Function createAttribs = Function.getFunction(createAttribsPtr, Function.ALT_CONVENTION);
                int[] attribs = {
                        0x2091 /* WGL_CONTEXT_MAJOR_VERSION_ARB */, 3,
                        0x2092 /* WGL_CONTEXT_MINOR_VERSION_ARB */, 3,
                        0
                };
                Pointer coreCtx = (Pointer) createAttribs.invoke(Pointer.class, new Object[]{wglHdc, Pointer.NULL, attribs});
                if (coreCtx != null && Pointer.nativeValue(coreCtx) != 0) {
                    wglLib.wglMakeCurrent(wglHdc, coreCtx);
                    wglContext = coreCtx;
                }
            }

            gles = createWglGlesProxy();
        }
        return wglLib.wglMakeCurrent(wglHdc, wglContext);
    }

    private Function getWglFunc(String name) {
        Function f = wglFunctions.get(name);
        if (f != null) return f;
        Pointer p = wglLib.wglGetProcAddress(name);
        if (p != null && Pointer.nativeValue(p) != 0) {
            f = Function.getFunction(p, Function.ALT_CONVENTION);
        } else {
            f = opengl32Lib.getFunction(name, Function.ALT_CONVENTION);
        }
        wglFunctions.put(name, f);
        return f;
    }

    private GLES3Library createWglGlesProxy() {
        return (GLES3Library) java.lang.reflect.Proxy.newProxyInstance(
                GLES3Library.class.getClassLoader(),
                new Class<?>[]{GLES3Library.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("glShaderSource".equals(name)) {
                        int shader = (Integer) args[0];
                        String[] strs = (String[]) args[2];
                        byte[] bytes = (strs[0] + "\0").getBytes("UTF-8");
                        Memory mem = new Memory(bytes.length);
                        mem.write(0, bytes, 0, bytes.length);
                        Memory ptrArray = new Memory(Native.POINTER_SIZE);
                        ptrArray.setPointer(0, mem);
                        getWglFunc(name).invokeVoid(new Object[]{shader, 1, ptrArray, Pointer.NULL});
                        return null;
                    }
                    Function fn = getWglFunc(name);
                    Class<?> ret = method.getReturnType();
                    if (ret == void.class || ret == Void.class) {
                        fn.invokeVoid(args);
                        return null;
                    } else if (ret == int.class || ret == Integer.class) {
                        return fn.invokeInt(args);
                    }
                    return fn.invoke(ret, args);
                }
        );
    }

    private void initMaterials() {
        if (materialsInitialized) return;

        final int size = HdMaterial.TEX_SIZE;
        final int layers = HdMaterial.LAYER_COUNT;
        final int layerBytes = size * size * 4;

        ByteBuffer diffuseBuf = ByteBuffer.allocateDirect(layers * layerBytes).order(ByteOrder.nativeOrder());
        ByteBuffer normalBuf = ByteBuffer.allocateDirect(layers * layerBytes).order(ByteOrder.nativeOrder());

        HdMaterial.populateTextureBuffers(diffuseBuf, normalBuf);

        int[] texIds = new int[2];
        gles.glGenTextures(2, texIds);
        diffuseArrayTex = texIds[0];
        normalArrayTex = texIds[1];

        gles.glBindTexture(GL_TEXTURE_2D_ARRAY, diffuseArrayTex);
        gles.glTexImage3D(GL_TEXTURE_2D_ARRAY, 0, GL_RGBA8, size, size, layers, 0, GL_RGBA, GL_UNSIGNED_BYTE, diffuseBuf);
        gles.glGenerateMipmap(GL_TEXTURE_2D_ARRAY);
        gles.glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR);
        gles.glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        gles.glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_WRAP_S, GL_REPEAT);
        gles.glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_WRAP_T, GL_REPEAT);
        gles.glTexParameterf(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MAX_ANISOTROPY_EXT, 8.0f);

        gles.glBindTexture(GL_TEXTURE_2D_ARRAY, normalArrayTex);
        gles.glTexImage3D(GL_TEXTURE_2D_ARRAY, 0, GL_RGBA8, size, size, layers, 0, GL_RGBA, GL_UNSIGNED_BYTE, normalBuf);
        gles.glGenerateMipmap(GL_TEXTURE_2D_ARRAY);
        gles.glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MIN_FILTER, GL_LINEAR_MIPMAP_LINEAR);
        gles.glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        gles.glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_WRAP_S, GL_REPEAT);
        gles.glTexParameteri(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_WRAP_T, GL_REPEAT);
        gles.glTexParameterf(GL_TEXTURE_2D_ARRAY, GL_TEXTURE_MAX_ANISOTROPY_EXT, 8.0f);

        gles.glBindTexture(GL_TEXTURE_2D_ARRAY, 0);
        materialsInitialized = true;
    }

    private int createProgram(String vertSrc, String fragSrc) {
        if (useDesktopGlsl330) {
            vertSrc = HD317Pipeline.adaptGlslForDesktop330(vertSrc);
            fragSrc = HD317Pipeline.adaptGlslForDesktop330(fragSrc);
        }
        int vs = compileShader(GL_VERTEX_SHADER, vertSrc);
        if (vs == 0) return 0;
        int fs = compileShader(GL_FRAGMENT_SHADER, fragSrc);
        if (fs == 0) {
            gles.glDeleteShader(vs);
            return 0;
        }
        int prog = gles.glCreateProgram();
        gles.glAttachShader(prog, vs);
        gles.glAttachShader(prog, fs);
        gles.glLinkProgram(prog);

        int[] linkStatus = new int[1];
        gles.glGetProgramiv(prog, GL_LINK_STATUS, linkStatus);
        gles.glDeleteShader(vs);
        gles.glDeleteShader(fs);

        if (linkStatus[0] == 0) {
            byte[] logBytes = new byte[2048];
            int[] len = new int[1];
            gles.glGetProgramInfoLog(prog, logBytes.length, len, logBytes);
            System.err.println("317HD Program link failed: " + new String(logBytes, 0, Math.max(0, len[0])));
            gles.glDeleteProgram(prog);
            return 0;
        }
        return prog;
    }

    private int compileShader(int type, String src) {
        int shader = gles.glCreateShader(type);
        gles.glShaderSource(shader, 1, new String[]{src}, null);
        gles.glCompileShader(shader);
        int[] compiled = new int[1];
        gles.glGetShaderiv(shader, GL_COMPILE_STATUS, compiled);
        if (compiled[0] == 0) {
            byte[] logBytes = new byte[2048];
            int[] len = new int[1];
            gles.glGetShaderInfoLog(shader, logBytes.length, len, logBytes);
            System.err.println("317HD Shader compile error: " + new String(logBytes, 0, Math.max(0, len[0])));
            gles.glDeleteShader(shader);
            return 0;
        }
        return shader;
    }

    private void initGlResources() {
        try {
            int[] vaos = new int[1];
            gles.glGenVertexArrays(1, vaos);
            vaoId = vaos[0];
            if (vaoId != 0) {
                gles.glBindVertexArray(vaoId);
            }
        } catch (Throwable ignored) {
        }

        shadowProgram = createProgram(HD317Pipeline.SHADOW_VERT, HD317Pipeline.SHADOW_FRAG);
        sceneProgram = createProgram(HD317Pipeline.SCENE_VERT, HD317Pipeline.SCENE_FRAG);
        postProgram = createProgram(HD317Pipeline.POST_VERT, HD317Pipeline.POST_FRAG);

        if (shadowProgram == 0 || sceneProgram == 0 || postProgram == 0) {
            glFailed = true;
            return;
        }

        uShadowLightViewProj = gles.glGetUniformLocation(shadowProgram, "uLightViewProj");
        uShadowDiffuseArray  = gles.glGetUniformLocation(shadowProgram, "uDiffuseArray");

        uSceneViewProj       = gles.glGetUniformLocation(sceneProgram, "uViewProj");
        uSceneLightViewProj  = gles.glGetUniformLocation(sceneProgram, "uLightViewProj");
        uSceneDiffuseArray   = gles.glGetUniformLocation(sceneProgram, "uDiffuseArray");
        uSceneNormalArray    = gles.glGetUniformLocation(sceneProgram, "uNormalArray");
        uSceneShadowMap      = gles.glGetUniformLocation(sceneProgram, "uShadowMap");
        uSceneCameraPos      = gles.glGetUniformLocation(sceneProgram, "uCameraPos");
        uSceneSunDir         = gles.glGetUniformLocation(sceneProgram, "uSunDir");
        uSceneSunColor       = gles.glGetUniformLocation(sceneProgram, "uSunColor");
        uSceneAmbientColor   = gles.glGetUniformLocation(sceneProgram, "uAmbientColor");
        uSceneSkyColor       = gles.glGetUniformLocation(sceneProgram, "uSkyColor");
        uSceneFogColor       = gles.glGetUniformLocation(sceneProgram, "uFogColor");
        uSceneFogMin         = gles.glGetUniformLocation(sceneProgram, "uFogMin");
        uSceneFogMax         = gles.glGetUniformLocation(sceneProgram, "uFogMax");
        uSceneTime           = gles.glGetUniformLocation(sceneProgram, "uTime");
        uSceneShadowTexelSize = gles.glGetUniformLocation(sceneProgram, "uShadowTexelSize");
        uSceneShadowsEnabled = gles.glGetUniformLocation(sceneProgram, "uShadowsEnabled");
        uSceneShadowSoftPcf  = gles.glGetUniformLocation(sceneProgram, "uShadowSoftPcf");
        uSceneGroundTextures = gles.glGetUniformLocation(sceneProgram, "uGroundTextures");
        uSceneNormalMapping  = gles.glGetUniformLocation(sceneProgram, "uNormalMapping");
        uSceneWaterShader    = gles.glGetUniformLocation(sceneProgram, "uWaterShader");
        uSceneSaturation     = gles.glGetUniformLocation(sceneProgram, "uSaturation");
        uSceneBrightness     = gles.glGetUniformLocation(sceneProgram, "uBrightness");
        uSceneLightCount     = gles.glGetUniformLocation(sceneProgram, "uLightCount");
        uSceneLightPosRad    = gles.glGetUniformLocation(sceneProgram, "uLightPosRad");
        uSceneLightColorInt  = gles.glGetUniformLocation(sceneProgram, "uLightColorInt");

        uPostSceneTex        = gles.glGetUniformLocation(postProgram, "uSceneTex");
        uPostTexelSize       = gles.glGetUniformLocation(postProgram, "uTexelSize");
        uPostFxaaEnabled     = gles.glGetUniformLocation(postProgram, "uFxaaEnabled");

        int staticCount = 4 * HdSceneUploader.CHUNKS_PER_PLANE;
        int totalVbos = 7 + staticCount * 2;
        int[] vbos = new int[totalVbos];
        gles.glGenBuffers(totalVbos, vbos);
        terrainVbos[0] = vbos[0];
        terrainVbos[1] = vbos[1];
        terrainVbos[2] = vbos[2];
        terrainVbos[3] = vbos[3];
        sceneVbo = vbos[4];
        transVbo = vbos[5];
        quadVbo = vbos[6];
        int idx = 7;
        for (int b = 0; b < 4; b++) {
            for (int c = 0; c < HdSceneUploader.CHUNKS_PER_PLANE; c++) {
                staticOpaqueVbos[b][c] = vbos[idx++];
                staticTransVbos[b][c] = vbos[idx++];
            }
        }

        float[] quadVerts = {
                -1.0f, -1.0f,
                 1.0f, -1.0f,
                -1.0f,  1.0f,
                 1.0f,  1.0f
        };
        FloatBuffer qBuf = ByteBuffer.allocateDirect(quadVerts.length * 4)
                .order(ByteOrder.nativeOrder()).asFloatBuffer();
        qBuf.put(quadVerts);
        ((Buffer) qBuf).position(0);
        gles.glBindBuffer(GL_ARRAY_BUFFER, quadVbo);
        gles.glBufferData(GL_ARRAY_BUFFER, quadVerts.length * 4L, qBuf, GL_STATIC_DRAW);

        int[] fbos = new int[1];
        int[] texs = new int[1];
        gles.glGenFramebuffers(1, fbos);
        gles.glGenTextures(1, texs);
        shadowFbo = fbos[0];
        shadowDepthTex = texs[0];

        gles.glBindTexture(GL_TEXTURE_2D, shadowDepthTex);
        gles.glTexImage2D(GL_TEXTURE_2D, 0, GL_DEPTH_COMPONENT24,
                shadowMapSize, shadowMapSize, 0, GL_DEPTH_COMPONENT, GL_UNSIGNED_INT, null);
        gles.glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        gles.glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        gles.glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        gles.glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        gles.glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_MODE, GL_COMPARE_REF_TO_TEXTURE);
        gles.glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_COMPARE_FUNC, GL_LEQUAL);

        gles.glBindFramebuffer(GL_FRAMEBUFFER, shadowFbo);
        gles.glFramebufferTexture2D(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_TEXTURE_2D, shadowDepthTex, 0);
        gles.glDrawBuffers(1, new int[]{GL_NONE});
        gles.glReadBuffer(GL_NONE);
        gles.glBindFramebuffer(GL_FRAMEBUFFER, 0);
    }

    private void ensureFramebuffers(int w, int h) {
        if (fboWidth == w && fboHeight == h && sceneFbo != 0 && postFbo != 0 && readbackByteBuffer != null) {
            return;
        }

        if (sceneFbo != 0) {
            gles.glDeleteFramebuffers(2, new int[]{sceneFbo, postFbo});
            gles.glDeleteTextures(2, new int[]{sceneColorTex, postColorTex});
            gles.glDeleteRenderbuffers(1, new int[]{sceneDepthRbo});
        }

        fboWidth = w;
        fboHeight = h;

        int[] fbos = new int[2];
        int[] texs = new int[2];
        int[] rbos = new int[1];
        gles.glGenFramebuffers(2, fbos);
        gles.glGenTextures(2, texs);
        gles.glGenRenderbuffers(1, rbos);

        sceneFbo = fbos[0];
        postFbo = fbos[1];
        sceneColorTex = texs[0];
        postColorTex = texs[1];
        sceneDepthRbo = rbos[0];

        gles.glBindTexture(GL_TEXTURE_2D, sceneColorTex);
        gles.glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, null);
        gles.glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        gles.glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        gles.glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        gles.glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);

        gles.glBindRenderbuffer(GL_RENDERBUFFER, sceneDepthRbo);
        gles.glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH_COMPONENT24, w, h);

        gles.glBindFramebuffer(GL_FRAMEBUFFER, sceneFbo);
        gles.glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, sceneColorTex, 0);
        gles.glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_RENDERBUFFER, sceneDepthRbo);

        gles.glBindTexture(GL_TEXTURE_2D, postColorTex);
        gles.glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, w, h, 0, GL_RGBA, GL_UNSIGNED_BYTE, null);
        gles.glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_NEAREST);
        gles.glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_NEAREST);

        gles.glBindFramebuffer(GL_FRAMEBUFFER, postFbo);
        gles.glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, postColorTex, 0);

        gles.glBindFramebuffer(GL_FRAMEBUFFER, 0);

        readbackByteBuffer = ByteBuffer.allocateDirect(w * h * 4).order(ByteOrder.LITTLE_ENDIAN);
        readbackIntBuffer = readbackByteBuffer.asIntBuffer();

        if (pboIds[0] != 0) {
            gles.glDeleteBuffers(2, pboIds);
            pboIds[0] = 0;
            pboIds[1] = 0;
        }
        gles.glGenBuffers(2, pboIds);
        long byteSize = (long) w * h * 4L;
        for (int i = 0; i < 2; i++) {
            gles.glBindBuffer(GL_PIXEL_PACK_BUFFER, pboIds[i]);
            gles.glBufferData(GL_PIXEL_PACK_BUFFER, byteSize, null, GL_STREAM_READ);
        }
        gles.glBindBuffer(GL_PIXEL_PACK_BUFFER, 0);
        pboIndex = 0;
        pboPrimed = false;
    }
}
