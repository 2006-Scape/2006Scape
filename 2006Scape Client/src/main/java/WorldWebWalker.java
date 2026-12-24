import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Lightweight F2P overworld road/bridge graph for long-distance smart walking.
 * Connects major towns, bridges, banks, and crossroads without crossing locked/paid gates.
 */
public final class WorldWebWalker {

    private WorldWebWalker() {
    }

    public static final int[][] NODES = {
            // Draynor & Port Sarim & Rimmington (0-7)
            {3092, 3243}, // 0: Draynor Bank
            {3080, 3250}, // 1: Draynor Market
            {3108, 3295}, // 2: Draynor Crossroads
            {3145, 3265}, // 3: Draynor-Lumbridge Road
            {3065, 3275}, // 4: Draynor West Road
            {3045, 3255}, // 5: Port Sarim North
            {3028, 3217}, // 6: Port Sarim Docks
            {3005, 3215}, // 7: Port Sarim West

            // Rimmington & Falador (8-17)
            {2965, 3225}, // 8: Rimmington North
            {2957, 3214}, // 9: Rimmington Center
            {3007, 3275}, // 10: Port Sarim-Falador Road
            {3007, 3315}, // 11: Falador South Crossroads
            {3007, 3328}, // 12: Falador South Gate
            {3013, 3355}, // 13: Falador East Bank
            {2965, 3380}, // 14: Falador Square
            {2946, 3368}, // 15: Falador West Bank
            {2965, 3405}, // 16: Falador North Gate
            {2925, 3380}, // 17: Falador West Gate

            // Taverley & Barbarian Village & Edgeville (18-24)
            {2905, 3420}, // 18: Taverley Road
            {2895, 3440}, // 19: Taverley Center
            {3010, 3420}, // 20: Falador-Barbarian Road
            {3085, 3355}, // 21: Draynor-Barbarian Road
            {3080, 3420}, // 22: Barbarian Village
            {3088, 3465}, // 23: Edgeville South
            {3094, 3492}, // 24: Edgeville Bank

            // Lumbridge (25-36)
            {3185, 3245}, // 25: Lumbridge West Road
            {3195, 3275}, // 26: Lumbridge Farm South
            {3205, 3295}, // 27: Lumbridge Wheat North
            {3222, 3218}, // 28: Lumbridge Castle
            {3218, 3238}, // 29: Lumbridge North Gate
            {3224, 3262}, // 30: Lumbridge Mid-West Road
            {3238, 3288}, // 31: Lumbridge Chicken Coop Outside
            {3229, 3226}, // 32: Lumbridge Bridge West
            {3236, 3226}, // 33: Lumbridge Bridge East
            {3250, 3255}, // 34: Lumbridge Cow Pasture South
            {3250, 3267}, // 35: Lumbridge Cow Pasture Gate
            {3218, 3190}, // 36: Lumbridge Swamp Road

            // Al-Kharid via free northern pass (37-42)
            {3240, 3305}, // 37: North of Lumbridge Coop
            {3288, 3302}, // 38: Al-Kharid North Pass
            {3302, 3275}, // 39: Al-Kharid North Entrance
            {3300, 3240}, // 40: Al-Kharid Mine Road
            {3293, 3200}, // 41: Al-Kharid East Road
            {3270, 3167}, // 42: Al-Kharid Bank

            // Varrock (43-52)
            {3100, 3420}, // 43: Barbarian Bridge
            {3145, 3420}, // 44: Varrock West Road
            {3170, 3428}, // 45: Varrock West Gate
            {3185, 3436}, // 46: Varrock West Bank
            {3212, 3428}, // 47: Varrock Square
            {3212, 3380}, // 48: Varrock South Gate
            {3235, 3335}, // 49: Varrock South Road
            {3253, 3420}, // 50: Varrock East Bank
            {3273, 3428}, // 51: Varrock East Gate
            {3285, 3370}, // 52: Varrock South-East Mine
            {3254, 3322}, // 53: North of Cow Pasture / Fenced Field (east of River Lum)
            {3292, 3335}, // 54: Al-Kharid - Varrock SE Mine Road
            {3115, 3482}, // 55: Edgeville River East Bank
            {3162, 3470}, // 56: Varrock NW / North of City Wall
            {3155, 3295}, // 57: Fred's Farm / Windmill Road
            {3145, 3215}, // 58: Draynor - Lumbridge Swamp Road
            {3277, 3328}, // 59: Al-Kharid North-East Pass (above fenced field)
            {3186, 3496}, // 60: Varrock Palace NW
            {3215, 3508}, // 61: Varrock Palace North
            {3244, 3503}, // 62: Varrock Palace NE
            {3243, 3473}, // 63: Varrock East North Road
            {3246, 3443}  // 64: Varrock East Bank North Road
    };

    public static final int[][] EDGES = {
            // Draynor / Port Sarim / Rimmington
            {0, 1}, {0, 2}, {0, 3}, {0, 58}, {58, 36}, {1, 4}, {2, 3}, {2, 4}, {2, 57}, {57, 27},
            {4, 5}, {5, 6}, {6, 7},
            {7, 8}, {8, 9}, {5, 10}, {10, 11},
            // Falador / Taverley
            {11, 12}, {12, 13}, {13, 14}, {14, 15}, {14, 16}, {14, 17},
            {17, 18}, {18, 19}, {16, 20}, {20, 22},
            // Barbarian Village / Edgeville
            {2, 21}, {21, 22}, {22, 23}, {23, 24}, {24, 55}, {55, 56}, {56, 45}, {56, 60}, {60, 61}, {61, 62}, {62, 63}, {63, 64}, {64, 50},
            // Lumbridge
            {3, 25}, {25, 26}, {25, 28}, {26, 27},
            {28, 29}, {28, 32}, {28, 36}, {29, 30},
            {32, 33}, {33, 34}, {34, 35}, {34, 31},
            // Al-Kharid free northern pass
            {31, 37}, {37, 53}, {53, 59}, {59, 38}, {38, 39}, {39, 40}, {40, 41}, {41, 42},
            {38, 54}, {54, 52},
            // Varrock
            {22, 43}, {43, 44}, {44, 45}, {45, 46}, {46, 47},
            {31, 49}, {49, 48}, {48, 47},
            {47, 50}, {50, 51}, {51, 52}
    };

    /**
     * Computes a shortest road-node route between (startX, startY) and (targetX, targetY).
     */
    public static List<int[]> findRoute(PluginContext ctx, int startX, int startY, int targetX, int targetY) {
        int n = NODES.length;
        int startIdx = -1;
        int bestReachDist = Integer.MAX_VALUE;
        int fallbackIdx = -1;
        int bestFallbackDist = Integer.MAX_VALUE;

        for (int i = 0; i < n; i++) {
            int d = Math.max(Math.abs(NODES[i][0] - startX), Math.abs(NODES[i][1] - startY));
            if (ctx != null && d <= 50 && ctx.canReach(NODES[i][0], NODES[i][1], 52, false)) {
                if (d < bestReachDist) {
                    bestReachDist = d;
                    startIdx = i;
                }
            }
            if (d < bestFallbackDist) {
                bestFallbackDist = d;
                fallbackIdx = i;
            }
        }
        if (startIdx == -1) {
            if (bestFallbackDist > 80) return Collections.emptyList();
            startIdx = fallbackIdx;
        }

        int endIdx = -1;
        int bestEndDist = Integer.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            int d = Math.max(Math.abs(NODES[i][0] - targetX), Math.abs(NODES[i][1] - targetY));
            if (d < bestEndDist) {
                bestEndDist = d;
                endIdx = i;
            }
        }
        if (endIdx == -1 || bestEndDist > 80 || startIdx == endIdx) {
            return Collections.emptyList();
        }

        double[] dist = new double[n];
        int[] prev = new int[n];
        boolean[] used = new boolean[n];
        Arrays.fill(dist, Double.MAX_VALUE);
        Arrays.fill(prev, -1);
        dist[startIdx] = 0;

        for (int iter = 0; iter < n; iter++) {
            int u = -1;
            for (int i = 0; i < n; i++) {
                if (!used[i] && (u == -1 || dist[i] < dist[u])) {
                    u = i;
                }
            }
            if (u == -1 || dist[u] == Double.MAX_VALUE || u == endIdx) break;
            used[u] = true;
            for (int[] e : EDGES) {
                int v = (e[0] == u) ? e[1] : (e[1] == u ? e[0] : -1);
                if (v == -1 || used[v]) continue;
                double w = Math.hypot(NODES[u][0] - NODES[v][0], NODES[u][1] - NODES[v][1]);
                if (dist[u] + w < dist[v]) {
                    dist[v] = dist[u] + w;
                    prev[v] = u;
                }
            }
        }

        if (prev[endIdx] == -1) return Collections.emptyList();
        List<int[]> route = new ArrayList<>();
        for (int cur = endIdx; cur != -1; cur = prev[cur]) {
            route.add(NODES[cur]);
        }
        Collections.reverse(route);
        return route;
    }
}
