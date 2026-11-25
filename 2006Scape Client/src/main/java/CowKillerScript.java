import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Automated Cow Killer & Bone Burier Script.
 * Uses Fluent Queries, Collision Reachability, Reactive Events, Al-Kharid Banking, and Waypoint Walking.
 */
public class CowKillerScript extends ClientScript {

    public enum State {
        BANKING, EATING, FIGHTING, LOOTING, BURYING, OPENING_GATE, RETURNING, IDLE
    }

    private static final PluginContext.WorldArea AL_KHARID_TOLL_AREA =
            new PluginContext.WorldArea(3266, 3225, 3269, 3230);

    private static final int[][] TO_TOLL_GATE_WEST = {
            {3250, 3262}, {3255, 3253}, {3260, 3244}, {3264, 3235}, {3266, 3228}
    };
    private static final int[][] TO_ALKHARID_BANK = {
            {3275, 3220}, {3281, 3211}, {3281, 3201}, {3281, 3191}, {3281, 3181}, {3278, 3173}, {3274, 3167}, {3270, 3167}
    };
    private static final int[][] TO_TOLL_GATE_EAST = {
            {3274, 3167}, {3278, 3173}, {3281, 3181}, {3281, 3191}, {3281, 3201}, {3281, 3211}, {3275, 3220}, {3269, 3228}
    };
    private static final int[][] TO_LUMBRIDGE_PASTURE = {
            {3264, 3235}, {3260, 3244}, {3255, 3253}, {3250, 3262}, {3250, 3267}
    };

    private boolean attackCows = true;
    private boolean attackCalves = true;
    private boolean buryBones = true;
    private boolean lootCowhides = true;
    private boolean lootRawBeef = false;
    private boolean autoEatFood = true;
    private boolean autoOpenGates = true;
    private boolean bankLoot = false;
    private boolean withdrawFoodOnBank = false;
    private boolean useSpecialAttack = true;
    private boolean showDebugOverlay = false;
    private int maxRadius = 18;

    private State state = State.IDLE;
    private int anchorX = -1;
    private int anchorY = -1;
    private int cowsKilled = 0;
    private int bonesBuried = 0;
    private int cowhidesLooted = 0;
    private int rawBeefLooted = 0;
    private int combatXpGained = 0;
    private int prayerXpGained = 0;
    private long totalGpValue = 0;
    private int cowhideValue = 0;
    private int beefValue = 0;

    private int lastInventoryCowhideCount = -1;
    private int lastInventoryBeefCount = -1;

    private int currentTargetNpcIndex = -1;
    private long lastAttackTime = 0;
    private boolean bankingActive = false;
    private boolean depositingDone = false;
    private boolean exitedPasture = false;
    private boolean returnedToPastureGate = false;
    private final Map<Integer, Long> unreachableUntil = new HashMap<>();
    private volatile PluginContext.GroundItemWrapper recentDrop = null;
    private volatile long recentDropTime = 0;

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
        list.add(new PluginConfigItem("bankLoot", "Bank at Al-Kharid", "Walk to Al-Kharid Bank when inventory is full", bankLoot));
        list.add(new PluginConfigItem("withdrawFoodOnBank", "Restock Bread at Bank", "Withdraw up to 5 Bread while banking if low on food", withdrawFoodOnBank));
        list.add(new PluginConfigItem("useSpecialAttack", "Use Special Attack", "Activate special attack at 50%+ spec energy", useSpecialAttack));
        list.add(new PluginConfigItem("showDebugOverlay", "Debug Path Overlay", "Draw computed BFS path and toll area markers", showDebugOverlay));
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
        else if ("bankLoot".equals(key)) bankLoot = (Boolean) value;
        else if ("withdrawFoodOnBank".equals(key)) withdrawFoodOnBank = (Boolean) value;
        else if ("useSpecialAttack".equals(key)) useSpecialAttack = (Boolean) value;
        else if ("showDebugOverlay".equals(key)) showDebugOverlay = (Boolean) value;
        else if ("maxRadius".equals(key)) maxRadius = ((Number) value).intValue();
    }

    @Override
    public void onStart(PluginContext ctx) {
        if (ctx != null && ctx.isLoggedIn()) {
            anchorX = ctx.getPlayerX();
            anchorY = ctx.getPlayerY();
        }
        state = State.IDLE;
        cowsKilled = 0;
        bonesBuried = 0;
        cowhidesLooted = 0;
        rawBeefLooted = 0;
        combatXpGained = 0;
        prayerXpGained = 0;
        totalGpValue = 0;
        cowhideValue = 0;
        beefValue = 0;
        lastInventoryCowhideCount = (ctx != null) ? ctx.getInventoryItemCount(ItemID.COWHIDE) : 0;
        lastInventoryBeefCount = (ctx != null) ? ctx.getInventoryItemCount(ItemID.RAW_BEEF) : 0;
        currentTargetNpcIndex = -1;
        lastAttackTime = 0;
        bankingActive = false;
        depositingDone = false;
        exitedPasture = false;
        returnedToPastureGate = false;
        unreachableUntil.clear();
        recentDrop = null;
        recentDropTime = 0;
        status = "Started";
        if (ctx != null) {
            ctx.sendClientMessage("Cow Killer started! Anchor tile: (" + anchorX + ", " + anchorY + ")");
        }
    }

    @Override
    public void onStop() {
        currentTargetNpcIndex = -1;
        lastAttackTime = 0;
        if (ctx != null) {
            ctx.sendClientMessage("Cow Killer stopped. Cows killed: " + cowsKilled + ", Bones buried: " + bonesBuried + ", Cowhides: " + cowhidesLooted);
        }
    }

    @Override
    public void onPlayerDeath() {
        currentTargetNpcIndex = -1;
        lastAttackTime = 0;
        bankingActive = false;
        depositingDone = false;
        exitedPasture = false;
        returnedToPastureGate = false;
        state = State.IDLE;
        status = "Died - resetting";
        clearWait();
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
        long now = System.currentTimeMillis();
        return ctx.npcs()
                .attackable()
                .within(maxRadius)
                .hasAction("Attack")
                .filter(npc -> {
                    Long blockedUntil = unreachableUntil.get(npc.index);
                    if (blockedUntil != null && now < blockedUntil) return false;
                    String lower = npc.name.toLowerCase();
                    if (lower.contains("dairy cow")) return false;
                    return (attackCalves && lower.contains("calf"))
                            || (attackCows && (lower.equals("cow") || lower.startsWith("cow ")));
                })
                .reachable()
                .hasLineOfSight()
                .nearest();
    }

    private PluginContext.InventoryItemWrapper findFoodItem(PluginContext ctx) {
        PluginContext.InventoryItemWrapper edible = ctx.inventory().hasAction("Eat").first();
        if (edible != null) return edible;
        return ctx.inventory()
                .named("meat", "shrimp", "trout", "salmon", "tuna", "lobster", "bread", "cake", "pie", "stew")
                .first();
    }

    private int passAlKharidTollGate() {
        if (ctx.getDialogueOptionCount() > 0) {
            status = "Paying Al-Kharid toll";
            if (!ctx.selectDialogueOption("pay")) {
                ctx.selectDialogueOption(0);
            }
            return ctx.randomDelay(900, 1200);
        }
        int px = ctx.getPlayerX();
        if (!ctx.isInArea(AL_KHARID_TOLL_AREA)) {
            status = "Approaching toll gate";
            ctx.walkToSmart(px <= 3267 ? 3267 : 3268, 3228);
            return ctx.randomDelay(900, 1300);
        }
        final boolean onWestSide = px <= 3267;
        PluginContext.NpcWrapper guard = ctx.npcs()
                .named("Border Guard")
                .hasAction("Talk-to")
                .within(8)
                .filter(g -> onWestSide ? g.worldX <= 3267 : g.worldX >= 3268)
                .reachable()
                .nearest();
        if (guard == null) {
            guard = ctx.npcs()
                    .named("Border Guard")
                    .hasAction("Talk-to")
                    .within(8)
                    .filter(g -> onWestSide ? g.worldX <= 3267 : g.worldX >= 3268)
                    .nearest();
        }
        if (guard != null) {
            status = "Talking to Border Guard";
            ctx.interactNpc(guard, "Talk-to");
            return ctx.randomDelay(1100, 1500);
        }
        return ctx.randomDelay(700, 1000);
    }

    private int handlePastureGateIfClosed() {
        if (autoOpenGates && hasElapsed("gateOpen", 4000) && !ctx.isAnyGateOpenNearby(5)) {
            PluginContext.SceneObjectWrapper gate = ctx.objects(8)
                    .named("Gate")
                    .hasAction("Open")
                    .within(4)
                    .filter(g -> !PluginContext.isOpenGateOrDoor(g))
                    .nearest();
            if (gate != null) {
                status = "Opening " + gate.name;
                markTimer("gateOpen");
                ctx.interactObject(gate, "Open");
                return ctx.randomDelay(1400, 1700);
            }
        }
        return -1;
    }

    private int handleBanking() {
        state = State.BANKING;
        int px = ctx.getPlayerX();
        int py = ctx.getPlayerY();
        if (!depositingDone) {
            if (px <= 3267) {
                if (!exitedPasture) {
                    if (px <= 3251) {
                        exitedPasture = true;
                    } else {
                        if (!ctx.isAt(3254, 3267, 3)) {
                            status = "Walking to pasture gate";
                            ctx.walkToSmart(3254, 3267);
                            return ctx.randomDelay(1000, 1400);
                        }
                        int gateDelay = handlePastureGateIfClosed();
                        if (gateDelay > 0) return gateDelay;
                        status = "Exiting pasture gate";
                        ctx.walkToSmart(3250, 3267);
                        return ctx.randomDelay(1000, 1400);
                    }
                }
                if (ctx.walkPath(2, TO_TOLL_GATE_WEST)) {
                    status = "Walking to Al-Kharid gate";
                    return ctx.randomDelay(1000, 1400);
                }
                return passAlKharidTollGate();
            }
            exitedPasture = true;
            if (ctx.walkPath(4, TO_ALKHARID_BANK)) {
                status = "Walking to Al-Kharid bank";
                return ctx.randomDelay(1000, 1400);
            }
            if (!ctx.isBankOpen()) {
                status = "Opening Al-Kharid bank";
                ctx.openNearestBank();
                return waitUntil(ctx::isBankOpen, 3000);
            }
            status = "Depositing cowhides";
            ctx.depositAllExcept("Coins", "Bread", "Cooked meat", "Trout", "Salmon", "Lobster");
            PluginContext.InventoryItemWrapper coins = ctx.inventory().id(ItemID.COINS_995).first();
            int coinCount = coins != null ? coins.amount : 0;
            int neededCoins = 20 - coinCount;
            if (neededCoins > 0 && ctx.getBankItemCount(ItemID.COINS_995) >= neededCoins) {
                ctx.withdrawItem(ItemID.COINS_995, neededCoins);
                return ctx.randomDelay(600, 900);
            }
            if (withdrawFoodOnBank && ctx.inventory().hasAction("Eat").count() < 5 && ctx.hasBankItem(ItemID.BREAD)) {
                ctx.withdrawItem(ItemID.BREAD, 5);
            }
            ctx.closeBank();
            depositingDone = true;
            return ctx.randomDelay(800, 1100);
        }

        // Returning from Al-Kharid Bank to Lumbridge Pasture
        if (px >= 3268) {
            if (ctx.walkPath(2, TO_TOLL_GATE_EAST)) {
                status = "Returning to toll gate";
                return ctx.randomDelay(1000, 1400);
            }
            return passAlKharidTollGate();
        }
        if (!returnedToPastureGate) {
            if (ctx.isAt(3250, 3267, 3) || px <= 3251) {
                returnedToPastureGate = true;
            } else if (ctx.walkPath(2, TO_LUMBRIDGE_PASTURE)) {
                status = "Returning to pasture gate";
                return ctx.randomDelay(1000, 1400);
            } else {
                returnedToPastureGate = true;
            }
        }
        if (ctx.isAt(3253, 3267, 4)) {
            int gateDelay = handlePastureGateIfClosed();
            if (gateDelay > 0) return gateDelay;
        }
        if (!ctx.isAt(anchorX, anchorY, maxRadius) || px <= 3252) {
            status = "Entering pasture";
            ctx.walkToSmart(anchorX, anchorY);
            return ctx.randomDelay(1200, 1600);
        }
        bankingActive = false;
        depositingDone = false;
        exitedPasture = false;
        returnedToPastureGate = false;
        returnedToPastureGate = false;
        state = State.IDLE;
        return ctx.randomDelay(500, 700);
    }

    @Override
    public int loop() {
        if (!ctx.isLoggedIn()) {
            status = "Waiting for login";
            return 1000;
        }

        if (ctx.canContinueDialogue()) {
            status = "Continuing dialogue";
            ctx.continueDialogue();
            return ctx.randomDelay(600, 900);
        }

        ctx.ensureRunEnabled(25);

        if (isStuck(20_000)) {
            status = "Watchdog: recovering";
            clearWait();
            currentTargetNpcIndex = -1;
            unreachableUntil.clear();
            resetWatchdog();
        }

        if (useSpecialAttack && state == State.FIGHTING && ctx.getSpecialEnergy() >= 50 && !ctx.isSpecialAttackActive()) {
            ctx.setSpecialAttack(true);
        }

        // Initialize anchor if not set
        if (anchorX == -1 || anchorY == -1) {
            anchorX = ctx.getPlayerX();
            anchorY = ctx.getPlayerY();
        }

        // Track inventory cowhide and beef count gains + GP value
        int currentCowhides = ctx.getInventoryItemCount(ItemID.COWHIDE);
        if (lastInventoryCowhideCount != -1 && currentCowhides > lastInventoryCowhideCount) {
            int gained = currentCowhides - lastInventoryCowhideCount;
            cowhidesLooted += gained;
            totalGpValue += (long) gained * Math.max(1, cowhideValue);
        }
        lastInventoryCowhideCount = currentCowhides;

        int currentBeef = ctx.getInventoryItemCount(ItemID.RAW_BEEF);
        if (lastInventoryBeefCount != -1 && currentBeef > lastInventoryBeefCount) {
            int gained = currentBeef - lastInventoryBeefCount;
            rawBeefLooted += gained;
            totalGpValue += (long) gained * Math.max(1, beefValue);
        }
        lastInventoryBeefCount = currentBeef;

        // 0. Handle Banking State Machine when enabled and inventory full (or low HP out of food)
        if (bankLoot && !bankingActive && ctx.isInventoryFull()) {
            bankingActive = true;
            depositingDone = false;
            exitedPasture = false;
        }
        if (bankingActive) {
            return handleBanking();
        }

        // 1. Auto-Eat Food if HP is below 50% (with low-HP safety check)
        if (autoEatFood) {
            int hpPct = ctx.getPlayerHpPercent();
            if (hpPct < 50) {
                PluginContext.InventoryItemWrapper food = ctx.findFood();
                if (food != null) {
                    state = State.EATING;
                    status = "Eating " + food.name;
                    ctx.interactInventoryItem(food.slot, "Eat");
                    return ctx.randomDelay(1100, 1350);
                } else if (hpPct < 25) {
                    if (bankLoot) {
                        bankingActive = true;
                        depositingDone = false;
                        return handleBanking();
                    }
                    status = "Low HP & out of food!";
                    ctx.sendClientMessage("Cow Killer stopped safely: HP < 25% and out of food.");
                    return -1;
                }
            }
        }

        // 2. Maintain active combat target lock
        if (isEngagedWithTarget(ctx)) {
            state = State.FIGHTING;
            PluginContext.NpcWrapper target = ctx.getNpcByIndex(currentTargetNpcIndex);
            if (target != null && target.maxHealth > 0) {
                status = "Fighting " + target.name + " (" + target.currentHealth + "/" + target.maxHealth + " HP)";
            } else {
                status = "Fighting Cow";
            }
            return ctx.randomDelay(550, 700);
        }

        // 3. Quick-loot fresh drops directly under feet before engaging new attackers
        if (!ctx.isInventoryFull()) {
            PluginContext.GroundItemWrapper underFoot = null;
            if (recentDrop != null && (System.currentTimeMillis() - recentDropTime) < 5000) {
                underFoot = recentDrop;
                recentDrop = null;
            } else if (lootCowhides) {
                underFoot = ctx.groundItems()
                        .within(1)
                        .filter(i -> i.id == ItemID.COWHIDE || i.name.toLowerCase().contains("cowhide") || i.name.toLowerCase().contains("cow hide"))
                        .reachable()
                        .nearest();
            }
            if (underFoot != null && underFoot.getDistance() <= 1 && ctx.canReach(underFoot)) {
                state = State.LOOTING;
                status = "Looting nearby " + underFoot.name;
                ctx.takeGroundItem(underFoot);
                return ctx.randomDelay(900, 1200);
            }
        }

        // 4. Retaliate against any Cow attacking player
        PluginContext.NpcWrapper attacker = ctx.getNpcAttackingPlayer();
        if (attacker != null && !attacker.isDead() && hasAction(attacker, "Attack") && attacker.name.toLowerCase().contains("cow")) {
            state = State.FIGHTING;
            currentTargetNpcIndex = attacker.index;
            lastAttackTime = System.currentTimeMillis();
            status = "Fighting " + attacker.name;
            ctx.interactNpc(attacker, "Attack");
            return ctx.randomDelay(900, 1150);
        }

        // 5. Open closed pasture gate OR step through an already-open gate if cows are blocked by fence
        if (autoOpenGates && hasElapsed("gateOpen", 4000)) {
            boolean needsGate = !ctx.canReach(anchorX, anchorY, maxRadius, false);
            if (!needsGate) {
                PluginContext.NpcWrapper testCow = findTargetCow(ctx);
                needsGate = (testCow == null && ctx.npcs().named("Cow").attackable().exists());
            }
            if (needsGate) {
                if (!ctx.isAnyGateOpenNearby(5)) {
                    state = State.OPENING_GATE;
                    int gateDelay = handlePastureGateIfClosed();
                    if (gateDelay > 0) return gateDelay;
                } else {
                    PluginContext.SceneObjectWrapper openGate = ctx.objects(15)
                            .named("Gate")
                            .filter(PluginContext::isOpenGateOrDoor)
                            .nearest();
                    if (openGate != null && openGate.getDistance() > 1) {
                        state = State.RETURNING;
                        status = "Stepping through open gate";
                        ctx.walkToSmart(openGate.worldX, openGate.worldY);
                        return ctx.randomDelay(1200, 1600);
                    }
                }
            }
        }

        // 6. Return to anchor tile if out of range
        if (!ctx.isAt(anchorX, anchorY, maxRadius)) {
            state = State.RETURNING;
            status = "Returning to pasture";
            ctx.walkToSmart(anchorX, anchorY);
            return ctx.randomDelay(1600, 2000);
        }

        // 7. Bury bones in inventory if enabled
        if (buryBones) {
            PluginContext.InventoryItemWrapper boneItem = ctx.inventory()
                    .filter(i -> i.id == ItemID.BONES || i.name.toLowerCase().contains("bone"))
                    .first();
            if (boneItem != null) {
                state = State.BURYING;
                status = "Burying bones";
                ctx.buryInventoryItem(boneItem.slot);
                bonesBuried++;
                return ctx.randomDelay(850, 1100);
            }
        }

        // 8. Loot ground bones (Item ID 526 / ItemID.BONES)
        if (buryBones && !ctx.isInventoryFull()) {
            PluginContext.GroundItemWrapper bones = ctx.groundItems()
                    .within(maxRadius)
                    .filter(i -> i.id == ItemID.BONES || i.name.toLowerCase().contains("bone"))
                    .reachable()
                    .nearest();
            if (bones != null) {
                state = State.LOOTING;
                status = "Looting bones";
                ctx.takeGroundItem(bones);
                return ctx.randomDelay(1100, 1400);
            }
        }

        // 9. Loot ground cowhide (Item ID 1739 / ItemID.COWHIDE)
        if (lootCowhides && !ctx.isInventoryFull()) {
            PluginContext.GroundItemWrapper hide = ctx.groundItems()
                    .within(maxRadius)
                    .filter(i -> i.id == ItemID.COWHIDE || i.name.toLowerCase().contains("cowhide") || i.name.toLowerCase().contains("cow hide"))
                    .reachable()
                    .nearest();
            if (hide != null) {
                state = State.LOOTING;
                cowhideValue = Math.max(cowhideValue, hide.value);
                status = "Looting cowhide";
                ctx.takeGroundItem(hide);
                return ctx.randomDelay(1100, 1400);
            }
        }

        // 10. Loot ground raw beef if enabled (Item ID 2132 / ItemID.RAW_BEEF)
        if (lootRawBeef && !ctx.isInventoryFull()) {
            PluginContext.GroundItemWrapper beef = ctx.groundItems()
                    .within(maxRadius)
                    .filter(i -> i.id == ItemID.RAW_BEEF || i.name.toLowerCase().contains("beef"))
                    .reachable()
                    .nearest();
            if (beef != null) {
                state = State.LOOTING;
                beefValue = Math.max(beefValue, beef.value);
                status = "Looting raw beef";
                ctx.takeGroundItem(beef);
                return ctx.randomDelay(1100, 1400);
            }
        }

        // 11. Engage nearest idle Cow (ensuring reachability)
        if (attackCows || attackCalves) {
            PluginContext.NpcWrapper cow = findTargetCow(ctx);
            if (cow != null) {
                state = State.FIGHTING;
                currentTargetNpcIndex = cow.index;
                lastAttackTime = System.currentTimeMillis();
                status = "Attacking " + cow.name;
                ctx.interactNpc(cow, "Attack");
                return ctx.randomDelay(1350, 1650);
            }
        }

        state = State.IDLE;
        status = "Idle / Scanning";
        return ctx.randomDelay(500, 700);
    }

    @Override
    public void onRenderOverlay(PluginGraphics g) {
        int x = 8;
        int y = 28;
        int w = 210;
        int h = 90 + (buryBones ? 14 : 0) + (lootCowhides ? 14 : 0);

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

        int xpPerHour = (int) ((combatXpGained * 3600L) / runSec);
        g.drawString("Combat XP: " + formatCompactNumber(combatXpGained) + " (" + formatCompactNumber(xpPerHour) + "/hr)", x + 8, lineY, RSColors.GOLD, true);

        if (buryBones) {
            lineY += 14;
            int prayerXpPerHour = (int) ((prayerXpGained * 3600L) / runSec);
            g.drawString("Bones: " + bonesBuried + " (" + formatCompactNumber(prayerXpGained) + " XP, " + formatCompactNumber(prayerXpPerHour) + "/hr)", x + 8, lineY, RSColors.CYAN, true);
        }

        if (lootCowhides) {
            lineY += 14;
            int gpPerHour = (int) ((totalGpValue * 3600L) / runSec);
            g.drawString("Hides: " + cowhidesLooted + " (" + formatCompactNumber(totalGpValue) + " gp, " + formatCompactNumber(gpPerHour) + "/hr)", x + 8, lineY, RSColors.GOLD, true);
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

        if (showDebugOverlay && ctx != null) {
            g.drawAreaOverlay(AL_KHARID_TOLL_AREA, 0x00ff00, "Toll");
            g.drawPathOverlay(ctx.getLastComputedPath(), 0x00ffff);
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
            if (currentTargetNpcIndex != -1) {
                unreachableUntil.put(currentTargetNpcIndex, System.currentTimeMillis() + 8000L);
            }
            currentTargetNpcIndex = -1;
            lastAttackTime = 0;
            status = "Target blocked by obstacle";
        }
    }

    @Override
    public void onXpGained(int skillId, int deltaXp) {
        if (SkillID.isCombatSkill(skillId)) {
            combatXpGained += deltaXp;
        } else if (skillId == SkillID.PRAYER) {
            prayerXpGained += deltaXp;
        }
    }

    @Override
    public void onAnimationChanged(int animId) {
        if (animId > 0 && currentTargetNpcIndex != -1) {
            lastAttackTime = System.currentTimeMillis();
        }
    }

    @Override
    public void onGroundItemSpawned(PluginContext.GroundItemWrapper item) {
        if (item == null || ctx == null) return;
        if (item.id == ItemID.COWHIDE) {
            cowhideValue = Math.max(cowhideValue, item.value);
        } else if (item.id == ItemID.RAW_BEEF) {
            beefValue = Math.max(beefValue, item.value);
        }
        boolean wanted = (lootCowhides && item.id == ItemID.COWHIDE)
                || (buryBones && item.id == ItemID.BONES)
                || (lootRawBeef && item.id == ItemID.RAW_BEEF);
        if (wanted && item.getDistance() <= 1 && ctx.canReach(item)) {
            recentDrop = item;
            recentDropTime = System.currentTimeMillis();
        }
    }

    public State getState() {
        return state;
    }
}
