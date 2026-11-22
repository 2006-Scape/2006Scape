import java.util.ArrayList;
import java.util.List;

/**
 * Automated Chicken Coop Feather Farmer Script.
 * Automates feather looting, chicken combat, bone burying, and coop gate navigation.
 */
public class ChickenFeatherFarmerScript extends ClientScript {

    private boolean lootFeathers = true;
    private boolean attackChickens = true;
    private boolean buryBones = true;
    private boolean lootRawChicken = false;
    private boolean autoOpenGates = true;
    private int maxRadius = 15;

    private int anchorX = -1;
    private int anchorY = -1;
    private int feathersLooted = 0;
    private int bonesBuried = 0;
    private int chickensAttacked = 0;
    private int lastInventoryFeatherCount = -1;

    private int currentTargetNpcIndex = -1;
    private long lastAttackTime = 0;
    private long lastGateOpenTime = 0;

    @Override
    public String getName() {
        return "Chicken Feather Farmer";
    }

    @Override
    public String getDescription() {
        return "Automatically loots feathers, attacks chickens, and buries bones in chicken coops.";
    }

    @Override
    public String getAuthor() {
        return "2006Scape";
    }

    @Override
    public List<PluginConfigItem> getConfigItems() {
        List<PluginConfigItem> list = new ArrayList<>();
        list.add(new PluginConfigItem("lootFeathers", "Loot Feathers", "Pick up ground feathers", lootFeathers));
        list.add(new PluginConfigItem("attackChickens", "Attack Chickens", "Attack nearby idle chickens", attackChickens));
        list.add(new PluginConfigItem("buryBones", "Bury Bones", "Pick up and bury bones", buryBones));
        list.add(new PluginConfigItem("lootRawChicken", "Loot Raw Chicken", "Pick up raw chicken meat", lootRawChicken));
        list.add(new PluginConfigItem("autoOpenGates", "Open Gates", "Automatically open closed coop gates", autoOpenGates));
        list.add(new PluginConfigItem("maxRadius", "Max Radius", "Max distance from starting tile", maxRadius, 5, 30));
        return list;
    }

    @Override
    public void onConfigChanged(String key, Object value) {
        if ("lootFeathers".equals(key)) lootFeathers = (Boolean) value;
        else if ("attackChickens".equals(key)) attackChickens = (Boolean) value;
        else if ("buryBones".equals(key)) buryBones = (Boolean) value;
        else if ("lootRawChicken".equals(key)) lootRawChicken = (Boolean) value;
        else if ("autoOpenGates".equals(key)) autoOpenGates = (Boolean) value;
        else if ("maxRadius".equals(key)) maxRadius = ((Number) value).intValue();
    }

    @Override
    public void onStart(PluginContext ctx) {
        if (ctx != null && ctx.isLoggedIn()) {
            anchorX = ctx.getPlayerX();
            anchorY = ctx.getPlayerY();
        }
        feathersLooted = 0;
        bonesBuried = 0;
        chickensAttacked = 0;
        lastInventoryFeatherCount = (ctx != null) ? ctx.getInventoryItemCount(ItemID.FEATHER) : 0;
        currentTargetNpcIndex = -1;
        lastAttackTime = 0;
        lastGateOpenTime = 0;
        status = "Started";
        if (ctx != null) {
            ctx.sendClientMessage("Chicken Feather Farmer started! Anchor: (" + anchorX + ", " + anchorY + ")");
        }
    }

    @Override
    public void onStop() {
        currentTargetNpcIndex = -1;
        lastAttackTime = 0;
        lastGateOpenTime = 0;
        if (ctx != null) {
            ctx.sendClientMessage("Chicken Feather Farmer stopped. Feathers looted: " + feathersLooted);
        }
    }

    private boolean isEngagedWithTarget(PluginContext ctx) {
        if (currentTargetNpcIndex == -1) return false;
        PluginContext.NpcWrapper target = ctx.getNpcByIndex(currentTargetNpcIndex);
        if (target == null || target.isDead()) {
            if (target != null && target.isDead()) {
                chickensAttacked++;
            } else if (lastAttackTime > 0 && (System.currentTimeMillis() - lastAttackTime) > 1200) {
                chickensAttacked++;
            }
            currentTargetNpcIndex = -1;
            lastAttackTime = 0;
            return false;
        }

        // Target wandered too far out of range
        if (target.getDistance() > (maxRadius + 5)) {
            currentTargetNpcIndex = -1;
            lastAttackTime = 0;
            return false;
        }

        long elapsed = System.currentTimeMillis() - lastAttackTime;
        // In combat: target is attacking player, player is interacting with target, or within 4000ms of attack initiation
        if (target.isAttackingPlayer || ctx.getPlayerInteractingIndex() == currentTargetNpcIndex || elapsed < 4000) {
            return true;
        }

        currentTargetNpcIndex = -1;
        lastAttackTime = 0;
        return false;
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

        // Track feather count changes in inventory
        int currentFeathers = ctx.getInventoryItemCount(ItemID.FEATHER);
        if (lastInventoryFeatherCount != -1 && currentFeathers > lastInventoryFeatherCount) {
            feathersLooted += (currentFeathers - lastInventoryFeatherCount);
        }
        lastInventoryFeatherCount = currentFeathers;

        // 1. Maintain active combat target lock - do NOT switch targets or interrupt combat!
        if (attackChickens && isEngagedWithTarget(ctx)) {
            status = "Fighting chicken";
            return ctx.randomDelay(550, 700);
        }

        // 2. Quick-loot feathers directly under feet before retaliating against new attackers
        if (lootFeathers && (!ctx.isInventoryFull() || ctx.hasInventoryItem(ItemID.FEATHER) || ctx.hasInventoryItem("Feather"))) {
            PluginContext.GroundItemWrapper underFoot = ctx.findNearestGroundItem("Feather", "feathers");
            if (underFoot == null) {
                underFoot = ctx.findNearestGroundItemById(ItemID.FEATHER);
            }
            if (underFoot != null && underFoot.getDistance() <= 1 && ctx.canReach(underFoot)) {
                status = "Looting nearby feather (" + underFoot.amount + ")";
                ctx.takeGroundItem(underFoot);
                return ctx.randomDelay(900, 1200);
            }
        }

        // 3. Retaliate against any chicken attacking player
        if (attackChickens) {
            PluginContext.NpcWrapper attacker = ctx.getNpcAttackingPlayer();
            if (attacker != null && attacker.name.toLowerCase().contains("chicken") && !attacker.isDead()) {
                currentTargetNpcIndex = attacker.index;
                lastAttackTime = System.currentTimeMillis();
                status = "Fighting chicken";
                ctx.interactNpc(attacker, "Attack");
                return ctx.randomDelay(900, 1150);
            }
        }

        // 4. Open nearby closed coop gate if needed to enter coop / reach anchor
        // Guard: Strictly target "Gate" (not house doors), and do NOT open if ANY gate is already open nearby.
        if (autoOpenGates && (System.currentTimeMillis() - lastGateOpenTime > 4000)) {
            if (!ctx.isAnyGateOpenNearby(5)) {
                boolean needsGate = !ctx.canReach(anchorX, anchorY, maxRadius, false);
                if (!needsGate) {
                    PluginContext.NpcWrapper testChicken = ctx.findNearestAttackableNpc("Chicken");
                    needsGate = (testChicken != null && (!ctx.canReach(testChicken) || !ctx.hasLineOfSight(testChicken)));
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

        // 5. Return to anchor tile if out of range
        int distToAnchor = ctx.distanceTo(anchorX, anchorY);
        if (distToAnchor > maxRadius) {
            status = "Returning to coop";
            ctx.walkTo(anchorX, anchorY);
            return ctx.randomDelay(1600, 2000);
        }

        // 6. Bury bones in inventory if enabled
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

        // 7. Loot ground feathers (Item ID 314 / ItemID.FEATHER)
        if (lootFeathers && (!ctx.isInventoryFull() || ctx.hasInventoryItem(ItemID.FEATHER) || ctx.hasInventoryItem("Feather"))) {
            PluginContext.GroundItemWrapper feather = ctx.findNearestGroundItem("Feather", "feathers");
            if (feather == null) {
                feather = ctx.findNearestGroundItemById(ItemID.FEATHER);
            }
            if (feather != null && feather.getDistance() <= maxRadius && ctx.canReach(feather)) {
                status = "Looting feather (" + feather.amount + ")";
                ctx.takeGroundItem(feather);
                return ctx.randomDelay(1100, 1400);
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

        // 9. Loot raw chicken if enabled
        if (lootRawChicken && !ctx.isInventoryFull()) {
            PluginContext.GroundItemWrapper meat = ctx.findNearestGroundItem("Raw chicken");
            if (meat == null) {
                meat = ctx.findNearestGroundItemById(ItemID.RAW_CHICKEN);
            }
            if (meat != null && meat.getDistance() <= maxRadius && ctx.canReach(meat)) {
                status = "Looting raw chicken";
                ctx.takeGroundItem(meat);
                return ctx.randomDelay(1100, 1400);
            }
        }

        // 10. Engage nearest idle chicken (ensuring path reachability and line of sight)
        if (attackChickens) {
            List<PluginContext.NpcWrapper> npcs = ctx.getNpcs();
            for (PluginContext.NpcWrapper chicken : npcs) {
                if (chicken.isDead() || chicken.isUnderAttackByOther()) continue;
                if (!chicken.name.equalsIgnoreCase("Chicken") && !chicken.name.toLowerCase().contains("chicken")) continue;
                if (chicken.getDistance() > maxRadius) continue;
                if (!ctx.canReach(chicken)) continue;
                if (!ctx.hasLineOfSight(chicken)) continue;

                currentTargetNpcIndex = chicken.index;
                lastAttackTime = System.currentTimeMillis();
                status = "Attacking chicken";
                ctx.interactNpc(chicken, "Attack");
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
        int w = 155;
        int h = 90;

        g.drawPanel(x, y, w, h, "Feather Farmer");

        int lineY = y + 32;
        g.drawString("Status: " + status, x + 8, lineY, RSColors.WHITE, true);
        lineY += 14;

        g.drawString("Runtime: " + getFormattedRuntime(), x + 8, lineY, RSColors.YELLOW, true);
        lineY += 14;

        long runSec = Math.max(1, getRuntimeMs() / 1000);
        int feathersPerHour = (int) ((feathersLooted * 3600L) / runSec);
        g.drawString("Feathers: " + feathersLooted + " (" + feathersPerHour + "/hr)", x + 8, lineY, RSColors.GREEN, true);
        lineY += 14;

        g.drawString("Chickens: " + chickensAttacked + " | Bones: " + bonesBuried, x + 8, lineY, RSColors.CYAN, true);

        // Highlight anchor tile if near
        if (anchorX != -1 && anchorY != -1) {
            g.drawTileOverlay(anchorX, anchorY, 0x00ffff, "Anchor");
        }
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
