import java.util.List;

/**
 * In-game Canvas UI for Tab 7 and the 3D Viewport Interactive Modal.
 * Works identically across Desktop (Fixed & Modern) and Android (Fixed & Modern).
 */
public class PluginPanelUI {

    private static boolean modalOpen = false;
    private static int currentModalTab = 0; // 0: Plugins, 1: Scripts, 2: Config
    private static Object configTarget = null; // ClientPlugin or ClientScript currently being configured
    private static int scrollOffset = 0;

    public static boolean isModalOpen() {
        return modalOpen;
    }

    public static void openModal(int tab) {
        modalOpen = true;
        currentModalTab = tab;
        scrollOffset = 0;
    }

    public static void closeModal() {
        modalOpen = false;
        configTarget = null;
    }

    // =========================================================================
    // Tab 7 (QoL & Plugins) Rendering and Click Handling
    // =========================================================================

    public static void drawTab7(Game game) {
        PluginManager pm = PluginManager.get();
        if (pm == null) return;

        try {
            int centerX = 95;
            int currentY = 8;
            int textTop = 14;
            int textBottom = 29;

            // 1. "PLUGINS & SCRIPTS" (Opens Viewport Modal)
            game.drawButton(modalOpen, centerX - 73, currentY, 146);
            game.aTextDrawingArea_1271.textCenterShadow(0x00ffff, centerX, "PLUGIN HUB", currentY + textTop, true);
            game.aTextDrawingArea_1271.textCenterShadow(RSColors.YELLOW, centerX, "[Open Modal]", currentY + textBottom, true);
            currentY += 38;

            // 2. Menu Entry Swapper Quick Toggle
            ClientPlugin swapper = null;
            for (ClientPlugin p : pm.getPlugins()) {
                if (p instanceof MenuEntrySwapperPlugin) {
                    swapper = p;
                    break;
                }
            }
            boolean swapperOn = swapper != null && swapper.isEnabled();
            game.drawButton(swapperOn, centerX - 73, currentY, 146);
            game.aTextDrawingArea_1271.textCenterShadow(RSColors.WHITE, centerX, "Menu Swapper", currentY + textTop, true);
            game.aTextDrawingArea_1271.textCenterShadow(swapperOn ? RSColors.GREEN : RSColors.RED, centerX, swapperOn ? "ENABLED" : "DISABLED", currentY + textBottom, true);
            currentY += 38;

            // 3. Feather Farmer Quick Toggle
            ClientScript farmer = null;
            for (ClientScript s : pm.getScripts()) {
                if (s instanceof ChickenFeatherFarmerScript) {
                    farmer = s;
                    break;
                }
            }
            boolean farmerRunning = farmer != null && farmer.isRunning();
            game.drawButton(farmerRunning, centerX - 73, currentY, 146);
            game.aTextDrawingArea_1271.textCenterShadow(RSColors.WHITE, centerX, "Feather Farmer", currentY + textTop, true);
            game.aTextDrawingArea_1271.textCenterShadow(farmerRunning ? RSColors.GREEN : RSColors.RED, centerX, farmerRunning ? "RUNNING" : "STOPPED", currentY + textBottom, true);
            currentY += 38;

            // 4. Always Visible Player Names
            game.drawButton(game.customSettingVisiblePlayerNames, centerX - 73, currentY, 146);
            game.aTextDrawingArea_1271.textCenterShadow(RSColors.YELLOW, centerX, "player names", currentY + 22, true);
            currentY += 38;

            // 5. Draw Distance
            game.drawButton(true, centerX - 73, currentY, 146);
            game.aTextDrawingArea_1271.textCenterShadow(RSColors.YELLOW, centerX, "draw distance", currentY + textTop, true);
            game.aTextDrawingArea_1271.textCenterShadow(RSColors.WHITE, centerX, WorldController.drawDistance + " tiles", currentY + textBottom, true);
            currentY += 38;

            // 6. Experience Tracker Info
            game.drawButton(game.customSettingShowExperiencePerHour, centerX - 73, currentY, 146);
            game.aTextDrawingArea_1271.textCenterShadow(RSColors.YELLOW, centerX, "show exp info", currentY + 22, true);
            currentY += 38;

            // 7. Visual Fixes
            game.drawButton(game.customSettingVisualFixes, centerX - 73, currentY, 146);
            game.aTextDrawingArea_1271.textCenterShadow(RSColors.YELLOW, centerX, "visual fixes", currentY + 22, true);

        } catch (Throwable ignored) {
        }
    }

    public static boolean handleTab7Click(Game game, int clickX, int clickY) {
        PluginManager pm = PluginManager.get();
        if (pm == null) return false;

        // In fixed layout, tab body X is 575..720, Y is 210..465
        int startY = 210 + 8;

        // 1. Plugin Hub Open Modal
        if (clickY >= startY && clickY <= startY + 32) {
            modalOpen = !modalOpen;
            if (modalOpen) currentModalTab = 0;
            return true;
        }
        startY += 38;

        // 2. Menu Swapper Toggle
        if (clickY >= startY && clickY <= startY + 32) {
            for (ClientPlugin p : pm.getPlugins()) {
                if (p instanceof MenuEntrySwapperPlugin) {
                    pm.togglePlugin(p);
                    return true;
                }
            }
        }
        startY += 38;

        // 3. Feather Farmer Script Toggle
        if (clickY >= startY && clickY <= startY + 32) {
            for (ClientScript s : pm.getScripts()) {
                if (s instanceof ChickenFeatherFarmerScript) {
                    if (s.isRunning()) {
                        pm.stopScript(s);
                    } else {
                        pm.startScript(s);
                    }
                    return true;
                }
            }
        }
        startY += 38;

        // 4. Player Names
        if (clickY >= startY && clickY <= startY + 32) {
            game.customSettingVisiblePlayerNames = !game.customSettingVisiblePlayerNames;
            return true;
        }
        startY += 38;

        // 5. Draw Distance Prompt
        if (clickY >= startY && clickY <= startY + 32) {
            game.inputTaken = true;
            game.inputDialogState = 0;
            game.messagePromptRaised = true;
            game.promptInput = "";
            game.aString1121 = "Enter new draw distance";
            game.customTabAction = 2;
            return true;
        }
        startY += 38;

        // 6. Exp Tracker
        if (clickY >= startY && clickY <= startY + 32) {
            game.customSettingShowExperiencePerHour = !game.customSettingShowExperiencePerHour;
            game.customSettingShowExperiencePerHourStart = System.currentTimeMillis();
            game.customSettingShowExperiencePerHourStartExp = game.calculateTotalExp();
            game.customSettingShowExperiencePerHourStartLevels = game.calculateTotalLevels();
            return true;
        }
        startY += 38;

        // 7. Visual Fixes
        if (clickY >= startY && clickY <= startY + 32) {
            game.customSettingVisualFixes = !game.customSettingVisualFixes;
            ClientSettings.BILINEAR_MINIMAP_FILTERING = !ClientSettings.BILINEAR_MINIMAP_FILTERING;
            ClientSettings.FIX_TRANSPARENCY_OVERFLOW = !ClientSettings.FIX_TRANSPARENCY_OVERFLOW;
            ClientSettings.FULL_512PX_VIEWPORT = !ClientSettings.FULL_512PX_VIEWPORT;
            return true;
        }

        return false;
    }

    // =========================================================================
    // Viewport Modal Rendering & Clicks
    // =========================================================================

    private static final int MODAL_WIDTH = 460;
    private static final int MODAL_HEIGHT = 290;

    public static void drawViewportModal(Game game) {
        if (!modalOpen) return;
        PluginManager pm = PluginManager.get();
        if (pm == null) return;
        PluginGraphics g = pm.getGraphics();

        int vw = DrawingArea.width;
        int vh = DrawingArea.height;
        int mx = Math.max(0, (vw - MODAL_WIDTH) / 2);
        int my = Math.max(0, (vh - MODAL_HEIGHT) / 2);

        // Draw modal outer box
        g.fillRect(mx, my, MODAL_WIDTH, MODAL_HEIGHT, 0x181512, 240);
        g.drawRect(mx, my, MODAL_WIDTH, MODAL_HEIGHT, 0x5a5243);
        g.drawRect(mx + 1, my + 1, MODAL_WIDTH - 2, MODAL_HEIGHT - 2, 0x2e2922);

        // Header
        g.fillRect(mx + 2, my + 2, MODAL_WIDTH - 4, 24, 0x2e2922, 255);
        g.drawStringBold("RUNELITE PLUGIN & SCRIPT HUB", mx + 10, my + 18, 0xffd700, true);

        // Close button [X]
        int closeX = mx + MODAL_WIDTH - 24;
        int closeY = my + 4;
        g.fillRect(closeX, closeY, 18, 18, 0x8b0000, 200);
        g.drawRect(closeX, closeY, 18, 18, 0xff0000);
        g.drawStringBold("X", closeX + 5, closeY + 14, 0xffffff, false);

        // Subtabs
        int tabY = my + 30;
        drawSubTab(g, mx + 10, tabY, 90, 22, "Plugins", currentModalTab == 0);
        drawSubTab(g, mx + 105, tabY, 90, 22, "Scripts", currentModalTab == 1);
        if (configTarget != null) {
            drawSubTab(g, mx + 200, tabY, 90, 22, "Config", currentModalTab == 2);
        }
        drawSubTab(g, mx + MODAL_WIDTH - 120, tabY, 110, 22, "Reload External", false);

        int contentY = tabY + 28;
        int contentH = MODAL_HEIGHT - 65;
        g.fillRect(mx + 8, contentY, MODAL_WIDTH - 16, contentH, 0x0f0e0c, 200);
        g.drawRect(mx + 8, contentY, MODAL_WIDTH - 16, contentH, 0x3d372e);

        if (currentModalTab == 0) {
            drawPluginsList(g, pm, mx + 12, contentY + 6, MODAL_WIDTH - 24);
        } else if (currentModalTab == 1) {
            drawScriptsList(g, pm, mx + 12, contentY + 6, MODAL_WIDTH - 24);
        } else if (currentModalTab == 2 && configTarget != null) {
            drawConfigEditor(g, pm, mx + 12, contentY + 6, MODAL_WIDTH - 24);
        }
    }

    private static void drawSubTab(PluginGraphics g, int x, int y, int w, int h, String label, boolean selected) {
        g.fillRect(x, y, w, h, selected ? 0x4a4338 : 0x23201a, 240);
        g.drawRect(x, y, w, h, selected ? 0xffd700 : 0x5a5243);
        g.drawCenteredString(label, x + (w / 2), y + 15, selected ? 0xffffff : 0xaaaaaa);
    }

    private static void drawPluginsList(PluginGraphics g, PluginManager pm, int x, int y, int w) {
        List<ClientPlugin> list = pm.getPlugins();
        int rowY = y;
        for (int i = 0; i < list.size(); i++) {
            ClientPlugin p = list.get(i);
            g.fillRect(x, rowY, w, 36, (i % 2 == 0) ? 0x1d1a15 : 0x161410, 200);
            g.drawRect(x, rowY, w, 36, 0x332d25);

            // Plugin Name and Description
            g.drawStringBold(p.getName(), x + 8, rowY + 16, 0xffffff, true);
            g.drawString(p.getDescription(), x + 8, rowY + 30, 0x999999, false);

            // Toggle button
            int btnX = x + w - 85;
            int btnY = rowY + 7;
            boolean enabled = p.isEnabled();
            g.fillRect(btnX, btnY, 45, 22, enabled ? 0x1e6828 : 0x6e2222, 220);
            g.drawRect(btnX, btnY, 45, 22, enabled ? 0x3cd04f : 0xd03c3c);
            g.drawCenteredString(enabled ? "ON" : "OFF", btnX + 22, btnY + 16, 0xffffff);

            // Config gear button
            int gearX = x + w - 34;
            g.fillRect(gearX, btnY, 26, 22, 0x2b271f, 220);
            g.drawRect(gearX, btnY, 26, 22, 0x5a5243);
            g.drawCenteredString("CFG", gearX + 13, btnY + 16, 0xffd700);

            rowY += 40;
        }
    }

    private static void drawScriptsList(PluginGraphics g, PluginManager pm, int x, int y, int w) {
        List<ClientScript> list = pm.getScripts();
        int rowY = y;
        for (int i = 0; i < list.size(); i++) {
            ClientScript s = list.get(i);
            g.fillRect(x, rowY, w, 38, (i % 2 == 0) ? 0x1d1a15 : 0x161410, 200);
            g.drawRect(x, rowY, w, 38, 0x332d25);

            // Script Name and status
            g.drawStringBold(s.getName(), x + 8, rowY + 16, 0xffffff, true);
            g.drawString(s.getDescription() + " [" + s.getStatus() + "]", x + 8, rowY + 30, s.isRunning() ? 0x50c878 : 0xaaaaaa, false);

            // Start / Stop button
            int btnX = x + w - 125;
            int btnY = rowY + 8;
            boolean running = s.isRunning();
            g.fillRect(btnX, btnY, 52, 22, running ? 0x6e2222 : 0x1e6828, 220);
            g.drawRect(btnX, btnY, 52, 22, running ? 0xd03c3c : 0x3cd04f);
            g.drawCenteredString(running ? "STOP" : "START", btnX + 26, btnY + 16, 0xffffff);

            // Pause button if running
            int pauseX = x + w - 68;
            if (running) {
                g.fillRect(pauseX, btnY, 32, 22, 0x554411, 220);
                g.drawRect(pauseX, btnY, 32, 22, 0xcc9922);
                g.drawCenteredString(s.isPaused() ? "RES" : "PAUS", pauseX + 16, btnY + 16, 0xffffff);
            }

            // Config gear button
            int gearX = x + w - 32;
            g.fillRect(gearX, btnY, 26, 22, 0x2b271f, 220);
            g.drawRect(gearX, btnY, 26, 22, 0x5a5243);
            g.drawCenteredString("CFG", gearX + 13, btnY + 16, 0xffd700);

            rowY += 42;
        }
    }

    private static void drawConfigEditor(PluginGraphics g, PluginManager pm, int x, int y, int w) {
        String name = (configTarget instanceof ClientPlugin) ? ((ClientPlugin) configTarget).getName()
                : (configTarget instanceof ClientScript) ? ((ClientScript) configTarget).getName() : "Config";
        List<PluginConfigItem> items = (configTarget instanceof ClientPlugin) ? ((ClientPlugin) configTarget).getConfigItems()
                : (configTarget instanceof ClientScript) ? ((ClientScript) configTarget).getConfigItems() : null;

        g.drawStringBold("Settings: " + name, x + 8, y + 16, 0xffd700, true);
        int rowY = y + 26;

        if (items == null || items.isEmpty()) {
            g.drawString("No configurable settings available.", x + 8, rowY + 16, 0x888888, false);
            return;
        }

        for (int i = 0; i < items.size(); i++) {
            PluginConfigItem item = items.get(i);
            g.fillRect(x, rowY, w, 28, (i % 2 == 0) ? 0x1d1a15 : 0x161410, 200);
            g.drawRect(x, rowY, w, 28, 0x332d25);

            g.drawString(item.getLabel(), x + 8, rowY + 18, 0xffffff, false);

            if (item.getType() == PluginConfigItem.Type.BOOLEAN) {
                // Read current value via reflection or property check
                boolean currentVal = Boolean.parseBoolean(String.valueOf(item.getDefaultValue()));
                int btnX = x + w - 60;
                int btnY = rowY + 4;
                g.fillRect(btnX, btnY, 50, 20, 0x2b271f, 220);
                g.drawRect(btnX, btnY, 50, 20, 0x5a5243);
                g.drawCenteredString("TOGGLE", btnX + 25, btnY + 15, 0xffffff);
            } else if (item.getType() == PluginConfigItem.Type.INTEGER) {
                int btnX = x + w - 80;
                int btnY = rowY + 4;
                g.fillRect(btnX, btnY, 24, 20, 0x2b271f, 220);
                g.drawRect(btnX, btnY, 24, 20, 0x5a5243);
                g.drawCenteredString("-", btnX + 12, btnY + 15, 0xffffff);

                g.fillRect(btnX + 50, btnY, 24, 20, 0x2b271f, 220);
                g.drawRect(btnX + 50, btnY, 24, 20, 0x5a5243);
                g.drawCenteredString("+", btnX + 62, btnY + 15, 0xffffff);
            } else {
                g.drawString("(Edit in .properties or chat)", x + w - 160, rowY + 18, 0x888888, false);
            }
            rowY += 32;
        }
    }

    public static boolean handleModalClick(int clickX, int clickY) {
        if (!modalOpen) return false;
        PluginManager pm = PluginManager.get();
        if (pm == null) return false;

        int vw = DrawingArea.width;
        int vh = DrawingArea.height;
        int mx = Math.max(0, (vw - MODAL_WIDTH) / 2);
        int my = Math.max(0, (vh - MODAL_HEIGHT) / 2);

        // Check if inside modal
        if (clickX < mx || clickX > mx + MODAL_WIDTH || clickY < my || clickY > my + MODAL_HEIGHT) {
            closeModal();
            return true;
        }

        // Close button [X]
        int closeX = mx + MODAL_WIDTH - 24;
        int closeY = my + 4;
        if (clickX >= closeX && clickX <= closeX + 20 && clickY >= closeY && clickY <= closeY + 20) {
            closeModal();
            return true;
        }

        // Tabs
        int tabY = my + 30;
        if (clickY >= tabY && clickY <= tabY + 24) {
            if (clickX >= mx + 10 && clickX <= mx + 100) {
                currentModalTab = 0;
                return true;
            }
            if (clickX >= mx + 105 && clickX <= mx + 195) {
                currentModalTab = 1;
                return true;
            }
            if (configTarget != null && clickX >= mx + 200 && clickX <= mx + 290) {
                currentModalTab = 2;
                return true;
            }
            if (clickX >= mx + MODAL_WIDTH - 120 && clickX <= mx + MODAL_WIDTH - 10) {
                pm.reloadExternal();
                return true;
            }
        }

        int contentY = tabY + 28;
        int w = MODAL_WIDTH - 24;
        int x = mx + 12;

        if (currentModalTab == 0) {
            List<ClientPlugin> list = pm.getPlugins();
            int rowY = contentY + 6;
            for (ClientPlugin p : list) {
                int btnX = x + w - 85;
                int btnY = rowY + 7;
                if (clickX >= btnX && clickX <= btnX + 45 && clickY >= btnY && clickY <= btnY + 22) {
                    pm.togglePlugin(p);
                    return true;
                }
                int gearX = x + w - 34;
                if (clickX >= gearX && clickX <= gearX + 26 && clickY >= btnY && clickY <= btnY + 22) {
                    configTarget = p;
                    currentModalTab = 2;
                    return true;
                }
                rowY += 40;
            }
        } else if (currentModalTab == 1) {
            List<ClientScript> list = pm.getScripts();
            int rowY = contentY + 6;
            for (ClientScript s : list) {
                int btnX = x + w - 125;
                int btnY = rowY + 8;
                if (clickX >= btnX && clickX <= btnX + 52 && clickY >= btnY && clickY <= btnY + 22) {
                    if (s.isRunning()) {
                        pm.stopScript(s);
                    } else {
                        pm.startScript(s);
                    }
                    return true;
                }
                int pauseX = x + w - 68;
                if (s.isRunning() && clickX >= pauseX && clickX <= pauseX + 32 && clickY >= btnY && clickY <= btnY + 22) {
                    pm.pauseResumeScript(s);
                    return true;
                }
                int gearX = x + w - 32;
                if (clickX >= gearX && clickX <= gearX + 26 && clickY >= btnY && clickY <= btnY + 22) {
                    configTarget = s;
                    currentModalTab = 2;
                    return true;
                }
                rowY += 42;
            }
        }

        return true; // Consume any other click inside modal
    }
}
