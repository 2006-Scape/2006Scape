import java.util.List;

/**
 * In-game Canvas UI for Tab 7 and the 3D Viewport Interactive Modal.
 * Styled authentically after native RuneScape 2006 (Revision 377) stone interfaces,
 * with beveled stone borders, dark parchment/stone background (0x2a251e), gold headers,
 * authentic red stone close button, seamless segmented button groups, and native RS scrollbar.
 * Works identically across Desktop (Fixed & Modern) and Android (Fixed & Modern).
 */
public class PluginPanelUI {

    private static boolean modalOpen = false;
    private static int currentModalTab = 0; // 0: Plugins, 1: Scripts, 2: Config
    private static Object configTarget = null; // ClientPlugin or ClientScript currently being configured
    private static int scrollOffset = 0;

    private static boolean isDragging = false;
    private static boolean isDraggingScrollBar = false;
    private static int lastDragY = -1;
    private static int dragStartY = -1;
    private static boolean wasDrag = false;

    // Modal Dimensions - fits cleanly within standard 512x334 interface rectangle like the Bank interface
    public static final int MODAL_WIDTH = 488;
    public static final int MODAL_HEIGHT = 308;

    public static boolean isModalOpen() {
        return modalOpen;
    }

    public static void openModal(int tab) {
        modalOpen = true;
        currentModalTab = (!PluginManager.isScriptsAvailable() && tab == 1) ? 0 : tab;
        scrollOffset = 0;
        isDragging = false;
        isDraggingScrollBar = false;
        lastDragY = -1;
        dragStartY = -1;
        wasDrag = false;
        PluginManager pm = PluginManager.get();
        if (pm != null && pm.getContext() != null) {
            Game game = pm.getContext().getGame();
            if (game != null && game.openInterfaceID != -1) {
                game.closeOpenInterfaces();
            }
        }
    }

    public static void closeModal() {
        modalOpen = false;
        configTarget = null;
        scrollOffset = 0;
        isDragging = false;
        isDraggingScrollBar = false;
        lastDragY = -1;
        dragStartY = -1;
        wasDrag = false;
    }

    public static int getScrollOffset() {
        return scrollOffset;
    }

    public static void setScrollOffset(int offset) {
        scrollOffset = offset;
    }

    public static int getCurrentModalTab() {
        return currentModalTab;
    }

    public static void setCurrentModalTab(int tab) {
        currentModalTab = tab;
    }

    public static Object getConfigTarget() {
        return configTarget;
    }

    public static void setConfigTarget(Object target) {
        configTarget = target;
    }

    public static int getModalAreaWidth() {
        if (ClientSettings.ANDROID || !ClientSettings.isDesktopModern()) {
            return 512;
        }
        return DrawingArea.width > 0 ? DrawingArea.width : ClientSettings.VIEWPORT_WIDTH;
    }

    public static int getModalAreaHeight() {
        if (ClientSettings.ANDROID || !ClientSettings.isDesktopModern()) {
            return 334;
        }
        return DrawingArea.height > 0 ? DrawingArea.height : ClientSettings.VIEWPORT_HEIGHT;
    }

    public static int toLocalX(int x) {
        if (ClientSettings.ANDROID || !ClientSettings.isDesktopModern()) {
            return x - 4;
        }
        return x;
    }

    public static int toLocalY(int y) {
        if (ClientSettings.ANDROID || !ClientSettings.isDesktopModern()) {
            return y - 4;
        }
        return y;
    }

    public static int getContentAreaY() {
        int vh = getModalAreaHeight();
        int my = Math.max(0, (vh - MODAL_HEIGHT) / 2);
        return my + 28 + 26;
    }

    public static int getContentAreaHeight() {
        int vh = getModalAreaHeight();
        int my = Math.max(0, (vh - MODAL_HEIGHT) / 2);
        int contentY = getContentAreaY();
        int footerY = my + MODAL_HEIGHT - 32;
        return footerY - contentY - 4;
    }

    public static void handleMouseWheel(int notches) {
        if (!modalOpen) return;
        PluginManager pm = PluginManager.get();
        if (pm == null) return;
        scrollOffset += notches * 30;
        clampScroll(pm);
    }

    public static int getContentHeight(PluginManager pm) {
        int contentH = getContentAreaHeight();
        if (pm == null) return contentH;
        if (currentModalTab == 0) {
            List<ClientPlugin> list = pm.getPlugins();
            return (list != null ? list.size() : 0) * 38 + 8;
        } else if (currentModalTab == 1) {
            if (!PluginManager.isScriptsAvailable()) return contentH;
            List<ClientScript> list = pm.getScripts();
            return (list != null ? list.size() : 0) * 38 + 8;
        } else if (currentModalTab == 2) {
            if (configTarget == null) {
                List<ClientPlugin> list = pm.getPlugins();
                return (list != null ? list.size() : 0) * 38 + 28;
            }
            List<PluginConfigItem> items = (configTarget instanceof ClientPlugin) ? ((ClientPlugin) configTarget).getConfigItems()
                    : (configTarget instanceof ClientScript) ? ((ClientScript) configTarget).getConfigItems() : null;
            if (items == null || items.isEmpty()) return contentH;
            return (items.size() * 32) + getConfigHeaderHeight() + 4;
        }
        return contentH;
    }

    public static int getConfigHeaderHeight() {
        if (configTarget != null) {
            String desc = (configTarget instanceof ClientPlugin) ? ((ClientPlugin) configTarget).getDescription()
                    : (configTarget instanceof ClientScript) ? ((ClientScript) configTarget).getDescription() : null;
            if (desc != null && !desc.isEmpty()) {
                return 40;
            }
        }
        return 24;
    }

    public static int getMaxScroll(PluginManager pm) {
        int contentH = getContentAreaHeight();
        if (currentModalTab == 2) {
            int headerH = (configTarget != null) ? getConfigHeaderHeight() : 24;
            int availH = contentH - headerH;
            int totalH = getContentHeight(pm);
            return Math.max(0, totalH - availH);
        } else {
            int totalH = getContentHeight(pm);
            return Math.max(0, totalH - contentH);
        }
    }

    public static void clampScroll(PluginManager pm) {
        int max = getMaxScroll(pm);
        if (scrollOffset > max) {
            scrollOffset = max;
        }
        if (scrollOffset < 0) {
            scrollOffset = 0;
        }
    }

    public static boolean isModalAt(int x, int y) {
        if (!modalOpen) return false;
        int lx = toLocalX(x);
        int ly = toLocalY(y);
        int vw = getModalAreaWidth();
        int vh = getModalAreaHeight();
        int mx = Math.max(0, (vw - MODAL_WIDTH) / 2);
        int my = Math.max(0, (vh - MODAL_HEIGHT) / 2);
        return lx >= mx && lx <= mx + MODAL_WIDTH && ly >= my && ly <= my + MODAL_HEIGHT;
    }

    public static boolean isScrollBarAt(int x, int y) {
        if (!modalOpen) return false;
        PluginManager pm = PluginManager.get();
        if (pm == null) return false;
        if (getMaxScroll(pm) <= 0) return false;
        int lx = toLocalX(x);
        int ly = toLocalY(y);
        int vw = getModalAreaWidth();
        int mx = Math.max(0, (vw - MODAL_WIDTH) / 2);
        int contentY = getContentAreaY();
        int contentH = getContentAreaHeight();
        int sbX = mx + MODAL_WIDTH - 28;
        int sbY = contentY + 2;
        int sbH = contentH - 4;
        return lx >= sbX - 6 && lx <= sbX + 22 && ly >= sbY - 2 && ly <= sbY + sbH + 2;
    }

    public static boolean isContentAreaAt(int x, int y) {
        if (!modalOpen) return false;
        int lx = toLocalX(x);
        int ly = toLocalY(y);
        int vw = getModalAreaWidth();
        int mx = Math.max(0, (vw - MODAL_WIDTH) / 2);
        int contentY = getContentAreaY();
        int contentH = getContentAreaHeight();
        return lx >= mx + 10 && lx <= mx + MODAL_WIDTH - 10 && ly >= contentY && ly <= contentY + contentH;
    }

    public static void processInput(Game game) {
        if (!modalOpen || game == null) {
            isDragging = false;
            isDraggingScrollBar = false;
            lastDragY = -1;
            return;
        }

        PluginManager pm = PluginManager.get();
        int maxScroll = pm != null ? getMaxScroll(pm) : 0;

        if (game.clickMode2 == 1) {
            int mx = toLocalX(game.mouseX);
            int my = toLocalY(game.mouseY);

            if (!isDragging) {
                if (isScrollBarAt(game.mouseX, game.mouseY)) {
                    isDragging = true;
                    int contentY = getContentAreaY();
                    int contentH = getContentAreaHeight();
                    int sbY = contentY + 2;
                    int sbH = contentH - 4;
                    if (my < sbY + 16) {
                        scrollOffset -= 24;
                        clampScroll(pm);
                        isDraggingScrollBar = false;
                    } else if (my > sbY + sbH - 16) {
                        scrollOffset += 24;
                        clampScroll(pm);
                        isDraggingScrollBar = false;
                    } else {
                        isDraggingScrollBar = true;
                        handleScrollBarJump(pm, my, maxScroll);
                    }
                    lastDragY = my;
                    dragStartY = my;
                    wasDrag = false;
                } else if (isContentAreaAt(game.mouseX, game.mouseY)) {
                    isDragging = true;
                    isDraggingScrollBar = false;
                    lastDragY = my;
                    dragStartY = my;
                    wasDrag = false;
                }
            } else {
                if (Math.abs(my - dragStartY) > 5) {
                    wasDrag = true;
                }
                if (maxScroll > 0) {
                    if (isDraggingScrollBar) {
                        handleScrollBarJump(pm, my, maxScroll);
                    } else {
                        int deltaY = my - lastDragY;
                        if (deltaY != 0) {
                            scrollOffset -= deltaY;
                            clampScroll(pm);
                        }
                    }
                }
                lastDragY = my;
            }
        } else {
            isDragging = false;
            isDraggingScrollBar = false;
            lastDragY = -1;
        }
    }

    private static void handleScrollBarJump(PluginManager pm, int clickY, int maxScroll) {
        if (pm == null || maxScroll <= 0) return;
        int contentY = getContentAreaY();
        int contentH = getContentAreaHeight();
        int sbY = contentY + 2;
        int sbH = contentH - 4;

        int trackH = sbH - 32;
        int thumbH = Math.max(8, (trackH * sbH) / (sbH + maxScroll));
        if (thumbH > trackH) thumbH = trackH;
        int trackAvail = trackH - thumbH;

        if (isDraggingScrollBar) {
            if (trackAvail > 0) {
                int relY = clickY - (sbY + 16) - (thumbH / 2);
                relY = Math.max(0, Math.min(relY, trackAvail));
                scrollOffset = (relY * maxScroll) / trackAvail;
                clampScroll(pm);
            }
            return;
        }

        // Discrete tap: Up arrow click (16px)
        if (clickY < sbY + 16) {
            scrollOffset -= 24;
            clampScroll(pm);
            return;
        }
        // Down arrow click (16px)
        if (clickY > sbY + sbH - 16) {
            scrollOffset += 24;
            clampScroll(pm);
            return;
        }

        // Track and thumb tap jump
        if (trackAvail > 0) {
            int relY = clickY - (sbY + 16) - (thumbH / 2);
            relY = Math.max(0, Math.min(relY, trackAvail));
            scrollOffset = (relY * maxScroll) / trackAvail;
            clampScroll(pm);
        }
    }

    // =========================================================================
    // Tab 7 (QoL & Plugins) Rendering and Click Handling
    // =========================================================================

    public static void drawTab7(Game game) {
        PluginManager pm = PluginManager.get();
        if (pm == null) return;

        try {
            int centerX = 95;
            int currentY = 6;
            int stepY = 36;
            int textTop = 13;
            int textBottom = 27;
            int textMiddle = 20;

            // 1. "PLUGIN HUB" (Opens Viewport Modal)
            game.drawButton(modalOpen, centerX - 73, currentY, 146);
            game.aTextDrawingArea_1271.textCenterShadow(0x00ffff, centerX, "PLUGIN HUB", currentY + textTop, true);
            game.aTextDrawingArea_1271.textCenterShadow(RSColors.YELLOW, centerX, "[Open Modal]", currentY + textBottom, true);

            // Hide remaining QoL buttons when QoL client settings are disabled
            if (!ClientSettings.ENABLE_QOL) {
                return;
            }

            currentY += stepY;

            // 2. Always Visible Player Names
            game.drawButton(game.customSettingVisiblePlayerNames, centerX - 73, currentY, 146);
            game.aTextDrawingArea_1271.textCenterShadow(RSColors.YELLOW, centerX, "player names", currentY + textMiddle, true);
            currentY += stepY;

            // 3. Item Drops Visible
            game.drawButton(true, centerX - 73, currentY, 146);
            game.aTextDrawingArea_1271.textCenterShadow(RSColors.YELLOW, centerX, "item drops visible", currentY + textTop, true);
            game.aTextDrawingArea_1271.textCenterShadow(RSColors.WHITE, centerX, game.intToKOrMil(game.customSettingMinItemValue) + " gp", currentY + textBottom, true);
            currentY += stepY;

            // 4. Draw Distance
            game.drawButton(true, centerX - 73, currentY, 146);
            game.aTextDrawingArea_1271.textCenterShadow(RSColors.YELLOW, centerX, "draw distance", currentY + textTop, true);
            game.aTextDrawingArea_1271.textCenterShadow(RSColors.WHITE, centerX, WorldController.drawDistance + " tiles", currentY + textBottom, true);
            currentY += stepY;

            // 5. Experience Tracker Info
            game.drawButton(game.customSettingShowExperiencePerHour, centerX - 73, currentY, 146);
            game.aTextDrawingArea_1271.textCenterShadow(RSColors.YELLOW, centerX, "show exp info", currentY + textMiddle, true);
            currentY += stepY;

            // 6. Debug Info
            game.drawButton(game.showInfo, centerX - 73, currentY, 146);
            game.aTextDrawingArea_1271.textCenterShadow(RSColors.YELLOW, centerX, "show debug info", currentY + textMiddle, true);
            currentY += stepY;

            // 7. Visual Fixes
            game.drawButton(game.customSettingVisualFixes, centerX - 73, currentY, 146);
            game.aTextDrawingArea_1271.textCenterShadow(RSColors.YELLOW, centerX, "visual fixes", currentY + textMiddle, true);

        } catch (Throwable ignored) {
        }
    }

    public static boolean handleTab7Click(Game game, int clickX, int clickY) {
        PluginManager pm = PluginManager.get();
        if (pm == null) return false;

        // In fixed layout, tab body X is 575..720, Y is 210..465
        int startY = 210 + 6;
        int stepY = 36;

        // 1. Plugin Hub Open Modal
        if (clickY >= startY && clickY <= startY + 30) {
            modalOpen = !modalOpen;
            if (modalOpen) currentModalTab = 0;
            return true;
        }

        // Ignore remaining QoL clicks when QoL client settings are disabled
        if (!ClientSettings.ENABLE_QOL) {
            return false;
        }

        startY += stepY;

        // 2. Player Names
        if (clickY >= startY && clickY <= startY + 30) {
            game.customSettingVisiblePlayerNames = !game.customSettingVisiblePlayerNames;
            return true;
        }
        startY += stepY;

        // 3. Item Drops Visible Prompt
        if (clickY >= startY && clickY <= startY + 30) {
            game.inputTaken = true;
            game.inputDialogState = 0;
            game.messagePromptRaised = true;
            game.promptInput = "";
            game.aString1121 = "Enter minimum item value";
            game.customTabAction = 1;
            return true;
        }
        startY += stepY;

        // 4. Draw Distance Prompt
        if (clickY >= startY && clickY <= startY + 30) {
            game.inputTaken = true;
            game.inputDialogState = 0;
            game.messagePromptRaised = true;
            game.promptInput = "";
            game.aString1121 = "Enter new draw distance";
            game.customTabAction = 2;
            return true;
        }
        startY += stepY;

        // 5. Exp Tracker
        if (clickY >= startY && clickY <= startY + 30) {
            game.customSettingShowExperiencePerHour = !game.customSettingShowExperiencePerHour;
            game.customSettingShowExperiencePerHourStart = System.currentTimeMillis();
            game.customSettingShowExperiencePerHourStartExp = game.calculateTotalExp();
            game.customSettingShowExperiencePerHourStartLevels = game.calculateTotalLevels();
            return true;
        }
        startY += stepY;

        // 6. Debug Info
        if (clickY >= startY && clickY <= startY + 30) {
            game.showInfo = !game.showInfo;
            return true;
        }
        startY += stepY;

        // 7. Visual Fixes
        if (clickY >= startY && clickY <= startY + 30) {
            game.customSettingVisualFixes = !game.customSettingVisualFixes;
            ClientSettings.BILINEAR_MINIMAP_FILTERING = !ClientSettings.BILINEAR_MINIMAP_FILTERING;
            ClientSettings.FIX_TRANSPARENCY_OVERFLOW = !ClientSettings.FIX_TRANSPARENCY_OVERFLOW;
            ClientSettings.FULL_512PX_VIEWPORT = !ClientSettings.FULL_512PX_VIEWPORT;
            return true;
        }

        return false;
    }

    // =========================================================================
    // Viewport Modal Rendering & Clicks (Authentic RuneScape 2006 Stone Theme)
    // =========================================================================

    public static void drawViewportModal(Game game) {
        if (!modalOpen) return;
        PluginManager pm = PluginManager.get();
        if (pm == null) return;
        PluginGraphics g = pm.getGraphics();

        int vw = getModalAreaWidth();
        int vh = getModalAreaHeight();
        int mx = Math.max(0, (vw - MODAL_WIDTH) / 2);
        int my = Math.max(0, (vh - MODAL_HEIGHT) / 2);

        // 1. Modal Authentic Stone Outer Frame & Background
        boolean scriptsAvailable = PluginManager.isScriptsAvailable();
        if (!scriptsAvailable && currentModalTab == 1) {
            currentModalTab = 0;
        }
        drawStoneBox(g, mx, my, MODAL_WIDTH, MODAL_HEIGHT);

        // 2. Centered Header in Authentic RuneScape Gold with drop shadow
        String title = scriptsAvailable ? "RUNELITE PLUGIN & SCRIPT HUB" : "RUNELITE PLUGIN HUB";
        if (game != null && game.aTextDrawingArea_1271 != null) {
            game.aTextDrawingArea_1271.textCenterShadow(0xff981f, mx + (MODAL_WIDTH / 2), title, my + 19, true);
        } else {
            g.drawCenteredString(title, mx + (MODAL_WIDTH / 2), my + 19, 0xff981f);
        }

        // 3. Authentic Carved/Etched Stone Divider Line
        drawEtchedLine(g, mx + 8, my + 27, MODAL_WIDTH - 16);

        // 4. Authentic Red Stone Circular Close Button
        int closeX = mx + MODAL_WIDTH - 25;
        int closeY = my + 5;
        drawCloseButton(g, closeX, closeY, 18);

        // 5. Authentic RuneScape Full-Width Continuous Subtabs (100% width, 0 gaps)
        int tabY = my + 28;
        int tabH = 26;
        int contentX = mx + 10;
        int contentW = MODAL_WIDTH - 20;

        int numTabs = scriptsAvailable ? 3 : 2;
        int tabW = contentW / numTabs;
        drawSubTab(g, contentX, tabY, tabW, tabH, "Plugins", currentModalTab == 0);
        if (scriptsAvailable) {
            drawSubTab(g, contentX + tabW, tabY, tabW, tabH, "Scripts", currentModalTab == 1);
            drawSubTab(g, contentX + (tabW * 2), tabY, contentW - (tabW * 2), tabH, "Config", currentModalTab == 2);
        } else {
            drawSubTab(g, contentX + tabW, tabY, contentW - tabW, tabH, "Config", currentModalTab == 2);
        }

        // 6. Authentic Sunken Stone Content Well
        int contentY = getContentAreaY();
        int contentH = getContentAreaHeight();
        drawStoneWell(g, contentX, contentY, contentW, contentH);

        int maxScroll = getMaxScroll(pm);
        clampScroll(pm);

        int sbWidth = 16;
        int sbX = mx + MODAL_WIDTH - 28;
        int sbY = contentY + 2;
        int sbH = contentH - 4;
        int wellInnerX = contentX + 1;
        int wellInnerW = (maxScroll > 0) ? (sbX - wellInnerX) : (contentW - 2);

        if (currentModalTab == 0) {
            try {
                DrawingArea.setDrawingArea(contentY + contentH - 1, wellInnerX, wellInnerX + wellInnerW, contentY + 1);
                drawPluginsList(g, pm, wellInnerX, contentY + 2 - scrollOffset, wellInnerW);
            } finally {
                DrawingArea.defaultDrawingAreaSize();
            }
        } else if (currentModalTab == 1) {
            try {
                DrawingArea.setDrawingArea(contentY + contentH - 1, wellInnerX, wellInnerX + wellInnerW, contentY + 1);
                drawScriptsList(g, pm, wellInnerX, contentY + 2 - scrollOffset, wellInnerW);
            } finally {
                DrawingArea.defaultDrawingAreaSize();
            }
        } else if (currentModalTab == 2) {
            if (configTarget instanceof ClientScript && !scriptsAvailable) {
                configTarget = null;
            }
            if (configTarget != null) {
                String name = (configTarget instanceof ClientPlugin) ? ((ClientPlugin) configTarget).getName()
                        : (configTarget instanceof ClientScript) ? ((ClientScript) configTarget).getName() : "Config";
                String desc = (configTarget instanceof ClientPlugin) ? ((ClientPlugin) configTarget).getDescription()
                        : (configTarget instanceof ClientScript) ? ((ClientScript) configTarget).getDescription() : null;
                int headerH = getConfigHeaderHeight();

                g.drawStringBold("Settings: " + name, wellInnerX + 8, contentY + 16, 0xff981f, true);
                if (desc != null && !desc.isEmpty()) {
                    g.drawStringTruncated(desc, wellInnerX + 8, contentY + 30, wellInnerW - 16, 0xa09484, false);
                    drawEtchedLine(g, wellInnerX, contentY + 36, wellInnerW);
                } else {
                    drawEtchedLine(g, wellInnerX, contentY + 22, wellInnerW);
                }

                try {
                    DrawingArea.setDrawingArea(contentY + contentH - 1, wellInnerX, wellInnerX + wellInnerW, contentY + headerH);
                    drawConfigEditor(g, pm, wellInnerX, contentY + headerH + 2 - scrollOffset, wellInnerW);
                } finally {
                    DrawingArea.defaultDrawingAreaSize();
                }
            } else {
                g.drawStringBold("Select a plugin or script below to configure settings:", wellInnerX + 10, contentY + 18, 0xff981f, true);
                drawEtchedLine(g, wellInnerX, contentY + 24, wellInnerW);
                try {
                    DrawingArea.setDrawingArea(contentY + contentH - 1, wellInnerX, wellInnerX + wellInnerW, contentY + 26);
                    drawConfigTargetSelector(g, pm, wellInnerX, contentY + 28 - scrollOffset, wellInnerW);
                } finally {
                    DrawingArea.defaultDrawingAreaSize();
                }
            }
        }

        // 7. Authentic 2006Scape Scrollbar with Cache Sprites
        if (maxScroll > 0) {
            int totalHeight = sbH + maxScroll;
            if (game != null && game.scrollBar1 != null && game.scrollBar2 != null) {
                game.drawScrollThumb(sbH, scrollOffset, sbY, sbX, totalHeight);
            } else {
                // Fallback for tests or before cache sprite load
                g.fillRect(sbX, sbY, sbWidth, sbH, 0x23201b, 255);
                g.drawRect(sbX, sbY, sbWidth, sbH, 0x332d25);
                int trackH = sbH - 32;
                int thumbH = Math.max(8, (trackH * sbH) / totalHeight);
                if (thumbH > trackH) thumbH = trackH;
                int trackAvail = trackH - thumbH;
                int thumbY = sbY + 16 + (trackAvail > 0 ? (scrollOffset * trackAvail) / maxScroll : 0);
                if (thumbY < sbY + 16) thumbY = sbY + 16;
                if (thumbY + thumbH > sbY + sbH - 16) thumbY = sbY + sbH - 16 - thumbH;
                g.fillRect(sbX + 1, thumbY, sbWidth - 2, thumbH, 0x4d4233, 255);
                g.drawVerticalLine(sbX + 1, thumbY, thumbH, 0x766654);
                g.drawHorizontalLine(sbX + 1, thumbY, sbWidth - 2, 0x766654);
                g.drawVerticalLine(sbX + sbWidth - 2, thumbY, thumbH, 0x332d25);
                g.drawHorizontalLine(sbX + 1, thumbY + thumbH - 1, sbWidth - 2, 0x332d25);
            }
        }

        // 8. Authentic Bank-Style Bottom Action Footer (Zero Gaps)
        int footerY = my + MODAL_HEIGHT - 32;
        int footerH = 26;
        drawEtchedLine(g, contentX, footerY - 2, contentW);
        int w1 = contentW / 2;
        int w2 = contentW - w1;
        drawSegmentedFooter(g, contentX, footerY, w1, w2, footerH);

        // 9. Seal any 0x000000 (transparent) pixels inside modal bounds to prevent
        // RSImageProducer from punching see-through holes through outlines and text drop shadows.
        sealTransparency(mx, my, MODAL_WIDTH, MODAL_HEIGHT);
    }

    private static void sealTransparency(int mx, int my, int w, int h) {
        int[] px = DrawingArea.pixels;
        if (px == null) return;
        int x0 = Math.max(0, mx);
        int y0 = Math.max(0, my);
        int x1 = Math.min(DrawingArea.width, mx + w);
        int y1 = Math.min(DrawingArea.height, my + h);
        for (int y = y0; y < y1; y++) {
            int row = y * DrawingArea.width;
            for (int x = x0; x < x1; x++) {
                if (px[row + x] == 0) {
                    px[row + x] = 0x010101;
                }
            }
        }
    }

    // =========================================================================
    // Authentic RS Stone UI Primitive Renderers
    // =========================================================================

    private static void drawStoneBox(PluginGraphics g, int x, int y, int w, int h) {
        // Outer black border (use 0x010101 so it is non-zero in drawing buffer)
        g.drawRect(x, y, w, h, 0x010101);
        // Bevel layer 1 (outer stone edge)
        g.drawHorizontalLine(x + 1, y + 1, w - 2, 0x5c5040);
        g.drawVerticalLine(x + 1, y + 1, h - 2, 0x5c5040);
        g.drawHorizontalLine(x + 1, y + h - 2, w - 2, 0x1f1a14);
        g.drawVerticalLine(x + w - 2, y + 1, h - 2, 0x1f1a14);
        // Bevel layer 2 (inner stone frame)
        g.drawHorizontalLine(x + 2, y + 2, w - 4, 0x483e32);
        g.drawVerticalLine(x + 2, y + 2, h - 4, 0x483e32);
        g.drawHorizontalLine(x + 2, y + h - 3, w - 4, 0x252019);
        g.drawVerticalLine(x + w - 3, y + 2, h - 4, 0x252019);
        // Authentic RS interface dark parchment/stone background
        g.fillRect(x + 3, y + 3, w - 6, h - 6, 0x2a251e, 255);
    }

    private static void drawStoneWell(PluginGraphics g, int x, int y, int w, int h) {
        // Outer dark stone border
        g.drawRect(x, y, w, h, 0x383025);
        // Recessed well fill
        g.fillRect(x + 1, y + 1, w - 2, h - 2, 0x1f1b16, 255);
        // Inner shadow on top and left
        g.drawHorizontalLine(x + 1, y + 1, w - 2, 0x14110e);
        g.drawVerticalLine(x + 1, y + 1, h - 2, 0x14110e);
        // Inner subtle highlight on bottom and right
        g.drawHorizontalLine(x + 1, y + h - 2, w - 2, 0x2e271f);
        g.drawVerticalLine(x + w - 2, y + 1, h - 2, 0x2e271f);
    }

    private static void drawEtchedLine(PluginGraphics g, int x, int y, int w) {
        // Carved stone groove: dark shadow line above, light highlight line below
        g.drawHorizontalLine(x, y, w, 0x1a1510);
        g.drawHorizontalLine(x, y + 1, w, 0x5c5040);
    }

    private static void drawCloseButton(PluginGraphics g, int x, int y, int size) {
        // Authentic circular / beveled red stone close button
        g.drawRect(x, y, size, size, 0x010101);
        // Bevel highlight (top & left)
        g.drawHorizontalLine(x + 1, y + 1, size - 2, 0xb82828);
        g.drawVerticalLine(x + 1, y + 1, size - 2, 0xb82828);
        // Bevel shadow (bottom & right)
        g.drawHorizontalLine(x + 1, y + size - 2, size - 2, 0x480808);
        g.drawVerticalLine(x + size - 2, y + 1, size - 2, 0x480808);
        // Red stone fill
        g.fillRect(x + 2, y + 2, size - 4, size - 4, 0x801414, 255);
        // Crisp white 'X'
        g.drawCenteredString("X", x + (size / 2), y + 13, 0xffffff);
    }

    private static void drawSubTab(PluginGraphics g, int x, int y, int w, int h, String label, boolean selected) {
        g.drawRect(x, y, w, h, 0x010101);
        if (selected) {
            // Selected tab: lighter stone, connects seamlessly into content well below
            g.fillRect(x + 1, y + 1, w - 2, h, 0x2a251e, 255);
            g.drawHorizontalLine(x + 1, y + 1, w - 2, 0x6e604d);
            g.drawVerticalLine(x + 1, y + 1, h - 1, 0x6e604d);
            g.drawVerticalLine(x + w - 2, y + 1, h - 1, 0x1f1a14);
            // Open seam at bottom
            g.drawHorizontalLine(x + 1, y + h, w - 2, 0x2a251e);
            g.drawStringBold(label, x + (w - g.getTextWidth(label)) / 2, y + (h / 2) + 4, 0xff981f, true);
        } else {
            // Unselected tab: recessed dark stone, closed bottom
            g.fillRect(x + 1, y + 1, w - 2, h - 2, 0x1f1b16, 255);
            g.drawHorizontalLine(x + 1, y + 1, w - 2, 0x3e3529);
            g.drawVerticalLine(x + 1, y + 1, h - 2, 0x3e3529);
            g.drawHorizontalLine(x + 1, y + h - 1, w - 2, 0x383025);
            g.drawVerticalLine(x + w - 2, y + 1, h - 2, 0x16130f);
            g.drawString(label, x + (w - g.getTextWidth(label)) / 2, y + (h / 2) + 4, 0x9c907e, false);
        }
    }

    private static void drawSegmentedFooter(PluginGraphics g, int x, int y, int w1, int w2, int h) {
        int totalW = w1 + w2;
        g.drawRect(x, y, totalW, h, 0x010101);

        // Segment 1 (Open Files)
        g.fillRect(x + 1, y + 1, w1 - 1, h - 2, 0x3e3529, 255);
        g.drawHorizontalLine(x + 1, y + 1, w1 - 1, 0x655542);
        g.drawVerticalLine(x + 1, y + 1, h - 2, 0x655542);
        g.drawHorizontalLine(x + 1, y + h - 2, w1 - 1, 0x1f1a14);
        g.drawStringBold("Open Files", x + (w1 - g.getTextWidth("Open Files")) / 2, y + (h / 2) + 4, 0xff981f, true);

        // Center divider line
        g.drawVerticalLine(x + w1, y, h, 0x010101);

        // Segment 2 (Reload Extensions)
        g.fillRect(x + w1 + 1, y + 1, w2 - 2, h - 2, 0x3e3529, 255);
        g.drawHorizontalLine(x + w1 + 1, y + 1, w2 - 2, 0x655542);
        g.drawHorizontalLine(x + w1 + 1, y + h - 2, w2 - 2, 0x1f1a14);
        g.drawVerticalLine(x + totalW - 2, y + 1, h - 2, 0x1f1a14);
        g.drawStringBold("Reload Extensions", x + w1 + (w2 - g.getTextWidth("Reload Extensions")) / 2, y + (h / 2) + 4, 0xff981f, true);
    }

    private static void drawSegmentedToggleGroup(PluginGraphics g, int x, int y, int toggleW, int gearW, int h, boolean enabled, String toggleText) {
        int totalW = toggleW + gearW;
        g.drawRect(x, y, totalW, h, 0x010101);

        // Toggle segment (left)
        int fill = enabled ? 0x1b461f : 0x332c23;
        int hl = enabled ? 0x347c3c : 0x52473a;
        int sh = enabled ? 0x0f2611 : 0x181410;
        int txtColor = enabled ? 0x76ff76 : 0x9c907e;
        g.fillRect(x + 1, y + 1, toggleW - 1, h - 2, fill, 255);
        g.drawHorizontalLine(x + 1, y + 1, toggleW - 1, hl);
        g.drawVerticalLine(x + 1, y + 1, h - 2, hl);
        g.drawHorizontalLine(x + 1, y + h - 2, toggleW - 1, sh);
        g.drawStringBold(toggleText, x + (toggleW - g.getTextWidth(toggleText)) / 2, y + (h / 2) + 4, txtColor, true);

        // Center divider line
        g.drawVerticalLine(x + toggleW, y, h, 0x010101);

        // CFG segment (right)
        g.fillRect(x + toggleW + 1, y + 1, gearW - 2, h - 2, 0x3e3529, 255);
        g.drawHorizontalLine(x + toggleW + 1, y + 1, gearW - 2, 0x655542);
        g.drawHorizontalLine(x + toggleW + 1, y + h - 2, gearW - 2, 0x1f1a14);
        g.drawVerticalLine(x + totalW - 2, y + 1, h - 2, 0x1f1a14);
        g.drawStringBold("CFG", x + toggleW + (gearW - g.getTextWidth("CFG")) / 2, y + (h / 2) + 4, 0xffd700, true);
    }

    private static void drawSegmentedScriptGroup(PluginGraphics g, int x, int y, int stopW, int pauseW, int gearW, int h, boolean paused) {
        int totalW = stopW + pauseW + gearW;
        g.drawRect(x, y, totalW, h, 0x010101);

        // Stop segment
        g.fillRect(x + 1, y + 1, stopW - 1, h - 2, 0x5a1818, 255);
        g.drawHorizontalLine(x + 1, y + 1, stopW - 1, 0x8a2626);
        g.drawVerticalLine(x + 1, y + 1, h - 2, 0x8a2626);
        g.drawHorizontalLine(x + 1, y + h - 2, stopW - 1, 0x300c0c);
        g.drawStringBold("STOP", x + (stopW - g.getTextWidth("STOP")) / 2, y + (h / 2) + 4, 0xff7676, true);

        // Divider 1
        g.drawVerticalLine(x + stopW, y, h, 0x010101);

        // Pause segment
        g.fillRect(x + stopW + 1, y + 1, pauseW - 1, h - 2, 0x544014, 255);
        g.drawHorizontalLine(x + stopW + 1, y + 1, pauseW - 1, 0x866620);
        g.drawHorizontalLine(x + stopW + 1, y + h - 2, pauseW - 1, 0x2c220a);
        String pauseTxt = paused ? "RES" : "PAUS";
        g.drawStringBold(pauseTxt, x + stopW + (pauseW - g.getTextWidth(pauseTxt)) / 2, y + (h / 2) + 4, 0xffd700, true);

        // Divider 2
        g.drawVerticalLine(x + stopW + pauseW, y, h, 0x010101);

        // CFG segment
        g.fillRect(x + stopW + pauseW + 1, y + 1, gearW - 2, h - 2, 0x3e3529, 255);
        g.drawHorizontalLine(x + stopW + pauseW + 1, y + 1, gearW - 2, 0x655542);
        g.drawHorizontalLine(x + stopW + pauseW + 1, y + h - 2, gearW - 2, 0x1f1a14);
        g.drawVerticalLine(x + totalW - 2, y + 1, h - 2, 0x1f1a14);
        g.drawStringBold("CFG", x + stopW + pauseW + (gearW - g.getTextWidth("CFG")) / 2, y + (h / 2) + 4, 0xffd700, true);
    }

    private static void drawStoneButton(PluginGraphics g, int x, int y, int w, int h, String label, int textRgb, boolean pressed) {
        g.drawRect(x, y, w, h, 0x010101);
        int fill = pressed ? 0x2f2820 : 0x3e3529;
        int hl = pressed ? 0x1f1a14 : 0x655542;
        int sh = pressed ? 0x655542 : 0x1f1a14;
        g.fillRect(x + 1, y + 1, w - 2, h - 2, fill, 255);
        g.drawHorizontalLine(x + 1, y + 1, w - 2, hl);
        g.drawVerticalLine(x + 1, y + 1, h - 2, hl);
        g.drawHorizontalLine(x + 1, y + h - 2, w - 2, sh);
        g.drawVerticalLine(x + w - 2, y + 1, h - 2, sh);
        g.drawStringBold(label, x + (w - g.getTextWidth(label)) / 2, y + (h / 2) + 4, textRgb, true);
    }

    private static void drawColoredButton(PluginGraphics g, int x, int y, int w, int h, String label, int fillRgb, int borderRgb, int shadowRgb, int textRgb) {
        g.drawRect(x, y, w, h, 0x010101);
        g.fillRect(x + 1, y + 1, w - 2, h - 2, fillRgb, 255);
        g.drawHorizontalLine(x + 1, y + 1, w - 2, borderRgb);
        g.drawVerticalLine(x + 1, y + 1, h - 2, borderRgb);
        g.drawHorizontalLine(x + 1, y + h - 2, w - 2, shadowRgb);
        g.drawVerticalLine(x + w - 2, y + 1, h - 2, shadowRgb);
        g.drawStringBold(label, x + (w - g.getTextWidth(label)) / 2, y + (h / 2) + 4, textRgb, true);
    }

    // =========================================================================
    // Content Lists (Plugins, Scripts, Config)
    // =========================================================================

    private static void drawPluginsList(PluginGraphics g, PluginManager pm, int x, int y, int w) {
        List<ClientPlugin> list = pm.getPlugins();
        int rowY = y;
        int i = 0;
        if (list != null) {
            for (; i < list.size(); i++) {
                if (rowY + 36 >= DrawingArea.topY && rowY <= DrawingArea.bottomY) {
                    ClientPlugin p = list.get(i);
                    int rowFill = (i % 2 == 0) ? 0x26211b : 0x201b15;
                    g.fillRect(x, rowY, w, 38, rowFill, 255);
                    g.drawHorizontalLine(x, rowY, w, 0x16130f);
                    g.drawHorizontalLine(x, rowY + 37, w, 0x322b22);

                    // Seamless Segmented Toggle + CFG Control (docked flush against row borders and right edge)
                    int groupW = 84;
                    int groupX = x + w - groupW;
                    int btnY = rowY + 1;
                    int maxTextW = groupX - (x + 10) - 8;

                    // Plugin Name and Description (bounded with RuneLite-style ellipsis truncation)
                    g.drawStringBoldTruncated(p.getName() + " v" + p.getVersion(), x + 10, rowY + 16, maxTextW, 0xffffff, true);
                    g.drawStringTruncated(p.getDescription(), x + 10, rowY + 30, maxTextW, 0xa09484, false);

                    drawSegmentedToggleGroup(g, groupX, btnY, 50, 34, 36, p.isEnabled(), p.isEnabled() ? "ON" : "OFF");
                }
                rowY += 38;
            }
        }
        // Fill remaining well area with alternating empty rows
        while (rowY <= DrawingArea.bottomY) {
            int rowFill = (i % 2 == 0) ? 0x26211b : 0x201b15;
            g.fillRect(x, rowY, w, 38, rowFill, 255);
            g.drawHorizontalLine(x, rowY, w, 0x16130f);
            g.drawHorizontalLine(x, rowY + 37, w, 0x322b22);
            rowY += 38;
            i++;
        }
    }

    private static void drawScriptsList(PluginGraphics g, PluginManager pm, int x, int y, int w) {
        List<ClientScript> list = pm.getScripts();
        int rowY = y;
        int i = 0;
        if (list != null) {
            for (; i < list.size(); i++) {
                if (rowY + 36 >= DrawingArea.topY && rowY <= DrawingArea.bottomY) {
                    ClientScript s = list.get(i);
                    int rowFill = (i % 2 == 0) ? 0x26211b : 0x201b15;
                    g.fillRect(x, rowY, w, 38, rowFill, 255);
                    g.drawHorizontalLine(x, rowY, w, 0x16130f);
                    g.drawHorizontalLine(x, rowY + 37, w, 0x322b22);

                    // Seamless Segmented Controls (docked flush against row borders and right edge)
                    int btnY = rowY + 1;
                    int groupW = s.isRunning() ? (44 + 44 + 34) : (50 + 34);
                    int groupX = x + w - groupW;
                    int maxTextW = groupX - (x + 10) - 8;

                    // Script Name and status (bounded with RuneLite-style ellipsis truncation)
                    g.drawStringBoldTruncated(s.getName() + " v" + s.getVersion(), x + 10, rowY + 16, maxTextW, 0xffffff, true);
                    g.drawStringTruncated(s.getDescription() + " [" + s.getStatus() + "]", x + 10, rowY + 30, maxTextW, s.isRunning() ? 0x60e080 : 0xa09484, false);

                    if (s.isRunning()) {
                        drawSegmentedScriptGroup(g, groupX, btnY, 44, 44, 34, 36, s.isPaused());
                    } else {
                        drawSegmentedToggleGroup(g, groupX, btnY, 50, 34, 36, false, "START");
                    }
                }
                rowY += 38;
            }
        }
        // Fill remaining well area with alternating empty rows
        while (rowY <= DrawingArea.bottomY) {
            int rowFill = (i % 2 == 0) ? 0x26211b : 0x201b15;
            g.fillRect(x, rowY, w, 38, rowFill, 255);
            g.drawHorizontalLine(x, rowY, w, 0x16130f);
            g.drawHorizontalLine(x, rowY + 37, w, 0x322b22);
            rowY += 38;
            i++;
        }
    }

    private static void drawConfigTargetSelector(PluginGraphics g, PluginManager pm, int x, int y, int w) {
        List<ClientPlugin> list = pm.getPlugins();
        int rowY = y;
        int i = 0;
        if (list != null) {
            for (; i < list.size(); i++) {
                if (rowY + 36 >= DrawingArea.topY && rowY <= DrawingArea.bottomY) {
                    ClientPlugin p = list.get(i);
                    int rowFill = (i % 2 == 0) ? 0x26211b : 0x201b15;
                    g.fillRect(x, rowY, w, 38, rowFill, 255);
                    g.drawHorizontalLine(x, rowY, w, 0x16130f);
                    g.drawHorizontalLine(x, rowY + 37, w, 0x322b22);

                    int btnW = 74;
                    int btnX = x + w - btnW;
                    int maxTextW = btnX - (x + 10) - 8;

                    g.drawStringBoldTruncated(p.getName() + " v" + p.getVersion(), x + 10, rowY + 16, maxTextW, 0xffffff, true);
                    g.drawStringTruncated(p.getDescription(), x + 10, rowY + 30, maxTextW, 0xa09484, false);

                    drawStoneButton(g, btnX, rowY + 1, btnW, 36, "Configure", 0xffd700, false);
                }
                rowY += 38;
            }
        }
        // Fill remaining well area with alternating empty rows
        while (rowY <= DrawingArea.bottomY) {
            int rowFill = (i % 2 == 0) ? 0x26211b : 0x201b15;
            g.fillRect(x, rowY, w, 38, rowFill, 255);
            g.drawHorizontalLine(x, rowY, w, 0x16130f);
            g.drawHorizontalLine(x, rowY + 37, w, 0x322b22);
            rowY += 38;
            i++;
        }
    }

    private static void drawConfigEditor(PluginGraphics g, PluginManager pm, int x, int y, int w) {
        List<PluginConfigItem> items = (configTarget instanceof ClientPlugin) ? ((ClientPlugin) configTarget).getConfigItems()
                : (configTarget instanceof ClientScript) ? ((ClientScript) configTarget).getConfigItems() : null;

        if (items == null || items.isEmpty()) {
            g.drawString("No configurable settings available.", x + 8, y + 16, 0xa09484, false);
            return;
        }

        int rowY = y;
        for (int i = 0; i < items.size(); i++) {
            if (rowY + 28 >= DrawingArea.topY && rowY <= DrawingArea.bottomY) {
                PluginConfigItem item = items.get(i);
                int rowFill = (i % 2 == 0) ? 0x26211b : 0x201b15;
                g.fillRect(x, rowY, w, 32, rowFill, 255);
                g.drawHorizontalLine(x, rowY, w, 0x16130f);
                g.drawHorizontalLine(x, rowY + 31, w, 0x322b22);

                int maxLabelW = (item.getType() == PluginConfigItem.Type.BOOLEAN) ? (w - 60 - 20)
                        : (item.getType() == PluginConfigItem.Type.INTEGER) ? (w - 126 - 20) : (w - 180);
                g.drawStringTruncated(item.getLabel(), x + 10, rowY + 20, maxLabelW, 0xffffff, false);

                if (item.getType() == PluginConfigItem.Type.BOOLEAN) {
                    boolean currentVal = pm.getConfigBoolean(configTarget, item);
                    int btnW = 60;
                    int btnX = x + w - btnW;
                    int btnY = rowY + 1;
                    if (currentVal) {
                        drawColoredButton(g, btnX, btnY, btnW, 30, "ON", 0x1b461f, 0x347c3c, 0x0f2611, 0x76ff76);
                    } else {
                        drawColoredButton(g, btnX, btnY, btnW, 30, "OFF", 0x332c23, 0x52473a, 0x181410, 0x9c907e);
                    }
                } else if (item.getType() == PluginConfigItem.Type.INTEGER) {
                    int currentVal = pm.getConfigInt(configTarget, item);
                    int stepperW = 126;
                    int stepX = x + w - stepperW;
                    int btnY = rowY + 1;
                    int btnH = 30;

                    // Segmented Stepper [ - | 1000000 | + ] (flush, zero gaps, 126px width)
                    g.drawRect(stepX, btnY, stepperW, btnH, 0x010101);

                    // Minus [-]
                    g.fillRect(stepX + 1, btnY + 1, 27, btnH - 2, 0x3e3529, 255);
                    g.drawHorizontalLine(stepX + 1, btnY + 1, 27, 0x655542);
                    g.drawVerticalLine(stepX + 1, btnY + 1, btnH - 2, 0x655542);
                    g.drawHorizontalLine(stepX + 1, btnY + btnH - 2, 27, 0x1f1a14);
                    g.drawStringBold("-", stepX + 11, btnY + 19, 0xffffff, true);

                    // Divider 1
                    g.drawVerticalLine(stepX + 28, btnY, btnH, 0x010101);

                    // Value display (68px wide compartment, comfortably fits up to 10 digits without overlap)
                    g.fillRect(stepX + 29, btnY + 1, 68, btnH - 2, 0x2a251e, 255);
                    g.drawCenteredString(String.valueOf(currentVal), stepX + 63, btnY + 19, 0xffd700);

                    // Divider 2
                    g.drawVerticalLine(stepX + 97, btnY, btnH, 0x010101);

                    // Plus [+]
                    g.fillRect(stepX + 98, btnY + 1, 27, btnH - 2, 0x3e3529, 255);
                    g.drawHorizontalLine(stepX + 98, btnY + 1, 27, 0x655542);
                    g.drawHorizontalLine(stepX + 98, btnY + btnH - 2, 27, 0x1f1a14);
                    g.drawVerticalLine(stepX + stepperW - 2, btnY + 1, btnH - 2, 0x1f1a14);
                    g.drawStringBold("+", stepX + 107, btnY + 19, 0xffffff, true);
                } else {
                    g.drawString("(Edit in .properties or chat)", x + w - 170, rowY + 20, 0xa09484, false);
                }
            }
            rowY += 32;
        }
        // Fill remaining well area with alternating empty rows
        int extraIdx = items.size();
        while (rowY <= DrawingArea.bottomY) {
            int rowFill = (extraIdx % 2 == 0) ? 0x26211b : 0x201b15;
            g.fillRect(x, rowY, w, 32, rowFill, 255);
            g.drawHorizontalLine(x, rowY, w, 0x16130f);
            g.drawHorizontalLine(x, rowY + 31, w, 0x322b22);
            rowY += 32;
            extraIdx++;
        }
    }

    // =========================================================================
    // Modal Click Handling
    // =========================================================================

    public static boolean handleModalClick(int clickX, int clickY) {
        if (!modalOpen) return false;
        PluginManager pm = PluginManager.get();
        if (pm == null) return false;

        if (wasDrag) {
            wasDrag = false;
            return true;
        }

        int cx = toLocalX(clickX);
        int cy = toLocalY(clickY);

        int vw = getModalAreaWidth();
        int vh = getModalAreaHeight();
        int mx = Math.max(0, (vw - MODAL_WIDTH) / 2);
        int my = Math.max(0, (vh - MODAL_HEIGHT) / 2);

        // Click outside modal closes it
        if (cx < mx || cx > mx + MODAL_WIDTH || cy < my || cy > my + MODAL_HEIGHT) {
            closeModal();
            return true;
        }

        // Close button [X]
        int closeX = mx + MODAL_WIDTH - 25;
        int closeY = my + 5;
        if (cx >= closeX - 4 && cx <= closeX + 22 && cy >= closeY - 4 && cy <= closeY + 22) {
            closeModal();
            return true;
        }

        // Top Full-Width Tabs (0 gaps)
        int tabY = my + 28;
        int contentX = mx + 10;
        int contentW = MODAL_WIDTH - 20;
        boolean scriptsAvailable = PluginManager.isScriptsAvailable();
        int numTabs = scriptsAvailable ? 3 : 2;
        int tabW = contentW / numTabs;

        if (cy >= tabY && cy <= tabY + 26) {
            if (scriptsAvailable) {
                // Tab 0: Plugins
                if (cx >= contentX && cx < contentX + tabW) {
                    currentModalTab = 0;
                    scrollOffset = 0;
                    return true;
                }
                // Tab 1: Scripts
                if (cx >= contentX + tabW && cx < contentX + (tabW * 2)) {
                    currentModalTab = 1;
                    scrollOffset = 0;
                    return true;
                }
                // Tab 2: Config
                if (cx >= contentX + (tabW * 2) && cx <= contentX + contentW) {
                    currentModalTab = 2;
                    scrollOffset = 0;
                    return true;
                }
            } else {
                // Tab 0: Plugins
                if (cx >= contentX && cx < contentX + tabW) {
                    currentModalTab = 0;
                    scrollOffset = 0;
                    return true;
                }
                // Tab 2: Config
                if (cx >= contentX + tabW && cx <= contentX + contentW) {
                    currentModalTab = 2;
                    scrollOffset = 0;
                    return true;
                }
            }
        }

        // Bottom Footer Action Buttons (Segmented Full-Width, 0 gaps)
        int footerY = my + MODAL_HEIGHT - 32;
        int footerH = 26;
        int w1 = contentW / 2;
        if (cy >= footerY && cy <= footerY + footerH && cx >= contentX && cx <= contentX + contentW) {
            // Left Half: Open Files
            if (cx < contentX + w1) {
                AndroidHooks.openScriptsFolder();
                if (pm.getContext() != null) {
                    pm.getContext().sendClientMessage(scriptsAvailable ? "Opened plugins & scripts directory." : "Opened plugins directory.");
                }
                return true;
            }
            // Right Half: Reload Extensions
            else {
                pm.reloadExternal();
                scrollOffset = 0;
                if (pm.getContext() != null) {
                    pm.getContext().sendClientMessage(scriptsAvailable ? "Reloaded external plugins and scripts." : "Reloaded external plugins.");
                }
                return true;
            }
        }

        int contentY = getContentAreaY();
        int contentH = getContentAreaHeight();
        int maxScroll = getMaxScroll(pm);
        int sbX = mx + MODAL_WIDTH - 28;
        int wellInnerX = contentX + 1;
        int wellInnerW = (maxScroll > 0) ? (sbX - wellInnerX) : (contentW - 2);

        // Scrollbar click / tap jump
        if (maxScroll > 0 && isScrollBarAt(clickX, clickY)) {
            handleScrollBarJump(pm, cy, maxScroll);
            return true;
        }

        if (currentModalTab == 0) {
            if (cy < contentY || cy > contentY + contentH) {
                return true;
            }
            List<ClientPlugin> list = pm.getPlugins();
            int rowY = contentY + 2 - scrollOffset;
            for (ClientPlugin p : list) {
                if (rowY + 36 >= contentY && rowY <= contentY + contentH) {
                    int groupW = 84;
                    int groupX = wellInnerX + wellInnerW - groupW;
                    int btnY = rowY + 1;
                    int btnH = 36;

                    // Toggle segment
                    if (cx >= groupX && cx < groupX + 50 && cy >= btnY && cy <= btnY + btnH) {
                        pm.togglePlugin(p);
                        return true;
                    }
                    // CFG segment
                    if (cx >= groupX + 50 && cx <= groupX + groupW && cy >= btnY && cy <= btnY + btnH) {
                        configTarget = p;
                        currentModalTab = 2;
                        scrollOffset = 0;
                        return true;
                    }
                }
                rowY += 38;
            }
        } else if (currentModalTab == 1) {
            if (cy < contentY || cy > contentY + contentH) {
                return true;
            }
            List<ClientScript> list = pm.getScripts();
            int rowY = contentY + 2 - scrollOffset;
            for (ClientScript s : list) {
                if (rowY + 36 >= contentY && rowY <= contentY + contentH) {
                    int btnY = rowY + 1;
                    int btnH = 36;
                    if (s.isRunning()) {
                        int groupW = 44 + 44 + 34; // 122px
                        int groupX = wellInnerX + wellInnerW - groupW;
                        // STOP
                        if (cx >= groupX && cx < groupX + 44 && cy >= btnY && cy <= btnY + btnH) {
                            pm.stopScript(s);
                            return true;
                        }
                        // PAUSE / RESUME
                        if (cx >= groupX + 44 && cx < groupX + 88 && cy >= btnY && cy <= btnY + btnH) {
                            pm.pauseResumeScript(s);
                            return true;
                        }
                        // CFG
                        if (cx >= groupX + 88 && cx <= groupX + groupW && cy >= btnY && cy <= btnY + btnH) {
                            configTarget = s;
                            currentModalTab = 2;
                            scrollOffset = 0;
                            return true;
                        }
                    } else {
                        int groupW = 50 + 34; // 84px
                        int groupX = wellInnerX + wellInnerW - groupW;
                        // START
                        if (cx >= groupX && cx < groupX + 50 && cy >= btnY && cy <= btnY + btnH) {
                            pm.startScript(s);
                            return true;
                        }
                        // CFG
                        if (cx >= groupX + 50 && cx <= groupX + groupW && cy >= btnY && cy <= btnY + btnH) {
                            configTarget = s;
                            currentModalTab = 2;
                            scrollOffset = 0;
                            return true;
                        }
                    }
                }
                rowY += 38;
            }
        } else if (currentModalTab == 2) {
            if (configTarget == null) {
                if (cy < contentY + 26 || cy > contentY + contentH) {
                    return true;
                }
                List<ClientPlugin> list = pm.getPlugins();
                int rowY = contentY + 28 - scrollOffset;
                for (ClientPlugin p : list) {
                    if (rowY + 36 >= contentY + 26 && rowY <= contentY + contentH) {
                        int btnW = 74;
                        int btnX = wellInnerX + wellInnerW - btnW;
                        int btnY = rowY + 1;
                        int btnH = 36;
                        if (cx >= btnX && cx <= btnX + btnW && cy >= btnY && cy <= btnY + btnH) {
                            configTarget = p;
                            scrollOffset = 0;
                            return true;
                        }
                    }
                    rowY += 38;
                }
                return true;
            }

            List<PluginConfigItem> items = (configTarget instanceof ClientPlugin) ? ((ClientPlugin) configTarget).getConfigItems()
                    : (configTarget instanceof ClientScript) ? ((ClientScript) configTarget).getConfigItems() : null;
            if (items == null) return true;

            int headerH = getConfigHeaderHeight();
            if (cy < contentY + headerH || cy > contentY + contentH) {
                return true;
            }

            int rowY = contentY + headerH + 2 - scrollOffset;
            for (PluginConfigItem item : items) {
                if (rowY + 32 >= contentY + headerH && rowY <= contentY + contentH) {
                    int btnY = rowY + 1;
                    int btnH = 30;
                    if (item.getType() == PluginConfigItem.Type.BOOLEAN) {
                        int btnW = 60;
                        int btnX = wellInnerX + wellInnerW - btnW;
                        if (cx >= btnX && cx <= btnX + btnW && cy >= btnY && cy <= btnY + btnH) {
                            boolean currentVal = pm.getConfigBoolean(configTarget, item);
                            pm.setConfigValue(configTarget, item, !currentVal);
                            return true;
                        }
                    } else if (item.getType() == PluginConfigItem.Type.INTEGER) {
                        int stepperW = 126;
                        int stepX = wellInnerX + wellInnerW - stepperW;
                        int range = item.getMaxValue() - item.getMinValue();
                        int step = 1;
                        if (range >= 100000000) step = 1000000;
                        else if (range >= 10000000) step = 100000;
                        else if (range >= 1000000) step = 10000;
                        else if (range >= 100000) step = 1000;
                        else if (range >= 10000) step = 100;
                        else if (range >= 1000) step = 10;

                        // Minus segment [-]
                        if (cx >= stepX && cx <= stepX + 28 && cy >= btnY && cy <= btnY + btnH) {
                            int currentVal = pm.getConfigInt(configTarget, item);
                            int nextVal = Math.max(item.getMinValue(), currentVal - step);
                            pm.setConfigValue(configTarget, item, nextVal);
                            return true;
                        }
                        // Plus segment [+]
                        if (cx >= stepX + 97 && cx <= stepX + stepperW && cy >= btnY && cy <= btnY + btnH) {
                            int currentVal = pm.getConfigInt(configTarget, item);
                            int nextVal = Math.min(item.getMaxValue(), currentVal + step);
                            pm.setConfigValue(configTarget, item, nextVal);
                            return true;
                        }
                    }
                }
                rowY += 32;
            }
        }

        return true; // Consume any other click inside modal
    }
}
