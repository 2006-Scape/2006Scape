/**
 * Shared per-frame camera, lighting, fog, and scene upload state for all 317HD renderer backends.
 */
public final class Hd317FrameState {

    public static final int MAX_ACTIVE_LIGHTS = 16;

    public final HdProceduralGenerator procGen = new HdProceduralGenerator();
    public final HdSceneUploader sceneUploader = new HdSceneUploader();

    public int camX, camY, camZ, camPitch, camYaw;
    public final float[] viewProjMatrix = new float[16];
    public final float[] lightViewMatrix = new float[16];
    public final float[] lightProjMatrix = new float[16];
    public final float[] lightViewProjMatrix = new float[16];

    public final float[] sunDir = {-0.52f, -0.74f, -0.42f};
    public final float[] sunColor = {0.88f, 0.84f, 0.76f};
    public final float[] ambientColor = {0.46f, 0.52f, 0.62f};
    public final float[] skyColor = {0.62f, 0.78f, 0.94f};
    public final float[] fogColor = {0.68f, 0.81f, 0.94f};
    public float fogMin = 2100.0f;
    public float fogMax = 3500.0f;
    private final float[] envFogBounds = new float[2];

    public final float[] activeLightPosRad = new float[MAX_ACTIVE_LIGHTS * 4];
    public final float[] activeLightColorInt = new float[MAX_ACTIVE_LIGHTS * 4];
    public int activeLightCount = 0;

    public final long startTimeMs = System.currentTimeMillis();
    public boolean sceneLoaded = false;
    public Game lastGame = null;
    public ObjectManager lastObjectManager = null;
    public WorldController lastWorldController = null;

    public Hd317FrameState() {
        float len = (float) Math.sqrt(sunDir[0] * sunDir[0] + sunDir[1] * sunDir[1] + sunDir[2] * sunDir[2]);
        sunDir[0] /= len;
        sunDir[1] /= len;
        sunDir[2] /= len;
    }

    public void onSceneLoad(Game game, ObjectManager objectManager, WorldController worldController) {
        this.lastGame = game;
        this.lastObjectManager = objectManager;
        this.lastWorldController = worldController;
        procGen.generateSceneData(game, objectManager, worldController);
        sceneUploader.setSceneContext(procGen, worldController);
        sceneLoaded = true;
    }

    public void beginFrame(Game game, int xCam, int yCam, int zCam, int pitch, int yaw, boolean regenerateOnLateInit) {
        if (!sceneLoaded && game != null && game.worldController != null) {
            if (regenerateOnLateInit) {
                procGen.generateSceneData(game, lastObjectManager, game.worldController);
            }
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

    public void updateEnvironmentProfile(Game game) {
        boolean hasPlayer = (game != null && game.myPlayer != null);
        float pX = hasPlayer ? game.myPlayer.x : 0.0f;
        float pZ = hasPlayer ? game.myPlayer.y : 0.0f;
        int worldX = hasPlayer ? (game.baseX + game.myPlayer.smallX[0]) : 3222;
        int worldY = hasPlayer ? (game.baseY + game.myPlayer.smallY[0]) : 3218;
        HD317Pipeline.computeEnvironmentProfile(
                camX, camZ, pX, pZ, hasPlayer, worldX, worldY,
                WorldController.drawDistance, Game.zoom,
                envFogBounds, sunColor, ambientColor, fogColor, skyColor);
        fogMin = envFogBounds[0];
        fogMax = envFogBounds[1];
    }

    public void computeCameraAndLightMatrices(int width, int height, boolean flipYProj) {
        HD317Pipeline.computeCameraAndLightMatrices(
                width, height, camX, camY, camZ, camPitch, camYaw,
                Texture.textureInt1, Texture.textureInt2, fogMax, Game.zoom,
                sunDir, flipYProj,
                viewProjMatrix, lightViewMatrix, lightProjMatrix, lightViewProjMatrix);
    }

    public void selectActiveLights() {
        activeLightCount = HD317Pipeline.selectActiveLights(
                procGen, camX, camZ, System.currentTimeMillis() - startTimeMs,
                MAX_ACTIVE_LIGHTS, activeLightPosRad, activeLightColorInt);
    }

    public void onStaticChunkInvalidated(int tileX, int tileZ) {
        sceneUploader.invalidateChunk(tileX, tileZ);
    }

    public void onToggle(boolean enabled) {
        if (enabled && !sceneLoaded && lastObjectManager != null && lastWorldController != null) {
            onSceneLoad(lastGame, lastObjectManager, lastWorldController);
        }
    }
}
