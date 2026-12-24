// 317HD / RLHD Pure-Java Bridge & Shared Shader/Matrix Definitions for 2006Scape Client
// Compiles safely across both Desktop and Android targets with zero platform imports.

public final class HD317Pipeline {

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
        default void onStaticChunkInvalidated(int tileX, int tileZ) {}
    }

    public static volatile HdRendererBackend backend = null;
    public static boolean useStaticScenery = true;
    public static boolean drawingWall = false;
    public static boolean drawingAnimatedObj = false;
    public static int drawingPlane = 0;

    // Runtime 317HD Plugin Configuration
    public static volatile boolean cfgShadowsEnabled = true;
    public static volatile int cfgShadowResolution = 1024;
    public static volatile boolean cfgShadowSoftPcf = true;
    public static volatile boolean cfgDynamicLights = true;
    public static volatile boolean cfgAtmosphericFog = true;
    public static volatile boolean cfgGroundTextures = true;
    public static volatile boolean cfgNormalMapping = true;
    public static volatile boolean cfgWaterShader = true;
    public static volatile float cfgSaturation = 1.0f;
    public static volatile float cfgBrightness = 1.0f;
    public static volatile boolean cfgContrastCurve = true;
    public static volatile boolean cfgFxaaEnabled = true;

    public static boolean isGpuActive() {
        return ClientSettings.HD_317 && backend != null && backend.isGpuReady();
    }

    public static void onSceneLoad(Game game, ObjectManager objectManager, WorldController worldController) {
        HdRendererBackend b = backend;
        if (b != null) {
            b.onSceneLoad(game, objectManager, worldController);
        }
    }

    public static void beginFrame(Game game, int xCam, int yCam, int zCam, int pitch, int yaw) {
        if (!ClientSettings.HD_317) return;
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
        if (!ClientSettings.HD_317) return;
        HdRendererBackend b = backend;
        if (b != null) {
            b.endFrame(dstPixels, width, height);
        }
    }

    public static void onToggle(boolean enabled) {
        HdRendererBackend b = backend;
        if (b != null) {
            b.onToggle(enabled);
        }
    }

    public static void invalidateStaticChunk(int tileX, int tileZ) {
        if (!useStaticScenery || !isGpuActive()) return;
        HdRendererBackend b = backend;
        if (b != null) {
            b.onStaticChunkInvalidated(tileX, tileZ);
        }
    }

    // =========================================================================
    // SHARED GLSL SHADERS (GLSL ES 3.00 / Desktop GLSL 3.30 Core)
    // =========================================================================

    public static final String SHADOW_VERT =
            "#version 300 es\n" +
            "precision highp float;\n" +
            "layout(location = 0) in vec3 aPos;\n" +
            "layout(location = 2) in vec2 aUv;\n" +
            "layout(location = 4) in vec4 aMatAndBary;\n" +
            "uniform mat4 uLightViewProj;\n" +
            "out vec2 vUv;\n" +
            "flat out float vMatId;\n" +
            "void main() {\n" +
            "    vUv = aUv;\n" +
            "    vMatId = aMatAndBary.x;\n" +
            "    gl_Position = uLightViewProj * vec4(aPos, 1.0);\n" +
            "}\n";

    public static final String SHADOW_FRAG =
            "#version 300 es\n" +
            "precision mediump float;\n" +
            "precision mediump sampler2DArray;\n" +
            "in vec2 vUv;\n" +
            "flat in float vMatId;\n" +
            "uniform sampler2DArray uDiffuseArray;\n" +
            "void main() {\n" +
            "    if (vMatId >= 0.0 && vMatId < 49.5) {\n" +
            "        float a = textureLod(uDiffuseArray, vec3(vUv, floor(vMatId + 0.5)), 0.0).a;\n" +
            "        if (a < 0.5) discard;\n" +
            "    }\n" +
            "}\n";

    public static final String SCENE_VERT =
            "#version 300 es\n" +
            "precision highp float;\n" +
            "layout(location = 0) in vec3 aPos;\n" +
            "layout(location = 1) in vec3 aNormal;\n" +
            "layout(location = 2) in vec2 aUv;\n" +
            "layout(location = 3) in vec4 aColor;\n" +
            "layout(location = 4) in vec4 aMatAndBary;\n" +
            "\n" +
            "uniform mat4 uViewProj;\n" +
            "uniform mat4 uLightViewProj;\n" +
            "\n" +
            "out vec3 vWorldPos;\n" +
            "out vec3 vNormal;\n" +
            "out vec2 vUv;\n" +
            "out vec4 vColor;\n" +
            "out vec3 vBary;\n" +
            "out vec4 vLightSpacePos;\n" +
            "flat out vec3 vMatIds;\n" +
            "flat out float vSurfType;\n" +
            "\n" +
            "void main() {\n" +
            "    vWorldPos = aPos;\n" +
            "    vNormal = aNormal;\n" +
            "    vUv = aUv;\n" +
            "    vColor = aColor;\n" +
            "    vMatIds = aMatAndBary.xyz;\n" +
            "    float packedVal = aMatAndBary.w;\n" +
            "    float intPart = floor(packedVal);\n" +
            "    float faceBias = packedVal - intPart;\n" +
            "    float bIdx = mod(intPart, 4.0);\n" +
            "    float planeAndSurf = floor(intPart / 4.0);\n" +
            "    float vPlane = floor(planeAndSurf / 8.0);\n" +
            "    vSurfType = planeAndSurf - vPlane * 8.0;\n" +
            "    if (bIdx < 0.5) vBary = vec3(1.0, 0.0, 0.0);\n" +
            "    else if (bIdx < 1.5) vBary = vec3(0.0, 1.0, 0.0);\n" +
            "    else vBary = vec3(0.0, 0.0, 1.0);\n" +
            "    vLightSpacePos = uLightViewProj * vec4(aPos, 1.0);\n" +
            "    vec4 pos = uViewProj * vec4(aPos, 1.0);\n" +
            "    float worldBias = vPlane * 3.0;\n" +
            "    if (vSurfType > 3.5) {\n" +
            "        worldBias += faceBias * 0.4;\n" +
            "    } else if (vSurfType > 2.5) {\n" +
            "        worldBias += 1.8 + faceBias * 45.0;\n" +
            "    } else if (vSurfType > 0.5 && vSurfType < 1.5) {\n" +
            "        worldBias += 0.5 + faceBias * 1.2;\n" +
            "    }\n" +
            "    pos.z -= (worldBias * 100.0) / max(pos.w, 100.0);\n" +
            "    gl_Position = pos;\n" +
            "}\n";

    public static final String SCENE_FRAG =
            "#version 300 es\n" +
            "precision highp float;\n" +
            "precision highp sampler2DArray;\n" +
            "\n" +
            "in vec3 vWorldPos;\n" +
            "in vec3 vNormal;\n" +
            "in vec2 vUv;\n" +
            "in vec4 vColor;\n" +
            "in vec3 vBary;\n" +
            "in vec4 vLightSpacePos;\n" +
            "flat in vec3 vMatIds;\n" +
            "flat in float vSurfType;\n" +
            "\n" +
            "uniform sampler2DArray uDiffuseArray;\n" +
            "uniform sampler2DArray uNormalArray;\n" +
            "uniform sampler2DShadow uShadowMap;\n" +
            "\n" +
            "uniform vec3 uCameraPos;\n" +
            "uniform vec3 uSunDir;\n" +
            "uniform vec3 uSunColor;\n" +
            "uniform vec3 uAmbientColor;\n" +
            "uniform vec3 uSkyColor;\n" +
            "uniform vec3 uFogColor;\n" +
            "uniform float uFogMin;\n" +
            "uniform float uFogMax;\n" +
            "uniform float uTime;\n" +
            "uniform float uShadowTexelSize;\n" +
            "uniform int uShadowsEnabled;\n" +
            "uniform int uShadowSoftPcf;\n" +
            "uniform int uGroundTextures;\n" +
            "uniform int uNormalMapping;\n" +
            "uniform int uWaterShader;\n" +
            "uniform float uSaturation;\n" +
            "uniform float uBrightness;\n" +
            "uniform int uContrastCurve;\n" +
            "\n" +
            "uniform int uLightCount;\n" +
            "uniform vec4 uLightPosRad[16];\n" +
            "uniform vec4 uLightColorInt[16];\n" +
            "\n" +
            "out vec4 fragColor;\n" +
            "\n" +
            "vec3 perturbTerrainNormal(vec3 N, vec3 tsNormal) {\n" +
            "    vec3 T = normalize(vec3(1.0, 0.0, 0.0) - N * N.x);\n" +
            "    vec3 B = cross(N, T);\n" +
            "    return normalize(T * tsNormal.x + B * tsNormal.y + N * tsNormal.z);\n" +
            "}\n" +
            "\n" +
            "vec3 perturbNormalAnalytical(vec3 N, vec3 tsNormal) {\n" +
            "    vec3 up = abs(N.y) < 0.999 ? vec3(0.0, 1.0, 0.0) : vec3(1.0, 0.0, 0.0);\n" +
            "    vec3 T = normalize(cross(up, N));\n" +
            "    vec3 B = cross(N, T);\n" +
            "    return normalize(T * tsNormal.x + B * tsNormal.y + N * tsNormal.z);\n" +
            "}\n" +
            "\n" +
            "float sampleShadowMap(vec4 lightSpacePos, vec3 geomN) {\n" +
            "    vec3 projCoords = lightSpacePos.xyz / lightSpacePos.w;\n" +
            "    projCoords = projCoords * 0.5 + 0.5;\n" +
            "    if (projCoords.x <= 0.01 || projCoords.x >= 0.99 || projCoords.y <= 0.01 || projCoords.y >= 0.99 || projCoords.z >= 0.999) {\n" +
            "        return 0.0;\n" +
            "    }\n" +
            "    float currentDepth = projCoords.z;\n" +
            "    float cosTheta = max(dot(geomN, uSunDir), 0.0);\n" +
            "    float bias = max(0.0016 * (1.0 - cosTheta), 0.0004);\n" +
            "    float refDepth = currentDepth - bias;\n" +
            "    float shadow;\n" +
            "    if (uShadowSoftPcf == 0) {\n" +
            "        shadow = 1.0 - texture(uShadowMap, vec3(projCoords.xy, refDepth));\n" +
            "    } else {\n" +
            "        float r = uShadowTexelSize * 0.75;\n" +
            "        float lit = texture(uShadowMap, vec3(projCoords.xy + vec2(-r, -r), refDepth));\n" +
            "        lit += texture(uShadowMap, vec3(projCoords.xy + vec2( r, -r), refDepth));\n" +
            "        lit += texture(uShadowMap, vec3(projCoords.xy + vec2(-r,  r), refDepth));\n" +
            "        lit += texture(uShadowMap, vec3(projCoords.xy + vec2( r,  r), refDepth));\n" +
            "        shadow = 1.0 - lit * 0.25;\n" +
            "    }\n" +
            "    vec2 edgeDist = min(projCoords.xy, 1.0 - projCoords.xy);\n" +
            "    float edgeFade = smoothstep(0.01, 0.08, min(edgeDist.x, edgeDist.y));\n" +
            "    return shadow * edgeFade;\n" +
            "}\n" +
            "\n" +
            "void main() {\n" +
            "    vec3 geomN = length(vNormal) > 1e-4 ? normalize(vNormal) : vec3(0.0, -1.0, 0.0);\n" +
            "    vec3 viewVec = uCameraPos - vWorldPos;\n" +
            "    float distToCam = length(viewVec);\n" +
            "    vec3 V = viewVec / max(distToCam, 1e-4);\n" +
            "\n" +
            "    float texLod = clamp(log2(max(distToCam, 550.0) / 720.0), 0.0, 2.2);\n" +
            "\n" +
            "    vec3 baseAlbedo = vColor.rgb;\n" +
            "    float outAlpha = vColor.a;\n" +
            "    vec3 N = geomN;\n" +
            "    float specStrength = 0.10;\n" +
            "    float specGloss = 16.0;\n" +
            "    bool isEmissive = false;\n" +
            "\n" +
            "    if (vSurfType > 1.5 && vSurfType < 2.5) {\n" +
            "        if (uWaterShader != 0) {\n" +
            "            vec2 wUv1 = vWorldPos.xz / 160.0 + vec2(uTime * 0.028, uTime * 0.018);\n" +
            "            vec2 wUv2 = vWorldPos.xz / 120.0 - vec2(uTime * 0.022, -uTime * 0.025);\n" +
            "            vec3 wn1 = textureLod(uNormalArray, vec3(wUv1, 62.0), texLod).rgb * 2.0 - 1.0;\n" +
            "            vec3 wn2 = textureLod(uNormalArray, vec3(wUv2, 63.0), texLod).rgb * 2.0 - 1.0;\n" +
            "            vec3 waveTs = normalize(vec3(wn1.xy + wn2.xy, 1.5));\n" +
            "            N = perturbNormalAnalytical(geomN, normalize(vec3(waveTs.x * 0.36, waveTs.y * 0.36, waveTs.z)));\n" +
            "            float ndv = max(dot(N, V), 0.0);\n" +
            "            float fresnel = 0.04 + 0.96 * pow(1.0 - ndv, 4.0);\n" +
            "            float ripple = 0.5 + 0.5 * sin(vWorldPos.x * 0.024 + uTime * 1.4) * cos(vWorldPos.z * 0.024 - uTime * 1.1);\n" +
            "            float waveMag = length(waveTs.xy);\n" +
            "            float crestFoam = smoothstep(0.32, 0.58, waveMag + ripple * 0.08) * 0.30;\n" +
            "            float caustic = smoothstep(0.45, 0.85, (wn1.x * wn2.y + wn1.y * wn2.x) * 2.0 + 0.5) * 0.14 * (1.0 - fresnel);\n" +
            "            vec3 deepWater = vec3(0.08, 0.21, 0.36);\n" +
            "            vec3 shallowWater = vec3(0.16, 0.42, 0.54);\n" +
            "            vec3 reflDir = reflect(-V, N);\n" +
            "            float sunGlint = pow(max(dot(reflDir, uSunDir), 0.0), 18.0);\n" +
            "            vec3 skyRefl = mix(uSkyColor * 1.05, uSunColor * 1.15, sunGlint * 0.35);\n" +
            "            vec3 waterCol = mix(deepWater, shallowWater, clamp(0.35 + ripple * 0.25, 0.0, 1.0));\n" +
            "            waterCol += uSunColor * caustic;\n" +
            "            waterCol = mix(waterCol, skyRefl, clamp(fresnel * 0.92, 0.0, 0.92));\n" +
            "            baseAlbedo = mix(waterCol, vec3(0.88, 0.94, 0.99), crestFoam);\n" +
            "            specStrength = 0.65;\n" +
            "            specGloss = 148.0;\n" +
            "        } else {\n" +
            "            baseAlbedo = vec3(0.16, 0.32, 0.48);\n" +
            "            specStrength = 0.15;\n" +
            "            specGloss = 32.0;\n" +
            "        }\n" +
            "    } else if (vSurfType < 0.5) {\n" +
            "        if (uGroundTextures != 0) {\n" +
            "            float mA = floor(vMatIds.x + 0.5);\n" +
            "            float mB = floor(vMatIds.y + 0.5);\n" +
            "            float mC = floor(vMatIds.z + 0.5);\n" +
            "            vec4 dSample;\n" +
            "            vec4 nSample;\n" +
            "            if (abs(mA - mB) < 0.1 && abs(mB - mC) < 0.1) {\n" +
            "                dSample = textureLod(uDiffuseArray, vec3(vUv, max(0.0, mA)), texLod);\n" +
            "                nSample = (uNormalMapping != 0) ? textureLod(uNormalArray, vec3(vUv, max(0.0, mA)), texLod) : vec4(0.5, 0.5, 1.0, 0.0);\n" +
            "            } else {\n" +
            "                vec4 dA = textureLod(uDiffuseArray, vec3(vUv, max(0.0, mA)), texLod);\n" +
            "                vec4 dB = textureLod(uDiffuseArray, vec3(vUv, max(0.0, mB)), texLod);\n" +
            "                vec4 dC = textureLod(uDiffuseArray, vec3(vUv, max(0.0, mC)), texLod);\n" +
            "\n" +
            "                float hA = dA.a * 0.90 + vBary.x;\n" +
            "                float hB = dB.a * 0.90 + vBary.y;\n" +
            "                float hC = dC.a * 0.90 + vBary.z;\n" +
            "                float maxH = max(hA, max(hB, hC)) - 0.20;\n" +
            "                vec3 w = max(vec3(hA, hB, hC) - maxH, 0.0001);\n" +
            "                w /= (w.x + w.y + w.z);\n" +
            "                dSample = dA * w.x + dB * w.y + dC * w.z;\n" +
            "                if (uNormalMapping != 0) {\n" +
            "                    vec4 nA = textureLod(uNormalArray, vec3(vUv, max(0.0, mA)), texLod);\n" +
            "                    vec4 nB = textureLod(uNormalArray, vec3(vUv, max(0.0, mB)), texLod);\n" +
            "                    vec4 nC = textureLod(uNormalArray, vec3(vUv, max(0.0, mC)), texLod);\n" +
            "                    nSample = nA * w.x + nB * w.y + nC * w.z;\n" +
            "                } else {\n" +
            "                    nSample = vec4(0.5, 0.5, 1.0, 0.0);\n" +
            "                }\n" +
            "            }\n" +
            "\n" +
            "            baseAlbedo = vColor.rgb * dSample.rgb;\n" +
            "            if (uNormalMapping != 0) {\n" +
            "                vec3 tsN = normalize(nSample.rgb * 2.0 - 1.0);\n" +
            "                float dominantMat = (vBary.x > vBary.y && vBary.x > vBary.z) ? mA : (vBary.y > vBary.z ? mB : mC);\n" +
            "                if (dominantMat >= 53.0 && dominantMat <= 57.5) {\n" +
            "                    specStrength = 0.08 * nSample.a;\n" +
            "                    specGloss = 18.0;\n" +
            "                    N = perturbTerrainNormal(geomN, normalize(vec3(tsN.xy * 0.40, tsN.z)));\n" +
            "                } else {\n" +
            "                    specStrength = 0.02 * nSample.a;\n" +
            "                    specGloss = 10.0;\n" +
            "                    N = perturbTerrainNormal(geomN, normalize(vec3(tsN.xy * 0.25, tsN.z)));\n" +
            "                }\n" +
            "            }\n" +
            "        }\n" +
            "    } else {\n" +
            "        float mId = floor(vMatIds.x + 0.5);\n" +
            "        if (mId >= 0.0) {\n" +
            "            vec2 modelUv = vUv;\n" +
            "            bool isWaterDroplet = (mId == 24.0 || mId == 17.0);\n" +
            "            bool isScrollingTex = (isWaterDroplet || mId == 40.0 || mId == 34.0);\n" +
            "            if (isScrollingTex) {\n" +
            "                modelUv.y -= uTime * 0.48;\n" +
            "            }\n" +
            "            float modelLod = isScrollingTex ? 0.0 : texLod;\n" +
            "            vec4 dSample = textureLod(uDiffuseArray, vec3(modelUv, mId), modelLod);\n" +
            "            if (isWaterDroplet) {\n" +
            "                if (dSample.a < 0.25) discard;\n" +
            "                baseAlbedo = dSample.rgb;\n" +
            "                outAlpha = clamp(dSample.a * 0.85, 0.0, 0.85) * vColor.a;\n" +
            "            } else {\n" +
            "                if (mId < 49.5 && dSample.a < 0.5) discard;\n" +
            "                baseAlbedo = dSample.rgb * vColor.rgb;\n" +
            "            }\n" +
            "            if (uNormalMapping != 0) {\n" +
            "                vec4 nSample = textureLod(uNormalArray, vec3(modelUv, mId), modelLod);\n" +
            "                vec3 tsN = normalize(nSample.rgb * 2.0 - 1.0);\n" +
            "                N = perturbNormalAnalytical(geomN, tsN);\n" +
            "                specStrength = isWaterDroplet ? 0.45 : (0.12 * nSample.a);\n" +
            "                specGloss = isWaterDroplet ? 48.0 : 18.0;\n" +
            "            }\n" +
            "            isEmissive = (mId == 31.0 || mId == 40.0);\n" +
            "        }\n" +
            "    }\n" +
            "\n" +
            "    float wrapDiff = max(0.0, (dot(N, uSunDir) + 0.18) / 1.18);\n" +
            "    float shadow = (uShadowsEnabled != 0 && !isEmissive && wrapDiff > 0.001) ? sampleShadowMap(vLightSpacePos, geomN) : 0.0;\n" +
            "    float sunVis = 1.0 - shadow * 0.65;\n" +
            "\n" +
            "    vec3 skyBounce = mix(uAmbientColor, uSkyColor * 0.85, 0.18);\n" +
            "    vec3 ambient = mix(uAmbientColor * 0.54, skyBounce * 0.78, clamp(0.5 + 0.5 * (-N.y), 0.0, 1.0));\n" +
            "    vec3 direct = uSunColor * wrapDiff * 0.64 * sunVis;\n" +
            "\n" +
            "    vec3 H = normalize(uSunDir + V);\n" +
            "    float spec = pow(max(dot(N, H), 0.0), specGloss) * specStrength * sunVis;\n" +
            "    vec3 specColor = uSunColor * spec;\n" +
            "\n" +
            "    vec3 pointLightSum = vec3(0.0);\n" +
            "    for (int i = 0; i < uLightCount; ++i) {\n" +
            "        vec3 lVec = uLightPosRad[i].xyz - vWorldPos;\n" +
            "        float rad = uLightPosRad[i].w;\n" +
            "        float d2 = dot(lVec, lVec);\n" +
            "        if (d2 < rad * rad) {\n" +
            "            float d = sqrt(d2);\n" +
            "            float atten = 1.0 - (d / rad);\n" +
            "            atten = atten * atten;\n" +
            "            vec3 L = lVec / max(d, 1.0);\n" +
            "            float pDiff = max(dot(N, L), 0.25);\n" +
            "            pointLightSum += uLightColorInt[i].rgb * (uLightColorInt[i].w * atten * pDiff);\n" +
            "        }\n" +
            "    }\n" +
            "\n" +
            "    vec3 litColor = isEmissive ? (baseAlbedo * 1.35) : (baseAlbedo * (ambient + direct + pointLightSum) + specColor);\n" +
            "\n" +
            "    if (distToCam > uFogMin) {\n" +
            "        float fogT = clamp((distToCam - uFogMin) / max(1.0, uFogMax - uFogMin), 0.0, 1.0);\n" +
            "        fogT = fogT * fogT * (3.0 - 2.0 * fogT);\n" +
            "        float sunScatter = pow(max(dot(-V, uSunDir), 0.0), 6.0);\n" +
            "        float skyBrightness = clamp(dot(uFogColor, vec3(0.333)) * 2.0, 0.0, 1.0);\n" +
            "        vec3 horizonFog = mix(uFogColor, uSunColor * 1.05, sunScatter * 0.24 * skyBrightness);\n" +
            "        litColor = mix(litColor, horizonFog, fogT);\n" +
            "    }\n" +
            "\n" +
            "    litColor *= uBrightness;\n" +
            "    float luma = dot(litColor, vec3(0.299, 0.587, 0.114));\n" +
            "    litColor = mix(vec3(luma), litColor, uSaturation);\n" +
            "\n" +
            "    fragColor = vec4(clamp(litColor, 0.0, 1.0), outAlpha);\n" +
            "}\n";

    public static final String SCENE_FRAG_DIRECT = SCENE_FRAG.replace(
            "    fragColor = vec4(clamp(litColor, 0.0, 1.0), outAlpha);\n",
            "    vec3 col = clamp(litColor, 0.0, 1.0);\n" +
            "    if (uContrastCurve != 0) {\n" +
            "        col = mix(col, col * col * (3.0 - 2.0 * col), 0.12);\n" +
            "    }\n" +
            "    fragColor = vec4(col.b, col.g, col.r, outAlpha);\n"
    );

    public static final String POST_VERT =
            "#version 300 es\n" +
            "precision highp float;\n" +
            "layout(location = 0) in vec2 aQuadPos;\n" +
            "out vec2 vUv;\n" +
            "void main() {\n" +
            "    vUv = vec2(aQuadPos.x * 0.5 + 0.5, 0.5 - aQuadPos.y * 0.5);\n" +
            "    gl_Position = vec4(aQuadPos, 0.0, 1.0);\n" +
            "}\n";

    public static final String POST_FRAG =
            "#version 300 es\n" +
            "precision mediump float;\n" +
            "in vec2 vUv;\n" +
            "uniform sampler2D uSceneTex;\n" +
            "uniform vec2 uTexelSize;\n" +
            "uniform int uFxaaEnabled;\n" +
            "out vec4 fragColor;\n" +
            "void main() {\n" +
            "    vec4 scene = texture(uSceneTex, vUv);\n" +
            "    vec3 col = scene.rgb;\n" +
            "    if (uFxaaEnabled != 0 && scene.a >= 0.01) {\n" +
            "        vec3 nw = texture(uSceneTex, vUv + vec2(-1.0, -1.0) * uTexelSize).rgb;\n" +
            "        vec3 ne = texture(uSceneTex, vUv + vec2( 1.0, -1.0) * uTexelSize).rgb;\n" +
            "        vec3 sw = texture(uSceneTex, vUv + vec2(-1.0,  1.0) * uTexelSize).rgb;\n" +
            "        vec3 se = texture(uSceneTex, vUv + vec2( 1.0,  1.0) * uTexelSize).rgb;\n" +
            "        vec3 lumaW = vec3(0.299, 0.587, 0.114);\n" +
            "        float lNw = dot(nw, lumaW), lNe = dot(ne, lumaW);\n" +
            "        float lSw = dot(sw, lumaW), lSe = dot(se, lumaW);\n" +
            "        float lM  = dot(col, lumaW);\n" +
            "        float lMin = min(lM, min(min(lNw, lNe), min(lSw, lSe)));\n" +
            "        float lMax = max(lM, max(max(lNw, lNe), max(lSw, lSe)));\n" +
            "        if ((lMax - lMin) > max(0.05, lMax * 0.125)) {\n" +
            "            vec2 dir = vec2(-((lNw + lNe) - (lSw + lSe)), (lNw + lSw) - (lNe + lSe));\n" +
            "            float dirReduce = max((lNw + lNe + lSw + lSe) * 0.03125, 0.0078125);\n" +
            "            float rcpDirMin = 1.0 / (min(abs(dir.x), abs(dir.y)) + dirReduce);\n" +
            "            dir = clamp(dir * rcpDirMin, -4.0, 4.0) * uTexelSize;\n" +
            "            vec3 aa = 0.5 * (texture(uSceneTex, vUv + dir * 0.33).rgb + texture(uSceneTex, vUv - dir * 0.33).rgb);\n" +
            "            col = mix(col, aa, 0.65);\n" +
            "        }\n" +
            "    }\n" +
            "    if (scene.a < 0.01) {\n" +
            "        float skyT = clamp((vUv.y - 0.25) * 1.35, 0.0, 1.0);\n" +
            "        col = mix(col, col * vec3(0.52, 0.72, 0.95), skyT);\n" +
            "    }\n" +
            "    vec3 b1 = texture(uSceneTex, vUv + vec2(-2.5, -2.5) * uTexelSize).rgb;\n" +
            "    vec3 b2 = texture(uSceneTex, vUv + vec2( 2.5, -2.5) * uTexelSize).rgb;\n" +
            "    vec3 b3 = texture(uSceneTex, vUv + vec2(-2.5,  2.5) * uTexelSize).rgb;\n" +
            "    vec3 b4 = texture(uSceneTex, vUv + vec2( 2.5,  2.5) * uTexelSize).rgb;\n" +
            "    vec3 avg = (b1 + b2 + b3 + b4) * 0.25;\n" +
            "    vec3 bloom = max(avg - 0.88, 0.0) * 0.42;\n" +
            "    col = clamp(col + bloom, 0.0, 1.0);\n" +
            "    col = mix(col, col * col * (3.0 - 2.0 * col), 0.12);\n" +
            "    fragColor = vec4(col.b, col.g, col.r, 1.0);\n" +
            "}\n";

    /**
     * Converts a "#version 300 es" shader string to "#version 330 core" for desktop OpenGL 3.3 Core Profile.
     */
    public static String adaptGlslForDesktop330(String src) {
        return src.replace("#version 300 es\n", "#version 330 core\n")
                  .replace("precision highp float;\n", "")
                  .replace("precision mediump float;\n", "")
                  .replace("precision highp sampler2DArray;\n", "")
                  .replace("precision mediump sampler2DArray;\n", "");
    }

    // =========================================================================
    // PURE-JAVA 4x4 MATRIX UTILITIES (replaces android.opengl.Matrix)
    // =========================================================================

    public static void setLookAtM(float[] rm, int rmOffset,
                                  float eyeX, float eyeY, float eyeZ,
                                  float centerX, float centerY, float centerZ,
                                  float upX, float upY, float upZ) {
        float fx = centerX - eyeX;
        float fy = centerY - eyeY;
        float fz = centerZ - eyeZ;
        float rlf = 1.0f / (float) Math.sqrt(fx * fx + fy * fy + fz * fz);
        fx *= rlf;
        fy *= rlf;
        fz *= rlf;

        float sx = fy * upZ - fz * upY;
        float sy = fz * upX - fx * upZ;
        float sz = fx * upY - fy * upX;
        float rls = 1.0f / (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
        sx *= rls;
        sy *= rls;
        sz *= rls;

        float ux = sy * fz - sz * fy;
        float uy = sz * fx - sx * fz;
        float uz = sx * fy - sy * fx;

        rm[rmOffset]      = sx;
        rm[rmOffset + 1]  = ux;
        rm[rmOffset + 2]  = -fx;
        rm[rmOffset + 3]  = 0.0f;

        rm[rmOffset + 4]  = sy;
        rm[rmOffset + 5]  = uy;
        rm[rmOffset + 6]  = -fy;
        rm[rmOffset + 7]  = 0.0f;

        rm[rmOffset + 8]  = sz;
        rm[rmOffset + 9]  = uz;
        rm[rmOffset + 10] = -fz;
        rm[rmOffset + 11] = 0.0f;

        rm[rmOffset + 12] = -(sx * eyeX + sy * eyeY + sz * eyeZ);
        rm[rmOffset + 13] = -(ux * eyeX + uy * eyeY + uz * eyeZ);
        rm[rmOffset + 14] = (fx * eyeX + fy * eyeY + fz * eyeZ);
        rm[rmOffset + 15] = 1.0f;
    }

    public static void orthoM(float[] m, int mOffset,
                              float left, float right, float bottom, float top,
                              float near, float far) {
        float r_width  = 1.0f / (right - left);
        float r_height = 1.0f / (top - bottom);
        float r_depth  = 1.0f / (far - near);
        float x =  2.0f * r_width;
        float y =  2.0f * r_height;
        float z = -2.0f * r_depth;
        float tx = -(right + left) * r_width;
        float ty = -(top + bottom) * r_height;
        float tz = -(far + near) * r_depth;

        m[mOffset]      = x;
        m[mOffset + 5]  = y;
        m[mOffset + 10] = z;
        m[mOffset + 12] = tx;
        m[mOffset + 13] = ty;
        m[mOffset + 14] = tz;
        m[mOffset + 15] = 1.0f;
        m[mOffset + 1]  = 0.0f;
        m[mOffset + 2]  = 0.0f;
        m[mOffset + 3]  = 0.0f;
        m[mOffset + 4]  = 0.0f;
        m[mOffset + 6]  = 0.0f;
        m[mOffset + 7]  = 0.0f;
        m[mOffset + 8]  = 0.0f;
        m[mOffset + 9]  = 0.0f;
        m[mOffset + 11] = 0.0f;
    }

    public static void multiplyMM(float[] result, int resultOffset,
                                  float[] lhs, int lhsOffset,
                                  float[] rhs, int rhsOffset) {
        for (int i = 0; i < 4; i++) {
            final float rhs_i0 = rhs[rhsOffset + (i << 2)];
            float ri0 = lhs[lhsOffset] * rhs_i0;
            float ri1 = lhs[lhsOffset + 1] * rhs_i0;
            float ri2 = lhs[lhsOffset + 2] * rhs_i0;
            float ri3 = lhs[lhsOffset + 3] * rhs_i0;
            for (int j = 1; j < 4; j++) {
                final float rhs_ij = rhs[rhsOffset + (i << 2) + j];
                final int lhsCol = lhsOffset + (j << 2);
                ri0 += lhs[lhsCol] * rhs_ij;
                ri1 += lhs[lhsCol + 1] * rhs_ij;
                ri2 += lhs[lhsCol + 2] * rhs_ij;
                ri3 += lhs[lhsCol + 3] * rhs_ij;
            }
            result[resultOffset + (i << 2)]     = ri0;
            result[resultOffset + (i << 2) + 1] = ri1;
            result[resultOffset + (i << 2) + 2] = ri2;
            result[resultOffset + (i << 2) + 3] = ri3;
        }
    }

    /**
     * Checks whether a static scenery chunk is within the fog radius and camera XZ forward cone.
     * Steep top-down camera angles skip behind-camera culling so chunks below the camera remain visible.
     */
    public static boolean isChunkInFrustum(float centerX, float centerZ,
                                           float camX, float camZ,
                                           int camPitch, int camYaw,
                                           float fogMax, float chunkRadius) {
        float dx = centerX - camX;
        float dz = centerZ - camZ;
        float distSq = dx * dx + dz * dz;
        float maxDist = fogMax + chunkRadius;
        if (distSq > maxDist * maxDist) {
            return false;
        }
        double pitchRad = (camPitch & 2047) * (2.0 * Math.PI / 2048.0);
        float cosPitch = (float) Math.cos(pitchRad);
        if (cosPitch > 0.35f && distSq > chunkRadius * chunkRadius) {
            double yawRad = (camYaw & 2047) * (2.0 * Math.PI / 2048.0);
            float fwdX = (float) -Math.sin(yawRad);
            float fwdZ = (float) Math.cos(yawRad);
            float forwardDot = dx * fwdX + dz * fwdZ;
            if (forwardDot < -chunkRadius * 1.25f) {
                return false;
            }
        }
        return true;
    }

    /**
     * Computes the camera view-projection matrix and directional sun orthographic light matrix.
     * Set {@code flipYProj} true when screen Y=0 maps to NDC +1 (Desktop/Web), or false when Y=0 maps to NDC -1 (Android).
     */
    public static void computeCameraAndLightMatrices(
            int width, int height,
            int camX, int camY, int camZ,
            int camPitch, int camYaw,
            float texCenterX, float texCenterY,
            float fogMax, int gameZoom,
            float[] sunDir, boolean flipYProj,
            float[] outViewProj, float[] outLightView,
            float[] outLightProj, float[] outLightViewProj) {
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

        float fov = 512.0f;
        float sx = (2.0f * fov) / width;
        float ox = (2.0f * texCenterX / width) - 1.0f;
        float sy = flipYProj ? (-2.0f * fov) / height : (2.0f * fov) / height;
        float oy = flipYProj ? (1.0f - (2.0f * texCenterY / height)) : ((2.0f * texCenterY / height) - 1.0f);

        float near = 50.0f;
        float far = Math.max(5400.0f, fogMax + 600.0f);
        float sz = (far + near) / (far - near);
        float oz = -(2.0f * far * near) / (far - near);

        outViewProj[0]  = sx * r0x + ox * r2x;
        outViewProj[4]  = sx * r0y + ox * r2y;
        outViewProj[8]  = sx * r0z + ox * r2z;
        outViewProj[12] = sx * tx  + ox * tz;

        outViewProj[1]  = sy * r1x + oy * r2x;
        outViewProj[5]  = sy * r1y + oy * r2y;
        outViewProj[9]  = sy * r1z + oy * r2z;
        outViewProj[13] = sy * ty  + oy * tz;

        outViewProj[2]  = sz * r2x;
        outViewProj[6]  = sz * r2y;
        outViewProj[10] = sz * r2z;
        outViewProj[14] = sz * tz + oz;

        outViewProj[3]  = r2x;
        outViewProj[7]  = r2y;
        outViewProj[11] = r2z;
        outViewProj[15] = tz;

        float focusDist = 800.0f + Math.max(0, gameZoom) * 140.0f;
        float centerX = (float) Math.floor((camX + r2x * focusDist) / 16.0f) * 16.0f;
        float centerY = (float) Math.floor((camY + r2y * focusDist) / 16.0f) * 16.0f;
        float centerZ = (float) Math.floor((camZ + r2z * focusDist) / 16.0f) * 16.0f;

        float eyeX = centerX + sunDir[0] * 3600.0f;
        float eyeY = centerY + sunDir[1] * 3600.0f;
        float eyeZ = centerZ + sunDir[2] * 3600.0f;

        setLookAtM(outLightView, 0, eyeX, eyeY, eyeZ, centerX, centerY, centerZ, 0.0f, -1.0f, 0.0f);
        float orthoHalf = 2600.0f + Math.max(0, gameZoom) * 180.0f;
        orthoM(outLightProj, 0, -orthoHalf, orthoHalf, -orthoHalf, orthoHalf, 100.0f, 7200.0f);
        multiplyMM(outLightViewProj, 0, outLightProj, 0, outLightView, 0);
    }

    /**
     * Selects up to {@code maxActive} dynamic scene point lights within 3200 units of the camera
     * and applies a subtle time-based flicker to their intensity.
     */
    public static int selectActiveLights(
            HdProceduralGenerator procGen,
            int camX, int camZ,
            long elapsedMs, int maxActive,
            float[] outPosRad, float[] outColorInt) {
        if (!cfgDynamicLights || procGen == null) return 0;
        int total = procGen.sceneLightCount;
        if (total <= 0) return 0;

        float flicker = 0.94f + 0.06f * (float) Math.sin(elapsedMs * 0.001 * 9.0);
        int count = 0;
        for (int i = 0; i < total && count < maxActive; i++) {
            int src = i * 4;
            float lx = procGen.sceneLightPosRad[src];
            float ly = procGen.sceneLightPosRad[src + 1];
            float lz = procGen.sceneLightPosRad[src + 2];
            float dx = lx - camX;
            float dz = lz - camZ;
            if (dx * dx + dz * dz < 3200.0f * 3200.0f) {
                int dst = count * 4;
                outPosRad[dst]     = lx;
                outPosRad[dst + 1] = ly;
                outPosRad[dst + 2] = lz;
                outPosRad[dst + 3] = procGen.sceneLightPosRad[src + 3];

                outColorInt[dst]     = procGen.sceneLightColorInt[src];
                outColorInt[dst + 1] = procGen.sceneLightColorInt[src + 1];
                outColorInt[dst + 2] = procGen.sceneLightColorInt[src + 2];
                outColorInt[dst + 3] = procGen.sceneLightColorInt[src + 3] * flicker;
                count++;
            }
        }
        return count;
    }

    /**
     * Computes dynamic fog bounds ({@code outFogMinMax[0] = fogMin}, {@code outFogMinMax[1] = fogMax})
     * and biome sun/ambient/fog/sky RGB colors for the player's current world coordinates.
     */
    public static void computeEnvironmentProfile(
            int camX, int camZ,
            float playerX, float playerZ, boolean hasPlayer,
            int worldX, int worldY,
            int drawDistance, int gameZoom,
            float[] outFogMinMax,
            float[] outSunColor, float[] outAmbientColor,
            float[] outFogColor, float[] outSkyColor) {
        float pX = hasPlayer ? playerX : 52.0f * 128.0f;
        float pZ = hasPlayer ? playerZ : 52.0f * 128.0f;
        float camDistToPlayer = (float) Math.hypot(camX - pX, camZ - pZ);

        float baseDist = drawDistance * 144.0f;
        float fogMax = Math.max(4800.0f, baseDist + camDistToPlayer + Math.max(0, gameZoom) * 200.0f);
        float fogMin = fogMax * 0.75f;

        if (worldY >= 6000) {
            if ((worldX >= 2360 && worldX <= 2500 && worldY >= 5000 && worldY <= 5200)
                    || (worldX >= 2800 && worldX <= 2900 && worldY >= 9500)) {
                setEnvColors(outSunColor, outAmbientColor, outFogColor, outSkyColor,
                        1.10f, 0.55f, 0.28f, 0.52f, 0.24f, 0.16f, 0.34f, 0.12f, 0.06f);
                fogMin = fogMax * 0.55f;
            } else {
                setEnvColors(outSunColor, outAmbientColor, outFogColor, outSkyColor,
                        0.75f, 0.74f, 0.72f, 0.38f, 0.42f, 0.50f, 0.10f, 0.12f, 0.16f);
                fogMin = fogMax * 0.60f;
            }
        } else if (worldY >= 3520 && worldY <= 4000) {
            setEnvColors(outSunColor, outAmbientColor, outFogColor, outSkyColor,
                    0.82f, 0.74f, 0.68f, 0.44f, 0.40f, 0.42f, 0.25f, 0.20f, 0.20f);
        } else if (worldX >= 3400 && worldX <= 3600 && worldY >= 3150 && worldY <= 3550) {
            setEnvColors(outSunColor, outAmbientColor, outFogColor, outSkyColor,
                    0.78f, 0.84f, 0.72f, 0.38f, 0.48f, 0.42f, 0.22f, 0.28f, 0.23f);
        } else {
            setEnvColors(outSunColor, outAmbientColor, outFogColor, outSkyColor,
                    1.12f, 1.01f, 0.86f, 0.48f, 0.57f, 0.70f, 0.66f, 0.79f, 0.92f);
        }
        outFogMinMax[0] = fogMin;
        outFogMinMax[1] = fogMax;
    }

    private static void setEnvColors(
            float[] sunColor, float[] ambientColor, float[] fogColor, float[] skyColor,
            float sr, float sg, float sb, float ar, float ag, float ab, float fr, float fg, float fb) {
        sunColor[0] = sr; sunColor[1] = sg; sunColor[2] = sb;
        ambientColor[0] = ar; ambientColor[1] = ag; ambientColor[2] = ab;
        fogColor[0] = fr; fogColor[1] = fg; fogColor[2] = fb;
        skyColor[0] = fr; skyColor[1] = fg; skyColor[2] = fb;
    }
}
