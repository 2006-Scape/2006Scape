import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * High-level game API facade for plugins and scripts.
 */
public class PluginContext {

    private final Game game;

    public PluginContext(Game game) {
        this.game = game;
    }

    public Game getGame() {
        return game;
    }

    // =========================================================================
    // Player State Queries
    // =========================================================================

    public boolean isLoggedIn() {
        return game != null && game.loggedIn && game.myPlayer != null;
    }

    public int getPlane() {
        return game.plane;
    }

    public int getBaseX() {
        return game.baseX;
    }

    public int getBaseY() {
        return game.baseY;
    }

    public int getPlayerX() {
        return game.myPlayer != null ? (game.myPlayer.x >> 7) + game.baseX : 0;
    }

    public int getPlayerY() {
        return game.myPlayer != null ? (game.myPlayer.y >> 7) + game.baseY : 0;
    }

    public int getPlayerLocalX() {
        return game.myPlayer != null ? (game.myPlayer.x >> 7) : 0;
    }

    public int getPlayerLocalY() {
        return game.myPlayer != null ? (game.myPlayer.y >> 7) : 0;
    }

    public String getPlayerName() {
        return game.myPlayer != null ? game.myPlayer.name : "";
    }

    public int getPlayerAnim() {
        return game.myPlayer != null ? game.myPlayer.anim : -1;
    }

    public int getPlayerCombatLevel() {
        return game.myPlayer != null ? game.myPlayer.combatLevel : 3;
    }

    public int getPlayerInteractingIndex() {
        return game.myPlayer != null ? game.myPlayer.interactingEntity : -1;
    }

    public boolean isPlayerMoving() {
        return game.myPlayer != null && (game.myPlayer.anInt1517 != -1 && game.myPlayer.anInt1517 != game.myPlayer.anInt1511);
    }

    public boolean isPlayerInCombat() {
        if (game.myPlayer == null) return false;
        NpcWrapper interactingNpc = getPlayerInteractingNpc();
        if (interactingNpc != null && !interactingNpc.isDead() && interactingNpc.combatLevel > 0) {
            return true;
        }
        NpcWrapper attacker = getNpcAttackingPlayer();
        if (attacker != null && !attacker.isDead()) {
            return true;
        }
        return false;
    }

    public NpcWrapper getPlayerInteractingNpc() {
        if (game.myPlayer == null) return null;
        int idx = game.myPlayer.interactingEntity;
        if (idx >= 0 && idx < 32768 && idx < game.npcArray.length) {
            NPC npc = game.npcArray[idx];
            if (npc != null && npc.desc != null && npc.isVisible()) {
                return new NpcWrapper(idx, npc, game.baseX, game.baseY, getPlayerX(), getPlayerY(), game.unknownInt10, game.myPlayerIndex);
            }
        }
        return null;
    }

    public NpcWrapper getNpcAttackingPlayer() {
        if (game.myPlayer == null) return null;
        for (int i = 0; i < game.npcCount; i++) {
            int idx = game.npcIndices[i];
            NPC npc = game.npcArray[idx];
            if (npc != null && npc.desc != null && npc.isVisible()) {
                NpcWrapper wrapper = new NpcWrapper(idx, npc, game.baseX, game.baseY, getPlayerX(), getPlayerY(), game.unknownInt10, game.myPlayerIndex);
                if (wrapper.isAttackingPlayer && !wrapper.isDead()) {
                    return wrapper;
                }
            }
        }
        return null;
    }

    public boolean isPlayerIdle() {
        if (game.myPlayer == null) return false;
        return game.myPlayer.anim == -1 && !isPlayerMoving() && !isPlayerInCombat();
    }

    public int getSkillLevel(int skillId) {
        if (skillId >= 0 && skillId < game.currentExp.length) {
            return game.currentStats[skillId];
        }
        return 1;
    }

    public int getSkillMaxLevel(int skillId) {
        if (skillId >= 0 && skillId < game.maxStats.length) {
            return game.maxStats[skillId];
        }
        return 1;
    }

    public int getSkillXp(int skillId) {
        if (skillId >= 0 && skillId < game.currentExp.length) {
            return game.currentExp[skillId];
        }
        return 0;
    }

    public int getEnergy() {
        return game.energy;
    }

    public int distanceTo(int worldX, int worldY) {
        int dx = getPlayerX() - worldX;
        int dy = getPlayerY() - worldY;
        return (int) Math.sqrt(dx * dx + dy * dy);
    }

    // =========================================================================
    // Entity Wrappers
    // =========================================================================

    public static class NpcWrapper {
        public final int index;
        public final int id;
        public final String name;
        public final int combatLevel;
        public final int worldX;
        public final int worldY;
        public final int localX;
        public final int localY;
        public final int anim;
        public final int interactingEntity;
        public final int currentHealth;
        public final int maxHealth;
        public final String[] actions;
        public final boolean isAttackingPlayer;
        private final int playerDist;

        public NpcWrapper(int index, NPC npc, int baseX, int baseY, int px, int py, int myPlayerId, int myPlayerIdx) {
            this.index = index;
            this.id = npc.desc != null ? (int) npc.desc.type : -1;
            this.name = npc.desc != null && npc.desc.name != null ? MenuEntry.stripColorTags(npc.desc.name) : "";
            this.combatLevel = npc.desc != null ? npc.desc.combatLevel : 0;
            this.localX = npc.x >> 7;
            this.localY = npc.y >> 7;
            this.worldX = localX + baseX;
            this.worldY = localY + baseY;
            this.anim = npc.anim;
            this.interactingEntity = npc.interactingEntity;
            this.currentHealth = npc.currentHealth;
            this.maxHealth = npc.maxHealth;
            this.actions = npc.desc != null && npc.desc.actions != null ? npc.desc.actions.clone() : new String[0];
            int dx = worldX - px;
            int dy = worldY - py;
            this.playerDist = (int) Math.sqrt(dx * dx + dy * dy);

            int target = (interactingEntity >= 32768) ? (interactingEntity - 32768) : interactingEntity;
            this.isAttackingPlayer = (interactingEntity != -1) && (target == myPlayerId || target == myPlayerIdx);
        }

        public int getDistance() {
            return playerDist;
        }

        public boolean isUnderAttack() {
            return interactingEntity != -1;
        }

        public boolean isUnderAttackByOther() {
            return interactingEntity != -1 && !isAttackingPlayer;
        }

        public boolean isDead() {
            if (maxHealth > 0 && currentHealth <= 0) return true;
            if (anim == 5389 || anim == 57 || anim == 58) return true; // Chicken, Rooster, and Cow death emotes
            return false;
        }

        @Override
        public String toString() {
            return name + " (lvl-" + combatLevel + ") @ (" + worldX + ", " + worldY + ") dist=" + playerDist;
        }
    }

    public static class GroundItemWrapper {
        public final int id;
        public final String name;
        public final int amount;
        public final int value;
        public final long totalValue;
        public final int worldX;
        public final int worldY;
        public final int localX;
        public final int localY;
        public final int plane;
        private final int playerDist;

        public GroundItemWrapper(Item item, int lx, int ly, int plane, int baseX, int baseY, int px, int py) {
            this.id = item.ID;
            ItemDef def = ItemDef.forID(item.ID);
            this.name = def != null && def.name != null ? MenuEntry.stripColorTags(def.name) : "Item " + item.ID;
            this.amount = item.amount;
            this.value = def != null ? Math.max(1, def.value) : 1;
            this.totalValue = (long) this.value * Math.max(1, item.amount);
            this.localX = lx;
            this.localY = ly;
            this.worldX = lx + baseX;
            this.worldY = ly + baseY;
            this.plane = plane;
            int dx = worldX - px;
            int dy = worldY - py;
            this.playerDist = (int) Math.sqrt(dx * dx + dy * dy);
        }

        public int getDistance() {
            return playerDist;
        }

        @Override
        public String toString() {
            return name + " x" + amount + " @ (" + worldX + ", " + worldY + ") dist=" + playerDist;
        }
    }

    public static class SceneObjectWrapper {
        public final int uid;
        public final int id;
        public final String name;
        public final int worldX;
        public final int worldY;
        public final int localX;
        public final int localY;
        public final int plane;
        public final int category; // 1: Wall/Door, 2: WallDeco, 3: GroundDeco, 5: Interactive
        public final String[] actions;
        private final int playerDist;

        public SceneObjectWrapper(int uid, int lx, int ly, int plane, int category, int baseX, int baseY, int px, int py) {
            this.uid = uid;
            this.id = uid >> 14 & 0x7fff;
            this.localX = lx;
            this.localY = ly;
            this.worldX = lx + baseX;
            this.worldY = ly + baseY;
            this.plane = plane;
            this.category = category;

            ObjectDef def = null;
            try {
                def = ObjectDef.forID(this.id);
                if (def != null && def.childrenIDs != null) {
                    ObjectDef morphed = def.method580();
                    if (morphed != null) {
                        def = morphed;
                    }
                }
            } catch (Throwable ignored) {}
            this.name = def != null && def.name != null ? MenuEntry.stripColorTags(def.name) : "Object " + this.id;
            this.actions = def != null && def.actions != null ? def.actions.clone() : new String[0];

            int dx = worldX - px;
            int dy = worldY - py;
            this.playerDist = (int) Math.sqrt(dx * dx + dy * dy);
        }

        public int getDistance() {
            return playerDist;
        }

        @Override
        public String toString() {
            return name + " [id=" + id + "] @ (" + worldX + ", " + worldY + ") dist=" + playerDist;
        }
    }

    public static class InventoryItemWrapper {
        public final int slot;
        public final int id;
        public final String name;
        public final int amount;
        public final String[] actions;

        public InventoryItemWrapper(int slot, int rawId, int amount) {
            this.slot = slot;
            this.id = rawId - 1;
            this.amount = amount;
            ItemDef def = ItemDef.forID(this.id);
            this.name = def != null && def.name != null ? MenuEntry.stripColorTags(def.name) : "";
            this.actions = def != null && def.actions != null ? def.actions.clone() : new String[0];
        }

        @Override
        public String toString() {
            return name + " [slot=" + slot + ", amount=" + amount + "]";
        }
    }

    // =========================================================================
    // Entity Finders
    // =========================================================================

    public List<NpcWrapper> getNpcs() {
        if (!isLoggedIn()) return Collections.emptyList();
        List<NpcWrapper> list = new ArrayList<>();
        int px = getPlayerX();
        int py = getPlayerY();
        for (int i = 0; i < game.npcCount; i++) {
            int idx = game.npcIndices[i];
            NPC npc = game.npcArray[idx];
            if (npc != null && npc.isVisible()) {
                list.add(new NpcWrapper(idx, npc, game.baseX, game.baseY, px, py, game.unknownInt10, game.myPlayerIndex));
            }
        }
        list.sort(Comparator.comparingInt(NpcWrapper::getDistance));
        return list;
    }

    public NpcWrapper getNpcByIndex(int index) {
        if (!isLoggedIn() || index < 0 || index >= game.npcArray.length) return null;
        NPC npc = game.npcArray[index];
        if (npc == null || npc.desc == null || !npc.isVisible()) return null;
        return new NpcWrapper(index, npc, game.baseX, game.baseY, getPlayerX(), getPlayerY(), game.unknownInt10, game.myPlayerIndex);
    }

    public NpcWrapper findNearestNpc(String... names) {
        List<NpcWrapper> npcs = getNpcs();
        for (NpcWrapper npc : npcs) {
            for (String n : names) {
                if (npc.name.equalsIgnoreCase(n) || npc.name.toLowerCase().contains(n.toLowerCase())) {
                    return npc;
                }
            }
        }
        return null;
    }

    public NpcWrapper findNearestNpcById(int... ids) {
        List<NpcWrapper> npcs = getNpcs();
        for (NpcWrapper npc : npcs) {
            for (int id : ids) {
                if (npc.id == id) {
                    return npc;
                }
            }
        }
        return null;
    }

    public NpcWrapper findNearestAttackableNpc(String... names) {
        List<NpcWrapper> npcs = getNpcs();
        for (NpcWrapper npc : npcs) {
            if (npc.isDead()) continue;
            // Skip NPCs in combat with someone else
            if (npc.isUnderAttackByOther()) {
                continue;
            }
            for (String n : names) {
                if (npc.name.equalsIgnoreCase(n) || npc.name.toLowerCase().contains(n.toLowerCase())) {
                    return npc;
                }
            }
        }
        return null;
    }

    public List<GroundItemWrapper> getGroundItems() {
        if (!isLoggedIn()) return Collections.emptyList();
        List<GroundItemWrapper> list = new ArrayList<>();
        int p = game.plane;
        int px = getPlayerX();
        int py = getPlayerY();

        for (int x = 0; x < 104; x++) {
            for (int y = 0; y < 104; y++) {
                NodeList nodeList = game.groundArray[p][x][y];
                if (nodeList != null) {
                    for (Item item = (Item) nodeList.getFirst(); item != null; item = (Item) nodeList.getNext()) {
                        list.add(new GroundItemWrapper(item, x, y, p, game.baseX, game.baseY, px, py));
                    }
                }
            }
        }
        list.sort(Comparator.comparingInt(GroundItemWrapper::getDistance));
        return list;
    }

    public GroundItemWrapper findNearestGroundItem(String... names) {
        List<GroundItemWrapper> items = getGroundItems();
        for (GroundItemWrapper item : items) {
            for (String n : names) {
                if (item.name.equalsIgnoreCase(n) || item.name.toLowerCase().contains(n.toLowerCase())) {
                    return item;
                }
            }
        }
        return null;
    }

    public GroundItemWrapper findNearestGroundItemById(int... ids) {
        List<GroundItemWrapper> items = getGroundItems();
        for (GroundItemWrapper item : items) {
            for (int id : ids) {
                if (item.id == id) {
                    return item;
                }
            }
        }
        return null;
    }

    public List<SceneObjectWrapper> getSceneObjects(int radius) {
        if (!isLoggedIn() || game.worldController == null) return Collections.emptyList();
        List<SceneObjectWrapper> list = new ArrayList<>();
        int p = game.plane;
        int plx = getPlayerLocalX();
        int ply = getPlayerLocalY();
        int px = getPlayerX();
        int py = getPlayerY();

        int minX = Math.max(0, plx - radius);
        int maxX = Math.min(103, plx + radius);
        int minY = Math.max(0, ply - radius);
        int maxY = Math.min(103, ply + radius);

        Ground[][][] grounds = game.worldController.groundArray;
        if (grounds == null) return Collections.emptyList();

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                Ground g = grounds[p][x][y];
                if (g == null) continue;

                // Wall / Doors
                if (g.obj1 != null && g.obj1.uid > 0) {
                    list.add(new SceneObjectWrapper(g.obj1.uid, x, y, p, 1, game.baseX, game.baseY, px, py));
                }
                // Wall Decor
                if (g.obj2 != null && g.obj2.uid > 0) {
                    list.add(new SceneObjectWrapper(g.obj2.uid, x, y, p, 2, game.baseX, game.baseY, px, py));
                }
                // Ground Decor
                if (g.obj3 != null && g.obj3.uid > 0) {
                    list.add(new SceneObjectWrapper(g.obj3.uid, x, y, p, 3, game.baseX, game.baseY, px, py));
                }
                // Interactive Scene Objects (obj5Array)
                for (int o = 0; o < g.anInt1317; o++) {
                    Object5 obj5 = g.obj5Array[o];
                    if (obj5 != null && obj5.uid > 0) {
                        list.add(new SceneObjectWrapper(obj5.uid, x, y, p, 5, game.baseX, game.baseY, px, py));
                    }
                }
            }
        }
        list.sort(Comparator.comparingInt(SceneObjectWrapper::getDistance));
        return list;
    }

    public SceneObjectWrapper findNearestObject(String... names) {
        List<SceneObjectWrapper> objs = getSceneObjects(25);
        for (SceneObjectWrapper obj : objs) {
            for (String n : names) {
                if (obj.name.equalsIgnoreCase(n) || obj.name.toLowerCase().contains(n.toLowerCase())) {
                    return obj;
                }
            }
        }
        return null;
    }

    public SceneObjectWrapper findNearestObjectWithAction(String action, String... names) {
        if (action == null) return null;
        List<SceneObjectWrapper> objs = getSceneObjects(25);
        for (SceneObjectWrapper obj : objs) {
            if (!hasAction(obj, action)) continue;
            for (String n : names) {
                if (obj.name.equalsIgnoreCase(n) || obj.name.toLowerCase().contains(n.toLowerCase())) {
                    return obj;
                }
            }
        }
        return null;
    }

    public boolean hasAction(SceneObjectWrapper obj, String action) {
        if (obj == null || obj.actions == null || action == null) return false;
        for (String act : obj.actions) {
            if (act != null && act.trim().equalsIgnoreCase(action.trim())) {
                return true;
            }
        }
        return false;
    }

    public static boolean isOpenGateOrDoor(SceneObjectWrapper obj) {
        if (obj == null) return false;
        int id = obj.id;
        // Known open gate IDs in Revision 377 / 2006Scape GateHandler
        if (id == StaticObjectList.GATE_1552 || id == StaticObjectList.GATE_1556 || id == StaticObjectList.GATE_1560
                || id == StaticObjectList.GATE_1561 || id == StaticObjectList.GATE_7051 || id == StaticObjectList.GATE_7052
                || id == StaticObjectList.GATE_12988 || id == StaticObjectList.GATE_12989 || id == StaticObjectList.GATE_3727
                || id == StaticObjectList.GATE_3728 || id == StaticObjectList.GATE_8812 || id == StaticObjectList.GATE_8813) {
            return true;
        }
        if (obj.actions != null) {
            for (String act : obj.actions) {
                if (act != null && "Close".equalsIgnoreCase(act.trim())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Checks if any gate within maxDistance is currently open.
     */
    public boolean isAnyGateOpenNearby(int maxDistance) {
        List<SceneObjectWrapper> objs = getSceneObjects(maxDistance);
        for (SceneObjectWrapper obj : objs) {
            if (obj.name != null && obj.name.toLowerCase().contains("gate") && isOpenGateOrDoor(obj)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Checks if any gate or door within maxDistance is currently open.
     */
    public boolean isAnyGateOrDoorOpenNearby(int maxDistance) {
        List<SceneObjectWrapper> objs = getSceneObjects(maxDistance);
        for (SceneObjectWrapper obj : objs) {
            if (obj.name != null && (obj.name.toLowerCase().contains("gate") || obj.name.toLowerCase().contains("door")) && isOpenGateOrDoor(obj)) {
                return true;
            }
        }
        return false;
    }

    public SceneObjectWrapper findNearestObjectById(int... ids) {
        List<SceneObjectWrapper> objs = getSceneObjects(25);
        for (SceneObjectWrapper obj : objs) {
            for (int id : ids) {
                if (obj.id == id) {
                    return obj;
                }
            }
        }
        return null;
    }

    // =========================================================================
    // Collision, Line-of-Sight & Reachability API
    // =========================================================================

    public static final int MASK_BLOCK_NORTH = 0x1280120;
    public static final int MASK_BLOCK_EAST = 0x1280180;
    public static final int MASK_BLOCK_SOUTH = 0x1280102;
    public static final int MASK_BLOCK_WEST = 0x1280108;

    public static final int MASK_BLOCK_NORTH_WEST = 0x1280138;
    public static final int MASK_BLOCK_NORTH_EAST = 0x12801e0;
    public static final int MASK_BLOCK_SOUTH_WEST = 0x128010e;
    public static final int MASK_BLOCK_SOUTH_EAST = 0x1280183;

    public int getClipping(int worldX, int worldY) {
        if (!isLoggedIn() || game == null || game.aClass11Array1230 == null) return 0xffffff;
        int p = game.plane;
        if (p < 0 || p >= game.aClass11Array1230.length || game.aClass11Array1230[p] == null) return 0xffffff;
        int lx = worldX - game.baseX;
        int ly = worldY - game.baseY;
        if (lx < 0 || lx >= 104 || ly < 0 || ly >= 104) return 0xffffff;
        int[][] flags = game.aClass11Array1230[p].anIntArrayArray294;
        if (flags == null) return 0xffffff;
        return flags[lx][ly];
    }

    public boolean isTileWalkable(int worldX, int worldY) {
        int clip = getClipping(worldX, worldY);
        return (clip & 0x1280100) == 0;
    }

    public boolean canStep(int fromX, int fromY, int toX, int toY) {
        int dx = toX - fromX;
        int dy = toY - fromY;
        if (dx == 0 && dy == 0) return true;
        if (Math.abs(dx) > 1 || Math.abs(dy) > 1) return false;

        int fromClip = getClipping(fromX, fromY);
        int toClip = getClipping(toX, toY);

        // Destination tile must not be solid blocked
        if ((toClip & 0x1280100) != 0) {
            return false;
        }

        if (dx == 0 && dy == 1) { // North
            return (fromClip & 2) == 0 && (toClip & MASK_BLOCK_NORTH) == 0;
        } else if (dx == 0 && dy == -1) { // South
            return (fromClip & 0x20) == 0 && (toClip & MASK_BLOCK_SOUTH) == 0;
        } else if (dx == 1 && dy == 0) { // East
            return (fromClip & 8) == 0 && (toClip & MASK_BLOCK_EAST) == 0;
        } else if (dx == -1 && dy == 0) { // West
            return (fromClip & 0x80) == 0 && (toClip & MASK_BLOCK_WEST) == 0;
        } else if (dx == 1 && dy == 1) { // North-East
            return canStep(fromX, fromY, fromX + 1, fromY)
                    && canStep(fromX, fromY, fromX, fromY + 1)
                    && (toClip & MASK_BLOCK_NORTH_EAST) == 0;
        } else if (dx == -1 && dy == 1) { // North-West
            return canStep(fromX, fromY, fromX - 1, fromY)
                    && canStep(fromX, fromY, fromX, fromY + 1)
                    && (toClip & MASK_BLOCK_NORTH_WEST) == 0;
        } else if (dx == 1 && dy == -1) { // South-East
            return canStep(fromX, fromY, fromX + 1, fromY)
                    && canStep(fromX, fromY, fromX, fromY - 1)
                    && (toClip & MASK_BLOCK_SOUTH_EAST) == 0;
        } else if (dx == -1 && dy == -1) { // South-West
            return canStep(fromX, fromY, fromX - 1, fromY)
                    && canStep(fromX, fromY, fromX, fromY - 1)
                    && (toClip & MASK_BLOCK_SOUTH_WEST) == 0;
        }
        return false;
    }

    public boolean canMeleeReach(int px, int py, int npcX, int npcY, int npcSize) {
        if (px >= npcX && px <= npcX + npcSize - 1 && py >= npcY && py <= npcY + npcSize - 1) {
            return false; // Standing on top of NPC
        }
        int pClip = getClipping(px, py);
        int nClip = getClipping(npcX, npcY);

        // West
        if (px == npcX - 1 && py >= npcY && py <= npcY + npcSize - 1) {
            return (pClip & 8) == 0 && (nClip & 0x80) == 0;
        }
        // East
        if (px == npcX + npcSize && py >= npcY && py <= npcY + npcSize - 1) {
            return (pClip & 0x80) == 0 && (nClip & 8) == 0;
        }
        // South
        if (py == npcY - 1 && px >= npcX && px <= npcX + npcSize - 1) {
            return (pClip & 2) == 0 && (nClip & 0x20) == 0;
        }
        // North
        if (py == npcY + npcSize && px >= npcX && px <= npcX + npcSize - 1) {
            return (pClip & 0x20) == 0 && (nClip & 2) == 0;
        }
        return false;
    }

    public boolean hasLineOfSight(int startX, int startY, int endX, int endY) {
        if (startX == endX && startY == endY) return true;
        int dx = Math.abs(endX - startX);
        int dy = Math.abs(endY - startY);
        int sx = startX < endX ? 1 : -1;
        int sy = startY < endY ? 1 : -1;
        int err = dx - dy;

        int curX = startX;
        int curY = startY;

        while (curX != endX || curY != endY) {
            int e2 = 2 * err;
            int nextX = curX;
            int nextY = curY;

            if (e2 > -dy) {
                err -= dy;
                nextX += sx;
            }
            if (e2 < dx) {
                err += dx;
                nextY += sy;
            }

            if (!canStep(curX, curY, nextX, nextY)) {
                if (nextX == endX && nextY == endY) {
                    return true;
                }
                return false;
            }
            curX = nextX;
            curY = nextY;
        }
        return true;
    }

    public boolean hasLineOfSight(NpcWrapper npc) {
        if (npc == null || !isLoggedIn()) return false;
        return hasLineOfSight(getPlayerX(), getPlayerY(), npc.worldX, npc.worldY);
    }

    public boolean hasLineOfSight(GroundItemWrapper item) {
        if (item == null || !isLoggedIn()) return false;
        return hasLineOfSight(getPlayerX(), getPlayerY(), item.worldX, item.worldY);
    }

    public boolean canReach(int targetWorldX, int targetWorldY, int maxDistance, boolean isNpc, int npcSize) {
        if (!isLoggedIn()) return false;
        int px = getPlayerX();
        int py = getPlayerY();
        if (px == targetWorldX && py == targetWorldY) return true;
        int dist = distanceTo(targetWorldX, targetWorldY);
        if (dist > maxDistance) return false;

        if (isNpc && dist <= 1) {
            if (canMeleeReach(px, py, targetWorldX, targetWorldY, npcSize)) {
                return true;
            }
        } else if (!isNpc && dist <= 1 && canStep(px, py, targetWorldX, targetWorldY)) {
            return true;
        }

        int startLx = getPlayerLocalX();
        int startLy = getPlayerLocalY();
        int targetLx = targetWorldX - game.baseX;
        int targetLy = targetWorldY - game.baseY;

        if (startLx < 0 || startLx >= 104 || startLy < 0 || startLy >= 104) return false;
        if (targetLx < 0 || targetLx >= 104 || targetLy < 0 || targetLy >= 104) return false;

        int rad = Math.min(25, maxDistance);
        int minX = Math.max(0, startLx - rad);
        int maxX = Math.min(103, startLx + rad);
        int minY = Math.max(0, startLy - rad);
        int maxY = Math.min(103, startLy + rad);

        boolean[][] visited = new boolean[104][104];
        int[] queueX = new int[512];
        int[] queueY = new int[512];
        int head = 0;
        int tail = 0;

        queueX[tail] = startLx;
        queueY[tail] = startLy;
        tail = (tail + 1) % queueX.length;
        visited[startLx][startLy] = true;

        int iterations = 0;
        int[][] directions = {
                {0, 1}, {0, -1}, {1, 0}, {-1, 0},
                {1, 1}, {-1, 1}, {1, -1}, {-1, -1}
        };

        while (head != tail && iterations++ < 500) {
            int cx = queueX[head];
            int cy = queueY[head];
            head = (head + 1) % queueX.length;

            int cWorldX = cx + game.baseX;
            int cWorldY = cy + game.baseY;

            if (isNpc) {
                if (canMeleeReach(cWorldX, cWorldY, targetWorldX, targetWorldY, npcSize)) {
                    return true;
                }
            } else {
                if (cx == targetLx && cy == targetLy) {
                    return true;
                }
            }

            for (int[] d : directions) {
                int nx = cx + d[0];
                int ny = cy + d[1];
                if (nx < minX || nx > maxX || ny < minY || ny > maxY) continue;
                if (visited[nx][ny]) continue;

                if (canStep(cWorldX, cWorldY, nx + game.baseX, ny + game.baseY)) {
                    visited[nx][ny] = true;
                    queueX[tail] = nx;
                    queueY[tail] = ny;
                    tail = (tail + 1) % queueX.length;
                    if (tail == head) {
                        break;
                    }
                }
            }
        }
        return false;
    }

    public boolean canReach(int targetWorldX, int targetWorldY, int maxDistance, boolean isNpc) {
        return canReach(targetWorldX, targetWorldY, maxDistance, isNpc, 1);
    }

    public boolean canReach(int targetWorldX, int targetWorldY) {
        return canReach(targetWorldX, targetWorldY, 20, false, 1);
    }

    public boolean canReach(NpcWrapper npc) {
        if (npc == null || !isLoggedIn()) return false;
        return canReach(npc.worldX, npc.worldY, 20, true, 1);
    }

    public boolean canReach(GroundItemWrapper item) {
        if (item == null || !isLoggedIn()) return false;
        return canReach(item.worldX, item.worldY, 20, false, 1);
    }

    public boolean canReach(SceneObjectWrapper obj) {
        if (obj == null || !isLoggedIn()) return false;
        return canReach(obj.worldX, obj.worldY, 20, false, 1);
    }

    /**
     * Generates a human-like Gaussian random delay between minMs and maxMs.
     */
    public int randomDelay(int minMs, int maxMs) {
        if (minMs >= maxMs) return minMs;
        double r = (Math.random() + Math.random() + Math.random()) / 3.0;
        return (int) (minMs + r * (maxMs - minMs));
    }

    // =========================================================================
    // Inventory Queries
    // =========================================================================

    public List<InventoryItemWrapper> getInventoryItems() {
        if (!isLoggedIn()) return Collections.emptyList();
        // Inventory interface ID in 317 is typically 3214
        RSInterface invInterface = RSInterface.interfaceCache[3214];
        if (invInterface == null || invInterface.inv == null) {
            return Collections.emptyList();
        }
        List<InventoryItemWrapper> list = new ArrayList<>();
        for (int i = 0; i < invInterface.inv.length && i < 28; i++) {
            if (invInterface.inv[i] > 0) {
                int amount = (invInterface.invStackSizes != null && i < invInterface.invStackSizes.length)
                        ? invInterface.invStackSizes[i] : 1;
                list.add(new InventoryItemWrapper(i, invInterface.inv[i], amount));
            }
        }
        return list;
    }

    public int getInventoryCount() {
        return getInventoryItems().size();
    }

    public int getEmptySlots() {
        return 28 - getInventoryCount();
    }

    public boolean isInventoryFull() {
        return getInventoryCount() >= 28;
    }

    public boolean hasInventoryItem(int id) {
        for (InventoryItemWrapper item : getInventoryItems()) {
            if (item.id == id) return true;
        }
        return false;
    }

    public boolean hasInventoryItem(String name) {
        for (InventoryItemWrapper item : getInventoryItems()) {
            if (item.name.equalsIgnoreCase(name) || item.name.toLowerCase().contains(name.toLowerCase())) {
                return true;
            }
        }
        return false;
    }

    public int getInventoryItemCount(int id) {
        int count = 0;
        for (InventoryItemWrapper item : getInventoryItems()) {
            if (item.id == id) {
                count += item.amount;
            }
        }
        return count;
    }

    // =========================================================================
    // Actions & Interaction Dispatch
    // =========================================================================

    /**
     * Walks to a target world coordinate safely via client pathfinder.
     */
    public boolean walkTo(int worldX, int worldY) {
        if (!isLoggedIn()) return false;
        int destLx = worldX - game.baseX;
        int destLy = worldY - game.baseY;
        if (destLx < 0 || destLx >= 104 || destLy < 0 || destLy >= 104) {
            return false;
        }
        int myLx = getPlayerLocalX();
        int myLy = getPlayerLocalY();
        return game.doWalkTo(2, 0, 0, 0, myLy, 0, 0, destLy, myLx, false, destLx);
    }

    /**
     * Interacts with an NPC using a specified action (e.g. "Attack", "Talk-to", "Pickpocket").
     */
    public boolean interactNpc(NpcWrapper npc, String action) {
        if (npc == null || !isLoggedIn()) return false;
        int actionId;
        if ("Attack".equalsIgnoreCase(action)) {
            actionId = 412; // Hardcoded in 317 Game.java for Attack NPC (packet 72)
        } else if ("Examine".equalsIgnoreCase(action)) {
            actionId = 1025;
        } else {
            int optIndex = -1;
            for (int i = 0; i < npc.actions.length; i++) {
                if (npc.actions[i] != null && npc.actions[i].equalsIgnoreCase(action)) {
                    optIndex = i;
                    break;
                }
            }
            if (optIndex == -1) {
                return false;
            }
            switch (optIndex) {
                case 0: actionId = 20; break;  // First click / Talk-to (packet 155)
                case 1: actionId = 225; break; // Second click (packet 17)
                case 2: actionId = 965; break; // Third click (packet 21)
                case 3: actionId = 478; break; // Fourth click (packet 18)
                default: actionId = 20; break;
            }
        }
        invokeMenuAction(action + " " + npc.name, actionId, npc.index, npc.localX, npc.localY);
        return true;
    }

    /**
     * Loots a ground item.
     */
    public boolean takeGroundItem(GroundItemWrapper item) {
        if (item == null || !isLoggedIn()) return false;
        invokeMenuAction("Take " + item.name, 234, item.id, item.localX, item.localY);
        return true;
    }

    /**
     * Interacts with a scene object (e.g. "Open" door, "Climb-up" ladder, "Bank" booth).
     */
    public boolean interactObject(SceneObjectWrapper obj, String action) {
        if (obj == null || !isLoggedIn() || action == null) return false;
        int optIndex = -1;
        for (int i = 0; i < obj.actions.length; i++) {
            if (obj.actions[i] != null && obj.actions[i].equalsIgnoreCase(action)) {
                optIndex = i;
                break;
            }
        }
        if (optIndex == -1) {
            return false;
        }
        int actionId;
        switch (optIndex) {
            case 0: actionId = 502; break;
            case 1: actionId = 900; break;
            case 2: actionId = 113; break;
            case 3: actionId = 872; break;
            case 4: actionId = 1062; break;
            default: actionId = 502; break;
        }
        invokeMenuAction(action + " " + obj.name, actionId, obj.uid, obj.localX, obj.localY);
        return true;
    }

    /**
     * Interacts with an inventory item (e.g. "Bury", "Eat", "Drop").
     */
    public boolean interactInventoryItem(int slot, String action) {
        if (!isLoggedIn() || slot < 0 || slot >= 28) return false;
        RSInterface invInterface = RSInterface.interfaceCache[3214];
        if (invInterface == null || invInterface.inv == null || slot >= invInterface.inv.length) return false;
        int rawId = invInterface.inv[slot];
        if (rawId <= 0) return false;
        int itemId = rawId - 1;

        if (action.equalsIgnoreCase("Drop")) {
            invokeMenuAction("Drop", 847, itemId, slot, 3214);
            return true;
        } else if (action.equalsIgnoreCase("Bury") || action.equalsIgnoreCase("Eat") || action.equalsIgnoreCase("Wear") || action.equalsIgnoreCase("Wield")) {
            invokeMenuAction(action, 74, itemId, slot, 3214);
            return true;
        } else {
            invokeMenuAction(action, 493, itemId, slot, 3214);
            return true;
        }
    }

    public boolean dropInventoryItem(int slot) {
        return interactInventoryItem(slot, "Drop");
    }

    public boolean buryInventoryItem(int slot) {
        return interactInventoryItem(slot, "Bury");
    }

    /**
     * Executes an authentic client menu action.
     */
    public void invokeMenuAction(String name, int actionId, int cmd1, int cmd2, int cmd3) {
        if (!isLoggedIn()) return;
        // Inject into the next available menu action slot or temporary row
        int slot = game.menuActionRow;
        if (slot >= 490) {
            slot = 490;
        }
        game.menuActionName[slot] = name;
        game.menuActionID[slot] = actionId;
        game.menuActionCmd1[slot] = cmd1;
        game.menuActionCmd2[slot] = cmd2;
        game.menuActionCmd3[slot] = cmd3;
        game.menuActionRow = slot + 1;
        game.doAction(slot);
    }

    // =========================================================================
    // Menu Manipulation (For Swappers & Hooks)
    // =========================================================================

    public List<MenuEntry> getMenuEntries() {
        int count = game.menuActionRow;
        if (count <= 0) return new ArrayList<>();
        List<MenuEntry> entries = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            entries.add(new MenuEntry(
                    game.menuActionName[i],
                    game.menuActionID[i],
                    game.menuActionCmd1[i],
                    game.menuActionCmd2[i],
                    game.menuActionCmd3[i]
            ));
        }
        return entries;
    }

    public void setMenuEntries(List<MenuEntry> entries) {
        if (entries == null) return;
        int count = Math.min(entries.size(), 495);
        for (int i = 0; i < count; i++) {
            MenuEntry e = entries.get(i);
            game.menuActionName[i] = e.getRawText();
            game.menuActionID[i] = e.getActionId();
            game.menuActionCmd1[i] = e.getCmd1();
            game.menuActionCmd2[i] = e.getCmd2();
            game.menuActionCmd3[i] = e.getCmd3();
        }
        game.menuActionRow = count;
    }

    /**
     * Moves a menu entry matching action and target pattern to the top (left-click position).
     */
    public boolean promoteMenuEntry(String actionPattern, String targetPattern) {
        List<MenuEntry> entries = getMenuEntries();
        if (entries.size() <= 1) return false;

        int foundIdx = -1;
        for (int i = 0; i < entries.size(); i++) {
            MenuEntry e = entries.get(i);
            if (e.matches(actionPattern, targetPattern)) {
                foundIdx = i;
                break;
            }
        }
        if (foundIdx != -1 && foundIdx != entries.size() - 1) {
            MenuEntry target = entries.remove(foundIdx);
            entries.add(target); // Add to end (top priority)
            setMenuEntries(entries);
            return true;
        }
        return false;
    }

    // =========================================================================
    // Utilities & Configuration
    // =========================================================================

    public void sendClientMessage(String msg) {
        if (game != null && msg != null) {
            game.pushMessage(msg, 0, "");
        }
    }

    public void switchTab(int tabId) {
        if (game != null) {
            game.switchTab(tabId);
        }
    }

    public int getOpenInterfaceId() {
        return game.openInterfaceID;
    }

    public void closeInterfaces() {
        if (game != null) {
            game.closeOpenInterfaces();
        }
    }
}
