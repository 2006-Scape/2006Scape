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
        list.add(new PluginConfigItem("buryBones", "Bury Bones", "Bury bones in inventory", buryBones));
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
        lastInventoryFeatherCount = (ctx != null) ? ctx.getInventoryItemCount(314) : 0;
        status = "Started";
        if (ctx != null) {
            ctx.sendClientMessage("Chicken Feather Farmer started! Anchor: (" + anchorX + ", " + anchorY + ")");
        }
    }

    @Override
    public void onStop() {
        if (ctx != null) {
            ctx.sendClientMessage("Chicken Feather Farmer stopped. Feathers looted: " + feathersLooted);
        }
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
        int currentFeathers = ctx.getInventoryItemCount(314);
        if (lastInventoryFeatherCount != -1 && currentFeathers > lastInventoryFeatherCount) {
            feathersLooted += (currentFeathers - lastInventoryFeatherCount);
        }
        lastInventoryFeatherCount = currentFeathers;

        // 1. Check distance to starting anchor
        int distToAnchor = ctx.distanceTo(anchorX, anchorY);
        if (distToAnchor > maxRadius) {
            status = "Returning to coop";
            ctx.walkTo(anchorX, anchorY);
            return 1800;
        }

        // 2. Open nearby closed coop gate or door if blocked
        if (autoOpenGates) {
            PluginContext.SceneObjectWrapper gate = ctx.findNearestObject("Gate", "Door");
            if (gate != null && gate.getDistance() <= 2) {
                for (String act : gate.actions) {
                    if ("Open".equalsIgnoreCase(act)) {
                        status = "Opening " + gate.name;
                        ctx.interactObject(gate, "Open");
                        return 1200;
                    }
                }
            }
        }

        // 3. Bury bones if enabled
        if (buryBones) {
            for (PluginContext.InventoryItemWrapper item : ctx.getInventoryItems()) {
                if (item.name.toLowerCase().contains("bones")) {
                    status = "Burying bones";
                    ctx.buryInventoryItem(item.slot);
                    bonesBuried++;
                    return 800;
                }
            }
        }

        // 4. Loot nearby feathers (Item ID 314)
        if (lootFeathers) {
            PluginContext.GroundItemWrapper feather = ctx.findNearestGroundItem("Feather");
            if (feather != null && feather.getDistance() <= maxRadius) {
                status = "Looting feather (" + feather.amount + ")";
                ctx.takeGroundItem(feather);
                return 1200;
            }
        }

        // 5. Loot raw chicken if enabled
        if (lootRawChicken && !ctx.isInventoryFull()) {
            PluginContext.GroundItemWrapper meat = ctx.findNearestGroundItem("Raw chicken");
            if (meat != null && meat.getDistance() <= maxRadius) {
                status = "Looting raw chicken";
                ctx.takeGroundItem(meat);
                return 1200;
            }
        }

        // 6. Combat / Attacking chickens
        if (attackChickens) {
            PluginContext.NpcWrapper currentTarget = ctx.getPlayerInteractingNpc();
            if (currentTarget != null && currentTarget.name.toLowerCase().contains("chicken") && !currentTarget.isDead()) {
                status = "Fighting chicken";
                return 600;
            }

            PluginContext.NpcWrapper attacker = ctx.getNpcAttackingPlayer();
            if (attacker != null && attacker.name.toLowerCase().contains("chicken") && !attacker.isDead()) {
                if (currentTarget == null || currentTarget.index != attacker.index) {
                    status = "Retaliating against chicken";
                    ctx.interactNpc(attacker, "Attack");
                    return 1200;
                } else {
                    status = "Fighting chicken";
                    return 600;
                }
            }

            // Not currently fighting a living chicken. Attack the nearest idle chicken.
            PluginContext.NpcWrapper chicken = ctx.findNearestAttackableNpc("Chicken");
            if (chicken != null && chicken.getDistance() <= maxRadius) {
                status = "Attacking chicken";
                ctx.interactNpc(chicken, "Attack");
                chickensAttacked++;
                return 1800;
            }
        }

        status = "Idle / Scanning";
        return 600;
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
}
