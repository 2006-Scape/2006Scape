import java.util.ArrayList;
import java.util.List;

/**
 * Automated Cow Killer & Bone Burier Script.
 * Automates cow combat, bone looting & burying, cowhide collection, and gate navigation.
 */
public class CowKillerScript extends ClientScript {

    private boolean attackCows = true;
    private boolean attackCalves = true;
    private boolean buryBones = true;
    private boolean lootCowhides = true;
    private boolean lootRawBeef = false;
    private boolean autoEatFood = true;
    private boolean autoOpenGates = true;
    private int maxRadius = 18;

    private int anchorX = -1;
    private int anchorY = -1;
    private int cowsKilled = 0;
    private int bonesBuried = 0;
    private int cowhidesLooted = 0;
    private int rawBeefLooted = 0;

    private int lastInventoryCowhideCount = -1;
    private int lastInventoryBeefCount = -1;

    private int currentTargetNpcIndex = -1;
    private long lastAttackTime = 0;
    private long lastGateOpenTime = 0;

    @Override
    public String getName() {
        return "Cow Killer";
    }

    @Override
    public String getDescription() {
        return "Attacks cows, picks up and buries bones for Prayer XP, and loots cowhides.";
    }

    @Override
    public String getAuthor() {
        return "2006Scape";
    }

    @Override
    public List<PluginConfigItem> getConfigItems() {
        List<PluginConfigItem> list = new ArrayList<>();
        list.add(new PluginConfigItem("attackCows", "Attack Cows", "Attack adult cows", attackCows));
        list.add(new PluginConfigItem("attackCalves", "Attack Calves", "Attack young cow calves", attackCalves));
        list.add(new PluginConfigItem("buryBones", "Bury Bones", "Loot ground bones and bury them", buryBones));
        list.add(new PluginConfigItem("lootCowhides", "Loot Cowhides", "Pick up ground cowhides", lootCowhides));
        list.add(new PluginConfigItem("lootRawBeef", "Loot Raw Beef", "Pick up raw beef meat", lootRawBeef));
        list.add(new PluginConfigItem("autoEatFood", "Auto-Eat Food", "Eat food in inventory when HP is below 50%", autoEatFood));
        list.add(new PluginConfigItem("autoOpenGates", "Open Pasture Gates", "Automatically open closed pasture gates/doors", autoOpenGates));
        list.add(new PluginConfigItem("maxRadius", "Max Radius", "Max distance from starting pasture tile", maxRadius, 5, 35));
        return list;
    }

    @Override
    public void onConfigChanged(String key, Object value) {
        if ("attackCows".equals(key)) attackCows = (Boolean) value;
        else if ("attackCalves".equals(key)) attackCalves = (Boolean) value;
        else if ("buryBones".equals(key)) buryBones = (Boolean) value;
        else if ("lootCowhides".equals(key)) lootCowhides = (Boolean) value;
        else if ("lootRawBeef".equals(key)) lootRawBeef = (Boolean) value;
        else if ("autoEatFood".equals(key)) autoEatFood = (Boolean) value;
        else if ("autoOpenGates".equals(key)) autoOpenGates = (Boolean) value;
        else if ("maxRadius".equals(key)) maxRadius = ((Number) value).intValue();
    }

    @Override
    public void onStart(PluginContext ctx) {
        if (ctx != null && ctx.isLoggedIn()) {
            anchorX = ctx.getPlayerX();
            anchorY = ctx.getPlayerY();
        }
        cowsKilled = 0;
        bonesBuried = 0;
        cowhidesLooted = 0;
        rawBeefLooted = 0;
        lastInventoryCowhideCount = (ctx != null) ? ctx.getInventoryItemCount(ItemID.COWHIDE) : 0;
        lastInventoryBeefCount = (ctx != null) ? ctx.getInventoryItemCount(ItemID.RAW_BEEF) : 0;
        currentTargetNpcIndex = -1;
        lastAttackTime = 0;
        lastGateOpenTime = 0;
        status = "Started";
        if (ctx != null) {
            ctx.sendClientMessage("Cow Killer started! Anchor tile: (" + anchorX + ", " + anchorY + ")");
        }
    }

    @Override
    public void onStop() {
        currentTargetNpcIndex = -1;
        lastAttackTime = 0;
        lastGateOpenTime = 0;
        if (ctx != null) {
            ctx.sendClientMessage("Cow Killer stopped. Cows killed: " + cowsKilled + ", Bones buried: " + bonesBuried + ", Cowhides: " + cowhidesLooted);
        }
    }

    private boolean hasAction(PluginContext.NpcWrapper npc, String action) {
        if (npc == null || npc.actions == null) return false;
        for (String a : npc.actions) {
            if (a != null && a.equalsIgnoreCase(action)) return true;
        }
        return false;
    }

    private boolean isEngagedWithTarget(PluginContext ctx) {
        if (currentTargetNpcIndex == -1) return false;
        PluginContext.NpcWrapper target = ctx.getNpcByIndex(currentTargetNpcIndex);
        if (target == null || target.isDead()) {
            if (target != null && target.isDead()) {
                cowsKilled++;
            } else if (lastAttackTime > 0 && (System.currentTimeMillis() - lastAttackTime) > 1500) {
                cowsKilled++;
            }
            currentTargetNpcIndex = -1;
            lastAttackTime = 0;
            return false;
        }

        // Target wandered too far out of pasture
        if (target.getDistance() > (maxRadius + 6)) {
            currentTargetNpcIndex = -1;
            lastAttackTime = 0;
            return false;
        }

        long elapsed = System.currentTimeMillis() - lastAttackTime;
        // In combat: target is attacking player, player is interacting with target, or within 4500ms of attack initiation
        if (target.isAttackingPlayer || ctx.getPlayerInteractingIndex() == currentTargetNpcIndex || elapsed < 4500) {
            return true;
        }

        currentTargetNpcIndex = -1;
        lastAttackTime = 0;
        return false;
    }

    private PluginContext.NpcWrapper findTargetCow(PluginContext ctx) {
        List<PluginContext.NpcWrapper> npcs = ctx.getNpcs();
        for (PluginContext.NpcWrapper npc : npcs) {
            if (npc.isDead()) continue;
            if (npc.isUnderAttackByOther()) continue;
            if (npc.getDistance() > maxRadius) continue;
            if (!hasAction(npc, "Attack")) continue;
            if (!ctx.canReach(npc)) continue;
            if (!ctx.hasLineOfSight(npc)) continue;

            String lower = npc.name.toLowerCase();
            if (lower.contains("dairy cow")) continue; // Non-attackable milking cow

            if (attackCalves && lower.contains("calf")) {
                return npc;
            }
            if (attackCows && (lower.equals("cow") || lower.startsWith("cow "))) {
                return npc;
            }
        }
        return null;
    }

    private PluginContext.InventoryItemWrapper findFoodItem(PluginContext ctx) {
        for (PluginContext.InventoryItemWrapper item : ctx.getInventoryItems()) {
            if (item.actions != null) {
                for (String act : item.actions) {
                    if ("Eat".equalsIgnoreCase(act)) {
                        return item;
                    }
                }
            }
            String lower = item.name.toLowerCase();
            if (lower.contains("meat") || lower.contains("shrimp") || lower.contains("trout")
                    || lower.contains("salmon") || lower.contains("tuna") || lower.contains("lobster")
                    || lower.contains("bread") || lower.contains("cake") || lower.contains("pie")
                    || lower.contains("stew")) {
                return item;
            }
        }
        return null;
    }

    @Override
    public int loop() {
        if (!ctx.isLoggedIn()) {
            status = "Waiting for login";
            return 1000;
        }

        // Initialize anchor if not set
        if (anchorX == -1 || anchorY == -1) {
            anchorX = ctx.getPlayerX();
            anchorY = ctx.getPlayerY();
        }

        // Track inventory cowhide and beef count gains
        int currentCowhides = ctx.getInventoryItemCount(ItemID.COWHIDE);
        if (lastInventoryCowhideCount != -1 && currentCowhides > lastInventoryCowhideCount) {
            cowhidesLooted += (currentCowhides - lastInventoryCowhideCount);
        }
        lastInventoryCowhideCount = currentCowhides;

        int currentBeef = ctx.getInventoryItemCount(ItemID.RAW_BEEF);
        if (lastInventoryBeefCount != -1 && currentBeef > lastInventoryBeefCount) {
            rawBeefLooted += (currentBeef - lastInventoryBeefCount);
        }
        lastInventoryBeefCount = currentBeef;

        // 1. Auto-Eat Food if HP is below 50%
        if (autoEatFood) {
            int curHp = ctx.getSkillLevel(3);
            int maxHp = ctx.getSkillMaxLevel(3);
            if (maxHp > 0 && (curHp * 100 / maxHp) < 50) {
                PluginContext.InventoryItemWrapper food = findFoodItem(ctx);
                if (food != null) {
                    status = "Eating " + food.name;
                    ctx.interactInventoryItem(food.slot, "Eat");
                    return ctx.randomDelay(1100, 1350);
                }
            }
        }

        // 2. Maintain active combat target lock
        if (isEngagedWithTarget(ctx)) {
            PluginContext.NpcWrapper target = ctx.getNpcByIndex(currentTargetNpcIndex);
            if (target != null && target.maxHealth > 0) {
                status = "Fighting " + target.name + " (" + target.currentHealth + "/" + target.maxHealth + " HP)";
            } else {
                status = "Fighting Cow";
            }
            return ctx.randomDelay(550, 700);
        }

        // 3. Quick-loot cowhide directly under feet before engaging new attackers
        if (lootCowhides && !ctx.isInventoryFull()) {
            PluginContext.GroundItemWrapper underFoot = ctx.findNearestGroundItem("Cowhide", "cowhide", "Cow hide");
            if (underFoot == null) {
                underFoot = ctx.findNearestGroundItemById(ItemID.COWHIDE);
            }
            if (underFoot != null && underFoot.getDistance() <= 1 && ctx.canReach(underFoot)) {
                status = "Looting nearby cowhide";
                ctx.takeGroundItem(underFoot);
                return ctx.randomDelay(900, 1200);
            }
        }

        // 4. Retaliate against any Cow attacking player
        PluginContext.NpcWrapper attacker = ctx.getNpcAttackingPlayer();
        if (attacker != null && !attacker.isDead() && hasAction(attacker, "Attack") && attacker.name.toLowerCase().contains("cow")) {
            currentTargetNpcIndex = attacker.index;
            lastAttackTime = System.currentTimeMillis();
            status = "Fighting " + attacker.name;
            ctx.interactNpc(attacker, "Attack");
            return ctx.randomDelay(900, 1150);
        }

        // 5. Open nearby closed pasture gate if needed to enter pasture / reach anchor
        // Guard: Strictly target "Gate" (not house doors), and do NOT open if ANY gate is already open nearby.
        if (autoOpenGates && (System.currentTimeMillis() - lastGateOpenTime > 4000)) {
            if (!ctx.isAnyGateOpenNearby(5)) {
                boolean needsGate = !ctx.canReach(anchorX, anchorY, maxRadius, false);
                if (!needsGate) {
                    PluginContext.NpcWrapper testCow = findTargetCow(ctx);
                    needsGate = (testCow == null && ctx.findNearestAttackableNpc("Cow") != null);
                }
                if (needsGate) {
                    PluginContext.SceneObjectWrapper gate = ctx.findNearestObjectWithAction("Open", "Gate");
                    if (gate != null && gate.getDistance() <= 4 && !PluginContext.isOpenGateOrDoor(gate)) {
                        status = "Opening " + gate.name;
                        lastGateOpenTime = System.currentTimeMillis();
                        ctx.interactObject(gate, "Open");
                        return ctx.randomDelay(1400, 1700);
                    }
                }
            }
        }

        // 6. Return to anchor tile if out of range
        int distToAnchor = ctx.distanceTo(anchorX, anchorY);
        if (distToAnchor > maxRadius) {
            status = "Returning to pasture";
            ctx.walkTo(anchorX, anchorY);
            return ctx.randomDelay(1600, 2000);
        }

        // 7. Bury bones in inventory if enabled
        if (buryBones) {
            for (PluginContext.InventoryItemWrapper item : ctx.getInventoryItems()) {
                if (item.id == ItemID.BONES || item.name.toLowerCase().contains("bone")) {
                    status = "Burying bones";
                    ctx.buryInventoryItem(item.slot);
                    bonesBuried++;
                    return ctx.randomDelay(850, 1100);
                }
            }
        }

        // 8. Loot ground bones (Item ID 526 / ItemID.BONES)
        if (buryBones && !ctx.isInventoryFull()) {
            PluginContext.GroundItemWrapper bones = ctx.findNearestGroundItem("Bones", "bones", "Bone");
            if (bones == null) {
                bones = ctx.findNearestGroundItemById(ItemID.BONES);
            }
            if (bones != null && bones.getDistance() <= maxRadius && ctx.canReach(bones)) {
                status = "Looting bones";
                ctx.takeGroundItem(bones);
                return ctx.randomDelay(1100, 1400);
            }
        }

        // 9. Loot ground cowhide (Item ID 1739 / ItemID.COWHIDE)
        if (lootCowhides && !ctx.isInventoryFull()) {
            PluginContext.GroundItemWrapper hide = ctx.findNearestGroundItem("Cowhide", "cowhide", "Cow hide");
            if (hide == null) {
                hide = ctx.findNearestGroundItemById(ItemID.COWHIDE);
            }
            if (hide != null && hide.getDistance() <= maxRadius && ctx.canReach(hide)) {
                status = "Looting cowhide";
                ctx.takeGroundItem(hide);
                return ctx.randomDelay(1100, 1400);
            }
        }

        // 10. Loot ground raw beef if enabled (Item ID 2132 / ItemID.RAW_BEEF)
        if (lootRawBeef && !ctx.isInventoryFull()) {
            PluginContext.GroundItemWrapper beef = ctx.findNearestGroundItem("Raw beef", "raw beef", "Beef");
            if (beef == null) {
                beef = ctx.findNearestGroundItemById(ItemID.RAW_BEEF);
            }
            if (beef != null && beef.getDistance() <= maxRadius && ctx.canReach(beef)) {
                status = "Looting raw beef";
                ctx.takeGroundItem(beef);
                return ctx.randomDelay(1100, 1400);
            }
        }

        // 11. Engage nearest idle Cow (ensuring reachability)
        if (attackCows || attackCalves) {
            PluginContext.NpcWrapper cow = findTargetCow(ctx);
            if (cow != null) {
                currentTargetNpcIndex = cow.index;
                lastAttackTime = System.currentTimeMillis();
                status = "Attacking " + cow.name;
                ctx.interactNpc(cow, "Attack");
                return ctx.randomDelay(1350, 1650);
            }
        }

        status = "Idle / Scanning";
        return ctx.randomDelay(500, 700);
    }

    @Override
    public void onRenderOverlay(PluginGraphics g) {
        int x = 8;
        int y = 28;
        int w = 165;
        int h = lootCowhides ? 104 : 90;

        g.drawPanel(x, y, w, h, "Cow Killer");

        int lineY = y + 32;
        g.drawString("Status: " + status, x + 8, lineY, RSColors.WHITE, true);
        lineY += 14;

        g.drawString("Runtime: " + getFormattedRuntime(), x + 8, lineY, RSColors.YELLOW, true);
        lineY += 14;

        long runSec = Math.max(1, getRuntimeMs() / 1000);
        int cowsPerHour = (int) ((cowsKilled * 3600L) / runSec);
        g.drawString("Cows: " + cowsKilled + " (" + cowsPerHour + "/hr)", x + 8, lineY, RSColors.GREEN, true);
        lineY += 14;

        double xpGained = bonesBuried * 4.5;
        g.drawString("Bones: " + bonesBuried + " (" + String.format("%.0f", xpGained) + " XP)", x + 8, lineY, RSColors.CYAN, true);
        lineY += 14;

        if (lootCowhides) {
            g.drawString("Cowhides: " + cowhidesLooted, x + 8, lineY, RSColors.GOLD, true);
        }

        // Highlight pasture anchor tile if nearby
        if (anchorX != -1 && anchorY != -1) {
            g.drawTileOverlay(anchorX, anchorY, 0x00ffff, "Pasture");
        }

        // Highlight current combat target tile
        if (currentTargetNpcIndex != -1 && ctx != null) {
            PluginContext.NpcWrapper target = ctx.getNpcByIndex(currentTargetNpcIndex);
            if (target != null && !target.isDead()) {
                g.drawTileOverlay(target.worldX, target.worldY, 0xff3333, target.name);
            }
        }
    }

    public int getCowsKilled() {
        return cowsKilled;
    }

    public int getBonesBuried() {
        return bonesBuried;
    }

    public int getCowhidesLooted() {
        return cowhidesLooted;
    }

    @Override
    public void onChatMessage(int type, String sender, String message) {
        if (message != null && message.toLowerCase().contains("can't reach that")) {
            currentTargetNpcIndex = -1;
            lastAttackTime = 0;
            status = "Target blocked by obstacle";
        }
    }
}
