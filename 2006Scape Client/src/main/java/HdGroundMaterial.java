/**
 * 317HD / RLHD GroundMaterial system.
 * Maps 317 Floor IDs (underlays & overlays) and HSL colors to multi-material groups,
 * picking deterministic per-vertex materials via spatial hashing so adjacent tiles blend seamlessly.
 */
public enum HdGroundMaterial {

    NONE(HdMaterial.NONE),
    OVERWORLD_GRASS(HdMaterial.HD_GRASS_1, HdMaterial.HD_GRASS_2, HdMaterial.HD_GRASS_3),
    COBBLESTONE_PATH(HdMaterial.HD_COBBLESTONE_1, HdMaterial.HD_COBBLESTONE_2, HdMaterial.HD_GRAVEL),
    GRAVEL_PATH(HdMaterial.HD_GRAVEL),
    STONE_PAVERS(HdMaterial.HD_STONE_PAVERS_1, HdMaterial.HD_STONE_PAVERS_2),
    VARIED_DIRT(HdMaterial.HD_DIRT_1, HdMaterial.HD_DIRT_2),
    SAND_DUNES(HdMaterial.HD_SAND_1),
    SNOW(HdMaterial.HD_SAND_1),
    WOOD_FLOOR(HdMaterial.HD_WOOD_FLOOR);

    private final int[] materials;

    HdGroundMaterial(int... materials) {
        this.materials = materials;
    }

    /**
     * Deterministically selects a material layer for a specific world vertex (plane, worldTileX, worldTileZ).
     * Mirrors 317HD's ProceduralGenerator vertex hash so shared vertices across adjacent tiles always match.
     */
    public int getMaterialForVertex(int plane, int worldTileX, int worldTileZ) {
        if (materials == null || materials.length == 0) {
            return HdMaterial.NONE;
        }
        if (materials.length == 1) {
            return materials[0];
        }
        long seed = (long) (plane + 1) * 73856093L
                ^ (long) worldTileX * 19349663L
                ^ (long) worldTileZ * 83492791L;
        seed = (seed ^ (seed >>> 30)) * 0xbf58476d1ce4e5b9L;
        seed = (seed ^ (seed >>> 27)) * 0x94d049bb133111ebL;
        seed = seed ^ (seed >>> 31);
        int idx = (int) (Math.abs(seed) % materials.length);
        return materials[idx];
    }

    public static HdGroundMaterial resolve(int floorId, int hsl, boolean isOverlay) {
        return resolve(0, floorId, hsl, isOverlay);
    }

    private static boolean isSnowActive() {
        if (ClientSettings.SNOW_FLOOR_FORCE_ENABLED) return true;
        if (!ClientSettings.SNOW_FLOOR_ENABLED) return false;
        try {
            java.util.Calendar date = new java.util.GregorianCalendar();
            return (date.get(java.util.Calendar.MONTH) + 1) == Integer.parseInt(ClientSettings.SNOW_MONTH.substring(1));
        } catch (Exception e) {
            return false;
        }
    }

    public static HdGroundMaterial resolve(int plane, int floorId, int hsl, boolean isOverlay) {
        if (floorId > 0 && Flo.cache != null && floorId - 1 < Flo.cache.length) {
            Flo flo = Flo.cache[floorId - 1];
            if (flo != null) {
                if (flo.anInt391 >= 0) {
                    return NONE;
                }
                int rgb = flo.anInt390;
                if (rgb == 0xFF00FF) {
                    return NONE;
                }
                if (plane == 0 && rgb == 0xffffff && isSnowActive()) {
                    return SNOW;
                }
            }
        }

        int hue = (hsl >> 10) & 0x3F;
        int sat = (hsl >> 7) & 0x07;
        int lum = hsl & 0x7F;

        if (plane >= 1 && !isOverlay) {
            if (sat <= 2) {
                if (lum >= 90) return STONE_PAVERS;
                return COBBLESTONE_PATH;
            }
            return COBBLESTONE_PATH;
        }

        if (!isOverlay) {
            if (sat <= 2) {
                if (lum >= 90) {
                    return (plane == 0 && isSnowActive()) ? SNOW : STONE_PAVERS;
                }
                return VARIED_DIRT;
            }
            if (hue >= 7 && hue <= 38) {
                return OVERWORLD_GRASS;
            }
            if (hue >= 5 && hue <= 14 && lum >= 64 && sat >= 2) {
                return SAND_DUNES;
            }
            if (hue >= 2 && hue <= 6 && sat >= 2) {
                return VARIED_DIRT;
            }
            return OVERWORLD_GRASS;
        }

        if (hue >= 7 && hue <= 38 && sat >= 2) {
            return OVERWORLD_GRASS;
        }

        if (sat <= 2) {
            if (lum >= 90) {
                return (plane == 0 && isSnowActive()) ? SNOW : STONE_PAVERS;
            }
            return COBBLESTONE_PATH;
        }

        if (hue >= 5 && hue <= 14 && lum >= 64 && sat >= 2) {
            return SAND_DUNES;
        }

        if (hue >= 2 && hue <= 6 && sat >= 2) {
            return VARIED_DIRT;
        }

        return COBBLESTONE_PATH;
    }
}
