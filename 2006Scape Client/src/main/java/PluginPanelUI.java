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
    private static int currentModalTab = 0; // 0: Plugins, 1: Scripts, 2: Online Repo, 3: Config Page
    private static int currentRepoSubTab = 0; // 0: Plugins, 1: Scripts
    private static int configReturnTab = 0;
    private static Object configTarget = null; // ClientPlugin or ClientScript currently being configured
    private static int scrollOffset = 0;
    private static String searchQuery = "";
    private static boolean searchFocused = false;
    private static String editingStringKey = null;
    private static String capturingKeybindKey = null;
    private static final int[] COLOR_PALETTE = {
        0xffd700, 0xff4444, 0x44ff44, 0x00ffff,
        0x4488ff, 0xaa66ff, 0xff8800, 0xff66cc,
        0xffffff, 0xc0c0c0, 0x88ff00, 0xffff00
    };

    private static String formatHexRgb(int rgb) {
        String hex = Integer.toHexString(rgb & 0xffffff).toUpperCase();
        while (hex.length() < 6) hex = "0" + hex;
        return "#" + hex;
    }

    private static String keyCodeToName(int keyCode) {
        if (keyCode == 27) return ""; // Escape clears keybind
        if (keyCode >= 112 && keyCode <= 123) return "F" + (keyCode - 111);
        if (keyCode >= 65 && keyCode <= 90) return String.valueOf((char) keyCode);
        if (keyCode >= 48 && keyCode <= 57) return String.valueOf((char) keyCode);
        if (keyCode == 16) return "SHIFT";
        if (keyCode == 17) return "CTRL";
        if (keyCode == 18) return "ALT";
        if (keyCode == 32) return "SPACE";
        if (keyCode == 9) return "TAB";
        if (keyCode == 10) return "ENTER";
        return "KEY_" + keyCode;
    }

    public static boolean handleKeybindCapture(int keyCode) {
        if (!modalOpen || currentModalTab != 3 || capturingKeybindKey == null) {
            return false;
        }
        PluginManager pm = PluginManager.get();
        if (pm != null && configTarget != null) {
            List<PluginConfigItem> items = getVisibleConfigItems(pm, configTarget);
            if (items != null) {
                String keyName = keyCodeToName(keyCode);
                for (PluginConfigItem item : items) {
                    if (capturingKeybindKey.equals(item.getKey())) {
                        pm.setConfigValue(configTarget, item, keyName);
                        break;
                    }
                }
            }
        }
        capturingKeybindKey = null;
        return true;
    }
    private static String editingStringValue = "";
    private static int editingStringCursor = 0;
    private static List<String> editorLines = null;
    private static List<Integer> editorLineStarts = null;
    private static int editorStartLine = 0;
    private static PluginGraphics lastEditorGraphics = null;
    private static String openDropdownKey = null;
    private static int dropdownScrollOffset = 0;
    private static boolean isDraggingDropdown = false;
    private static final int DROPDOWN_WIDTH = 172;
    private static final int DROPDOWN_ROW_H = 22;
    private static final int DROPDOWN_MAX_VISIBLE = 6;

    private static boolean isDragging = false;
    private static boolean isDraggingScrollBar = false;
    private static PluginConfigItem draggingSliderItem = null;
    private static int draggingSliderX = 0;
    private static int draggingSliderW = 150;
    private static int lastDragY = -1;
    private static int dragStartY = -1;
    private static boolean wasDrag = false;

    // Modal Dimensions - fits cleanly within standard 512x334 interface rectangle like the Bank interface
    public static final int MODAL_WIDTH = 488;
    public static final int MODAL_HEIGHT = 308;

    public static boolean isModalOpen() {
        return modalOpen;
    }

    public static boolean isSearchFocused() {
        return modalOpen && ((searchFocused && (currentModalTab == 0 || currentModalTab == 1 || currentModalTab == 2))
                || (currentModalTab == 3 && editingStringKey != null));
    }

    private static void commitStringEdit(PluginManager pm) {
        if (editingStringKey == null) return;
        if (pm != null && configTarget != null) {
            List<PluginConfigItem> items = getVisibleConfigItems(pm, configTarget);
            if (items != null) {
                for (PluginConfigItem item : items) {
                    if (editingStringKey.equals(item.getKey())) {
                        pm.setConfigValue(configTarget, item, editingStringValue != null ? editingStringValue : "");
                        break;
                    }
                }
            }
        }
        capturingKeybindKey = null;
        editingStringKey = null;
        editingStringValue = "";
        editingStringCursor = 0;
        editorLines = null;
        editorLineStarts = null;
    }

    public static void handleKeyChar(int ch) {
        if (!isSearchFocused()) {
            return;
        }
        if (currentModalTab == 3 && editingStringKey != null) {
            if (editingStringValue == null) editingStringValue = "";
            int len = editingStringValue.length();
            if (editingStringCursor < 0) editingStringCursor = 0;
            if (editingStringCursor > len) editingStringCursor = len;

            if (ch == 1) {
                if (editingStringCursor > 0) editingStringCursor--;
            } else if (ch == 2) {
                if (editingStringCursor < len) editingStringCursor++;
            } else if (ch == 1000) {
                editingStringCursor = 0;
            } else if (ch == 1001) {
                editingStringCursor = len;
            } else if (ch == 8) {
                if (editingStringCursor > 0) {
                    editingStringValue = editingStringValue.substring(0, editingStringCursor - 1)
                            + editingStringValue.substring(editingStringCursor);
                    editingStringCursor--;
                }
            } else if (ch == 10 || ch == 13) {
                commitStringEdit(PluginManager.get());
            } else if (ch == 27) {
                capturingKeybindKey = null;
        editingStringKey = null;
                editingStringValue = "";
                editingStringCursor = 0;
                editorLines = null;
                editorLineStarts = null;
            } else if (ch >= 32 && ch <= 126 && len < 1024) {
                editingStringValue = editingStringValue.substring(0, editingStringCursor)
                        + (char) ch
                        + editingStringValue.substring(editingStringCursor);
                editingStringCursor++;
            }
            return;
        }
        if (ch == 8) {
            if (!searchQuery.isEmpty()) {
                searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
                scrollOffset = 0;
            }
        } else if (ch == 10 || ch == 13 || ch == 27) {
            searchFocused = false;
        } else if (ch >= 32 && ch <= 126 && searchQuery.length() < 40) {
            searchQuery += (char) ch;
            scrollOffset = 0;
        }
    }

    public static void openModal(int tab) {
        modalOpen = true;
        searchFocused = false;
        currentModalTab = (!PluginManager.isScriptsAvailable() && tab == 1) ? 0 : tab;
        if (currentModalTab == 2) {
            PluginRepoClient.ensureLoaded();
        }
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
        commitStringEdit(PluginManager.get());
        modalOpen = false;
        searchFocused = false;
        configTarget = null;
        scrollOffset = 0;
        openDropdownKey = null;
        dropdownScrollOffset = 0;
        isDragging = false;
        isDraggingScrollBar = false;
        isDraggingDropdown = false;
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
        if (currentModalTab == 3 && openDropdownKey != null) {
            int maxDropScroll = getOpenDropdownMaxScroll(pm);
            if (maxDropScroll > 0) {
                dropdownScrollOffset += notches * DROPDOWN_ROW_H;
                if (dropdownScrollOffset < 0) dropdownScrollOffset = 0;
                if (dropdownScrollOffset > maxDropScroll) dropdownScrollOffset = maxDropScroll;
                return;
            }
        }
        scrollOffset += notches * 30;
        clampScroll(pm);
    }

    private static int[] getOpenDropdownBounds(PluginManager pm) {
        if (openDropdownKey == null || configTarget == null || currentModalTab != 3) return null;
        List<PluginConfigItem> items = getVisibleConfigItems(pm, configTarget);
        if (items == null) return null;
        int vw = getModalAreaWidth();
        int vh = getModalAreaHeight();
        int mx = Math.max(0, (vw - MODAL_WIDTH) / 2);
        int my = Math.max(0, (vh - MODAL_HEIGHT) / 2);
        int wellX = mx + 12;
        int wellW = MODAL_WIDTH - 24;
        int contentY = getContentAreaY();
        int contentH = getContentAreaHeight();
        int headerH = getConfigHeaderHeight();
        int wellInnerX = wellX + 2;
        int wellInnerW = wellW - 4 - 16;

        int rowY = contentY + headerH + 2 - scrollOffset;
        String lastSection = null;
        for (int i = 0; i < items.size(); i++) {
            PluginConfigItem item = items.get(i);
            String section = item.getSection();
            if (section != null && !section.isEmpty() && !section.equals(lastSection)) {
                lastSection = section;
                rowY += 20;
            }
            if (openDropdownKey.equals(item.getKey())) {
                String[] choices = item.getChoices();
                if (choices == null || choices.length == 0) return null;
                int visibleCount = Math.min(DROPDOWN_MAX_VISIBLE, choices.length);
                int dropH = visibleCount * DROPDOWN_ROW_H + 2;
                int dropX = wellInnerX + wellInnerW - DROPDOWN_WIDTH;
                int dropY = rowY + 31;
                int maxWellBottom = contentY + contentH - 2;
                if (dropY + dropH > maxWellBottom) {
                    dropY = Math.max(contentY + headerH + 2, rowY + 1 - dropH);
                }
                if (dropY + dropH > maxWellBottom) {
                    dropH = Math.max(DROPDOWN_ROW_H + 2, maxWellBottom - dropY);
                }
                return new int[]{dropX, dropY, DROPDOWN_WIDTH, dropH, i, choices.length};
            }
            rowY += 32;
        }
        return null;
    }

    private static int getOpenDropdownMaxScroll(PluginManager pm) {
        int[] b = getOpenDropdownBounds(pm);
        if (b == null) return 0;
        int totalH = b[5] * DROPDOWN_ROW_H + 2;
        return Math.max(0, totalH - b[3]);
    }

    private static boolean matchesSearch(String name, String desc, String author) {
        if (searchQuery == null || searchQuery.isEmpty()) {
            return true;
        }
        String q = searchQuery.toLowerCase(java.util.Locale.ROOT);
        if (name != null && name.toLowerCase(java.util.Locale.ROOT).contains(q)) {
            return true;
        }
        if (desc != null && desc.toLowerCase(java.util.Locale.ROOT).contains(q)) {
            return true;
        }
        return author != null && author.toLowerCase(java.util.Locale.ROOT).contains(q);
    }

    private static List<ClientPlugin> getFilteredPlugins(PluginManager pm) {
        List<ClientPlugin> filtered = new java.util.ArrayList<>();
        if (pm == null || pm.getPlugins() == null) return filtered;
        for (ClientPlugin p : pm.getPlugins()) {
            if (matchesSearch(p.getName(), p.getDescription(), null)) {
                filtered.add(p);
            }
        }
        return filtered;
    }

    private static List<ClientScript> getFilteredScripts(PluginManager pm) {
        List<ClientScript> filtered = new java.util.ArrayList<>();
        if (pm == null || pm.getScripts() == null) return filtered;
        for (ClientScript s : pm.getScripts()) {
            if (matchesSearch(s.getName(), s.getDescription(), null)) {
                filtered.add(s);
            }
        }
        return filtered;
    }

    public static int getContentHeight(PluginManager pm) {
        int contentH = getContentAreaHeight();
        if (pm == null) return contentH;
        if (currentModalTab == 0) {
            return getFilteredPlugins(pm).size() * 38 + 34;
        } else if (currentModalTab == 1) {
            if (!PluginManager.isScriptsAvailable()) return contentH;
            return getFilteredScripts(pm).size() * 38 + 34;
        } else if (currentModalTab == 2) {
            List<PluginRepoClient.RepoEntry> entries = getFilteredRepoEntries();
            return entries.size() * 38 + 34;
        } else if (currentModalTab == 3) {
            if (configTarget == null) {
                return contentH;
            }
            List<PluginConfigItem> items = getVisibleConfigItems(pm, configTarget);
            if (items == null || items.isEmpty()) return contentH;
            int totalH = getConfigHeaderHeight() + 4;
            String lastSection = null;
            for (int i = 0; i < items.size(); i++) {
                String section = items.get(i).getSection();
                if (section != null && !section.isEmpty() && !section.equals(lastSection)) {
                    lastSection = section;
                    totalH += 20;
                }
                totalH += 32;
            }
            return totalH;
        }
        return contentH;
    }

    public static List<PluginConfigItem> getVisibleConfigItems(PluginManager pm, Object target) {
        List<PluginConfigItem> rawItems = (target instanceof ClientPlugin) ? ((ClientPlugin) target).getConfigItems()
                : (target instanceof ClientScript) ? ((ClientScript) target).getConfigItems() : null;
        if (rawItems == null || rawItems.isEmpty()) return rawItems;
        List<PluginConfigItem> visible = new java.util.ArrayList<>();
        for (PluginConfigItem item : rawItems) {
            String depKey = item.getVisibleWhen();
            if (depKey == null || depKey.isEmpty() || pm == null) {
                visible.add(item);
                continue;
            }
            PluginConfigItem dep = null;
            for (PluginConfigItem candidate : rawItems) {
                if (depKey.equals(candidate.getKey())) {
                    dep = candidate;
                    break;
                }
            }
            if (dep == null || pm.getConfigBoolean(target, dep)) {
                visible.add(item);
            }
        }
        return visible;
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
            int availH = contentH - 26;
            int totalH = getContentHeight(pm);
            return Math.max(0, totalH - availH);
        } else if (currentModalTab == 3) {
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

    private static void applySliderValue(PluginManager pm, PluginConfigItem item, int pointerX, int trackX, int trackW) {
        if (pm == null || item == null || configTarget == null) return;
        int minV = item.getMinValue();
        int maxV = Math.max(minV + 1, item.getMaxValue());
        int step = Math.max(1, item.getStepValue());
        int clampedX = Math.max(trackX, Math.min(trackX + trackW, pointerX));
        int raw = minV + (int) Math.round(((double) (clampedX - trackX) / (double) trackW) * (maxV - minV));
        int snapped = minV + ((raw - minV + step / 2) / step) * step;
        snapped = Math.max(minV, Math.min(maxV, snapped));
        int current = pm.getConfigInt(configTarget, item);
        if (snapped != current) {
            pm.setConfigValue(configTarget, item, snapped);
        }
    }

    private static boolean tryBeginSliderDrag(PluginManager pm, int mx, int my, int maxScroll) {
        if (pm == null || currentModalTab != 3 || configTarget == null || openDropdownKey != null) return false;
        List<PluginConfigItem> items = getVisibleConfigItems(pm, configTarget);
        if (items == null || items.isEmpty()) return false;
        int modalX = Math.max(0, (getModalAreaWidth() - MODAL_WIDTH) / 2);
        int contentX = modalX + 10;
        int contentW = MODAL_WIDTH - 20;
        int contentY = getContentAreaY();
        int contentH = getContentAreaHeight();
        int headerH = getConfigHeaderHeight();
        int sbX = modalX + MODAL_WIDTH - 28;
        int wellInnerX = contentX + 1;
        int wellInnerW = (maxScroll > 0) ? (sbX - wellInnerX) : (contentW - 2);
        int trackW = 150;
        int trackX = wellInnerX + wellInnerW - trackW;

        int rowY = contentY + headerH + 2 - scrollOffset;
        String lastSection = null;
        for (PluginConfigItem item : items) {
            String section = item.getSection();
            if (section != null && !section.isEmpty() && !section.equals(lastSection)) {
                lastSection = section;
                rowY += 20;
            }
            if (item.getType() == PluginConfigItem.Type.SLIDER
                    && rowY + 32 >= contentY + headerH && rowY <= contentY + contentH) {
                if (mx >= trackX && mx <= trackX + trackW && my >= rowY + 1 && my <= rowY + 31) {
                    draggingSliderItem = item;
                    draggingSliderX = trackX;
                    draggingSliderW = trackW;
                    applySliderValue(pm, item, mx, trackX, trackW);
                    return true;
                }
            }
            rowY += 32;
        }
        return false;
    }

    public static void processInput(Game game) {
        if (!modalOpen || game == null) {
            isDragging = false;
            isDraggingScrollBar = false;
            draggingSliderItem = null;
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
                } else if (tryBeginSliderDrag(pm, mx, my, maxScroll)) {
                    isDragging = true;
                    isDraggingScrollBar = false;
                    isDraggingDropdown = false;
                    lastDragY = my;
                    dragStartY = my;
                    wasDrag = true;
                } else if (isContentAreaAt(game.mouseX, game.mouseY)) {
                    int[] dropBounds = getOpenDropdownBounds(pm);
                    isDragging = true;
                    isDraggingScrollBar = false;
                    isDraggingDropdown = (dropBounds != null && mx >= dropBounds[0] && mx <= dropBounds[0] + dropBounds[2]
                            && my >= dropBounds[1] && my <= dropBounds[1] + dropBounds[3]);
                    lastDragY = my;
                    dragStartY = my;
                    wasDrag = false;
                }
            } else {
                if (Math.abs(my - dragStartY) > 5) {
                    wasDrag = true;
                }
                if (draggingSliderItem != null) {
                    applySliderValue(pm, draggingSliderItem, mx, draggingSliderX, draggingSliderW);
                    wasDrag = true;
                } else if (isDraggingDropdown) {
                    int maxDropScroll = getOpenDropdownMaxScroll(pm);
                    if (maxDropScroll > 0) {
                        int deltaY = my - lastDragY;
                        if (deltaY != 0) {
                            dropdownScrollOffset -= deltaY;
                            if (dropdownScrollOffset < 0) dropdownScrollOffset = 0;
                            if (dropdownScrollOffset > maxDropScroll) dropdownScrollOffset = maxDropScroll;
                        }
                    }
                } else if (maxScroll > 0) {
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
            isDraggingDropdown = false;
            draggingSliderItem = null;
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
            game.aTextDrawingArea_1271.textCenterShadow(0xff981f, centerX, "PLUGIN HUB", currentY + textTop, true);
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
        // Subtle carved header bar behind title
        g.fillRect(mx + 3, my + 3, MODAL_WIDTH - 6, 24, 0x3b3227, 255);

        // 2. Centered Header in Authentic RuneScape Gold with drop shadow
        String title = scriptsAvailable ? ClientSettings.SERVER_NAME + " PLUGIN & SCRIPT HUB" : ClientSettings.SERVER_NAME + " PLUGIN HUB";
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

        int updateCount = PluginRepoClient.countUpdatesAvailable(pm);
        String onlineLabel = updateCount > 0 ? "Online Repo (" + updateCount + ")" : "Online Repo";
        int numTabs = scriptsAvailable ? 3 : 2;
        int tabW = contentW / numTabs;
        drawSubTab(g, contentX, tabY, tabW, tabH, "Plugins", currentModalTab == 0);
        if (scriptsAvailable) {
            drawSubTab(g, contentX + tabW, tabY, tabW, tabH, "Scripts", currentModalTab == 1);
            drawSubTab(g, contentX + (tabW * 2), tabY, contentW - (tabW * 2), tabH, onlineLabel, currentModalTab == 2);
        } else {
            drawSubTab(g, contentX + tabW, tabY, contentW - tabW, tabH, onlineLabel, currentModalTab == 2);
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
            drawSearchBar(g, wellInnerX + 4, contentY + 2, wellInnerW - 8, 20);
            drawEtchedLine(g, wellInnerX, contentY + 25, wellInnerW);
            try {
                DrawingArea.setDrawingArea(contentY + contentH - 1, wellInnerX, wellInnerX + wellInnerW, contentY + 26);
                drawPluginsList(g, pm, wellInnerX, contentY + 28 - scrollOffset, wellInnerW);
            } finally {
                DrawingArea.defaultDrawingAreaSize();
            }
        } else if (currentModalTab == 1) {
            drawSearchBar(g, wellInnerX + 4, contentY + 2, wellInnerW - 8, 20);
            drawEtchedLine(g, wellInnerX, contentY + 25, wellInnerW);
            try {
                DrawingArea.setDrawingArea(contentY + contentH - 1, wellInnerX, wellInnerX + wellInnerW, contentY + 26);
                drawScriptsList(g, pm, wellInnerX, contentY + 28 - scrollOffset, wellInnerW);
            } finally {
                DrawingArea.defaultDrawingAreaSize();
            }
        } else if (currentModalTab == 2) {
            drawSubTab(g, wellInnerX + 4, contentY + 2, 72, 22, "Plugins", currentRepoSubTab == 0);
            drawSubTab(g, wellInnerX + 79, contentY + 2, 72, 22, "Scripts", currentRepoSubTab == 1);
            int searchX = wellInnerX + 155;
            int searchRight = (updateCount > 0) ? (wellInnerX + wellInnerW - 148) : (wellInnerX + wellInnerW - 68);
            if (searchRight - searchX >= 60) {
                drawSearchBar(g, searchX, contentY + 3, searchRight - searchX, 20);
            }
            if (updateCount > 0) {
                String updAllLabel = PluginRepoClient.getBusyEntryId() != null ? "Updating..." : "Update All";
                drawStoneButton(g, wellInnerX + wellInnerW - 144, contentY + 2, 76, 22, updAllLabel, 0x55d0ff, false);
            }
            String refreshLabel = PluginRepoClient.isLoading() ? "Loading..." : "Refresh";
            drawStoneButton(g, wellInnerX + wellInnerW - 64, contentY + 2, 62, 22, refreshLabel, 0xffd700, false);
            drawEtchedLine(g, wellInnerX, contentY + 25, wellInnerW);

            try {
                DrawingArea.setDrawingArea(contentY + contentH - 1, wellInnerX, wellInnerX + wellInnerW, contentY + 26);
                drawRepoList(g, pm, wellInnerX, contentY + 28 - scrollOffset, wellInnerW);
            } finally {
                DrawingArea.defaultDrawingAreaSize();
            }
        } else if (currentModalTab == 3) {
            if (configTarget instanceof ClientScript && !scriptsAvailable) {
                configTarget = null;
            }
            if (configTarget != null) {
                String name = (configTarget instanceof ClientPlugin) ? ((ClientPlugin) configTarget).getName()
                        : (configTarget instanceof ClientScript) ? ((ClientScript) configTarget).getName() : "Config";
                String desc = (configTarget instanceof ClientPlugin) ? ((ClientPlugin) configTarget).getDescription()
                        : (configTarget instanceof ClientScript) ? ((ClientScript) configTarget).getDescription() : null;
                int headerH = getConfigHeaderHeight();

                g.drawStringBoldTruncated("Settings: " + name, wellInnerX + 8, contentY + 16, wellInnerW - 72, 0xff981f, true);
                drawStoneButton(g, wellInnerX + wellInnerW - 58, contentY + 2, 56, 20, "< Back", 0xffd700, false);
                if (desc != null && !desc.isEmpty()) {
                    g.drawStringTruncated(desc, wellInnerX + 8, contentY + 30, wellInnerW - 16, 0xa09484, false);
                    drawEtchedLine(g, wellInnerX, contentY + 36, wellInnerW);
                } else {
                    drawEtchedLine(g, wellInnerX, contentY + 22, wellInnerW);
                }

                try {
                    DrawingArea.setDrawingArea(contentY + contentH - 1, wellInnerX, wellInnerX + wellInnerW, contentY + headerH);
                    drawConfigEditor(g, pm, wellInnerX, contentY + headerH + 2 - scrollOffset, wellInnerW);
                    drawConfigDropdownOverlay(g, pm, wellInnerX, wellInnerW, contentY, contentH, headerH);
                } finally {
                    DrawingArea.defaultDrawingAreaSize();
                }
                drawConfigStringEditorOverlay(g, pm, wellInnerX, wellInnerW, contentY, contentH, headerH);
            } else {
                currentModalTab = 0;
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
        // Bevel layer 1 (outer stone highlight & shadow)
        g.drawHorizontalLine(x + 1, y + 1, w - 2, 0x6e5f4d);
        g.drawVerticalLine(x + 1, y + 1, h - 2, 0x6e5f4d);
        g.drawHorizontalLine(x + 1, y + h - 2, w - 2, 0x191510);
        g.drawVerticalLine(x + w - 2, y + 1, h - 2, 0x191510);
        // Bevel layer 2 (inner stone frame)
        g.drawHorizontalLine(x + 2, y + 2, w - 4, 0x524638);
        g.drawVerticalLine(x + 2, y + 2, h - 4, 0x524638);
        g.drawHorizontalLine(x + 2, y + h - 3, w - 4, 0x221d17);
        g.drawVerticalLine(x + w - 3, y + 2, h - 4, 0x221d17);
        // Warm RS2 stone panel background
        g.fillRect(x + 3, y + 3, w - 6, h - 6, 0x322b23, 255);
        // Classic 377 corner stone rivets
        g.fillRect(x + 4, y + 4, 2, 2, 0x6e5f4d, 255);
        g.fillRect(x + w - 6, y + 4, 2, 2, 0x6e5f4d, 255);
        g.fillRect(x + 4, y + h - 6, 2, 2, 0x6e5f4d, 255);
        g.fillRect(x + w - 6, y + h - 6, 2, 2, 0x6e5f4d, 255);
    }

    private static void drawStoneWell(PluginGraphics g, int x, int y, int w, int h) {
        // Outer dark stone border
        g.drawRect(x, y, w, h, 0x3b3227);
        // Recessed well fill
        g.fillRect(x + 1, y + 1, w - 2, h - 2, 0x1c1813, 255);
        // Inner shadow on top and left
        g.drawHorizontalLine(x + 1, y + 1, w - 2, 0x0f0c09);
        g.drawVerticalLine(x + 1, y + 1, h - 2, 0x0f0c09);
        // Inner subtle highlight on bottom and right
        g.drawHorizontalLine(x + 1, y + h - 2, w - 2, 0x443a2e);
        g.drawVerticalLine(x + w - 2, y + 1, h - 2, 0x443a2e);
    }

    private static void drawEtchedLine(PluginGraphics g, int x, int y, int w) {
        // Carved stone groove: dark shadow line above, light highlight line below
        g.drawHorizontalLine(x, y, w, 0x16120e);
        g.drawHorizontalLine(x, y + 1, w, 0x625443);
    }

    private static void drawCloseButton(PluginGraphics g, int x, int y, int size) {
        // Authentic 377 beveled red stone close button
        g.drawRect(x, y, size, size, 0x010101);
        g.drawHorizontalLine(x + 1, y + 1, size - 2, 0xc43636);
        g.drawVerticalLine(x + 1, y + 1, size - 2, 0xc43636);
        g.drawHorizontalLine(x + 1, y + size - 2, size - 2, 0x450909);
        g.drawVerticalLine(x + size - 2, y + 1, size - 2, 0x450909);
        g.fillRect(x + 2, y + 2, size - 4, size - 4, 0x861818, 255);
        // Crisp pixel-art 'X' with 1px drop shadow (centered in 18x18 box)
        int cx = x + 4;
        int cy = y + 4;
        int span = size - 10;
        for (int i = 0; i <= span; i++) {
            g.fillRect(cx + i + 1, cy + i + 1, 2, 2, 0x2a0505, 255);
            g.fillRect(cx + span - i + 1, cy + i + 1, 2, 2, 0x2a0505, 255);
        }
        for (int i = 0; i <= span; i++) {
            g.fillRect(cx + i, cy + i, 2, 2, 0xf2e6d0, 255);
            g.fillRect(cx + span - i, cy + i, 2, 2, 0xf2e6d0, 255);
        }
    }

    private static void drawSubTab(PluginGraphics g, int x, int y, int w, int h, String label, boolean selected) {
        g.drawRect(x, y, w, h, 0x010101);
        if (selected) {
            // Selected tab: warm RS2 stone, merges into content area
            g.fillRect(x + 1, y + 1, w - 2, h, 0x322b23, 255);
            g.drawHorizontalLine(x + 1, y + 1, w - 2, 0x766654);
            g.drawHorizontalLine(x + 1, y + 2, w - 2, 0x5c5040);
            g.drawVerticalLine(x + 1, y + 1, h - 1, 0x6e5f4d);
            g.drawVerticalLine(x + w - 2, y + 1, h - 1, 0x191510);
            g.drawHorizontalLine(x + 1, y + h, w - 2, 0x322b23);
            g.drawStringBold(label, x + (w - g.getTextWidthBold(label)) / 2, y + (h / 2) + 4, 0xff981f, true);
        } else {
            // Unselected tab: recessed dark stone
            g.fillRect(x + 1, y + 1, w - 2, h - 2, 0x211c16, 255);
            g.drawHorizontalLine(x + 1, y + 1, w - 2, 0x3b3227);
            g.drawVerticalLine(x + 1, y + 1, h - 2, 0x3b3227);
            g.drawHorizontalLine(x + 1, y + h - 1, w - 2, 0x383025);
            g.drawVerticalLine(x + w - 2, y + 1, h - 2, 0x14110e);
            g.drawString(label, x + (w - g.getTextWidth(label)) / 2, y + (h / 2) + 4, 0xa89b88, true);
        }
    }

    private static void drawSegmentedFooter(PluginGraphics g, int x, int y, int w1, int w2, int h) {
        drawStoneButton(g, x + 2, y + 1, w1 - 5, h - 2, "Open Files", 0xff981f, false);
        drawStoneButton(g, x + w1 + 3, y + 1, w2 - 5, h - 2, "Reload Extensions", 0xff981f, false);
    }

    private static void drawSegmentedToggleGroup(PluginGraphics g, int x, int y, int toggleW, int gearW, int h, boolean enabled, String toggleText) {
        int totalW = toggleW + gearW;
        g.drawRect(x, y, totalW, h, 0x010101);

        // Toggle segment (left) - muted authentic RS2 emerald or stone
        int fill = enabled ? 0x245228 : 0x362f26;
        int hl = enabled ? 0x438e49 : 0x55493a;
        int sh = enabled ? 0x142e16 : 0x191510;
        int txtColor = enabled ? 0x8cff8c : 0xb0a390;
        g.fillRect(x + 1, y + 1, toggleW - 1, h - 2, fill, 255);
        g.drawHorizontalLine(x + 1, y + 1, toggleW - 1, hl);
        g.drawVerticalLine(x + 1, y + 1, h - 2, hl);
        g.drawHorizontalLine(x + 1, y + h - 2, toggleW - 1, sh);
        g.drawStringBold(toggleText, x + (toggleW - g.getTextWidth(toggleText)) / 2, y + (h / 2) + 4, txtColor, true);

        // Center divider line
        g.drawVerticalLine(x + toggleW, y, h, 0x010101);

        // CFG segment (right) - pixel-art gear icon
        int cfgFill = 0x42382c;
        g.fillRect(x + toggleW + 1, y + 1, gearW - 2, h - 2, cfgFill, 255);
        g.drawHorizontalLine(x + toggleW + 1, y + 1, gearW - 2, 0x6c5c49);
        g.drawHorizontalLine(x + toggleW + 1, y + h - 2, gearW - 2, 0x1c1712);
        g.drawVerticalLine(x + totalW - 2, y + 1, h - 2, 0x1c1712);
        drawGearIcon(g, x + toggleW + (gearW / 2), y + (h / 2), 0xffb833, 0x1a1510, cfgFill);
    }

    private static void drawSegmentedScriptGroup(PluginGraphics g, int x, int y, int stopW, int pauseW, int gearW, int h, boolean paused) {
        int totalW = stopW + pauseW + gearW;
        g.drawRect(x, y, totalW, h, 0x010101);

        // Stop segment (left) - crimson square icon
        g.fillRect(x + 1, y + 1, stopW - 1, h - 2, 0x5a1818, 255);
        g.drawHorizontalLine(x + 1, y + 1, stopW - 1, 0x8a2626);
        g.drawVerticalLine(x + 1, y + 1, h - 2, 0x8a2626);
        g.drawHorizontalLine(x + 1, y + h - 2, stopW - 1, 0x300c0c);
        drawStopIcon(g, x + (stopW / 2), y + (h / 2), 0xff8a8a, 0x2a0808);

        // Divider 1
        g.drawVerticalLine(x + stopW, y, h, 0x010101);

        // Pause / Resume segment (middle) - emerald play when paused, amber pause when running
        int pFill = paused ? 0x245228 : 0x544014;
        int pHl = paused ? 0x438e49 : 0x866620;
        int pSh = paused ? 0x142e16 : 0x2c220a;
        g.fillRect(x + stopW + 1, y + 1, pauseW - 1, h - 2, pFill, 255);
        g.drawHorizontalLine(x + stopW + 1, y + 1, pauseW - 1, pHl);
        g.drawHorizontalLine(x + stopW + 1, y + h - 2, pauseW - 1, pSh);
        if (paused) {
            drawPlayIcon(g, x + stopW + (pauseW / 2), y + (h / 2), 0x8cff8c, 0x102812);
        } else {
            drawPauseIcon(g, x + stopW + (pauseW / 2), y + (h / 2), 0xffd700, 0x241a06);
        }

        // Divider 2
        g.drawVerticalLine(x + stopW + pauseW, y, h, 0x010101);

        // CFG segment (right) - pixel-art gear icon
        int cfgFill = 0x42382c;
        g.fillRect(x + stopW + pauseW + 1, y + 1, gearW - 2, h - 2, cfgFill, 255);
        g.drawHorizontalLine(x + stopW + pauseW + 1, y + 1, gearW - 2, 0x6c5c49);
        g.drawHorizontalLine(x + stopW + pauseW + 1, y + h - 2, gearW - 2, 0x1c1712);
        g.drawVerticalLine(x + totalW - 2, y + 1, h - 2, 0x1c1712);
        drawGearIcon(g, x + stopW + pauseW + (gearW / 2), y + (h / 2), 0xffb833, 0x1a1510, cfgFill);
    }

    private static void drawGearIcon(PluginGraphics g, int cx, int cy, int color, int shadow, int holeFill) {
        // 1px drop shadow
        g.fillRect(cx, cy - 4, 3, 11, shadow, 255);
        g.fillRect(cx - 4, cy, 11, 3, shadow, 255);
        g.fillRect(cx - 3, cy - 3, 2, 2, shadow, 255);
        g.fillRect(cx + 4, cy - 3, 2, 2, shadow, 255);
        g.fillRect(cx - 3, cy + 4, 2, 2, shadow, 255);
        g.fillRect(cx + 4, cy + 4, 2, 2, shadow, 255);
        g.fillRect(cx - 2, cy - 2, 7, 7, shadow, 255);
        // Main gear
        g.fillRect(cx - 1, cy - 5, 3, 11, color, 255);
        g.fillRect(cx - 5, cy - 1, 11, 3, color, 255);
        g.fillRect(cx - 4, cy - 4, 2, 2, color, 255);
        g.fillRect(cx + 3, cy - 4, 2, 2, color, 255);
        g.fillRect(cx - 4, cy + 3, 2, 2, color, 255);
        g.fillRect(cx + 3, cy + 3, 2, 2, color, 255);
        g.fillRect(cx - 3, cy - 3, 7, 7, color, 255);
        // Center axle hole
        g.fillRect(cx - 1, cy - 1, 3, 3, holeFill, 255);
    }

    private static void drawStopIcon(PluginGraphics g, int cx, int cy, int color, int shadow) {
        g.fillRect(cx - 3, cy - 3, 8, 8, shadow, 255);
        g.fillRect(cx - 4, cy - 4, 8, 8, color, 255);
    }

    private static void drawPauseIcon(PluginGraphics g, int cx, int cy, int color, int shadow) {
        g.fillRect(cx - 3, cy - 4, 3, 10, shadow, 255);
        g.fillRect(cx + 3, cy - 4, 3, 10, shadow, 255);
        g.fillRect(cx - 4, cy - 5, 3, 10, color, 255);
        g.fillRect(cx + 2, cy - 5, 3, 10, color, 255);
    }

    private static void drawPlayIcon(PluginGraphics g, int cx, int cy, int color, int shadow) {
        int sx = cx - 2;
        for (int col = 0; col < 5; col++) {
            int colH = 9 - (col * 2);
            int top = cy - (colH / 2);
            g.fillRect(sx + col + 1, top + 1, 1, colH, shadow, 255);
        }
        for (int col = 0; col < 5; col++) {
            int colH = 9 - (col * 2);
            int top = cy - (colH / 2);
            g.fillRect(sx + col, top, 1, colH, color, 255);
        }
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

    private static void drawSearchBar(PluginGraphics g, int x, int y, int w, int h) {
        int bg = searchFocused ? 0x17130f : 0x13100c;
        int border = searchFocused ? 0xff981f : 0x3b3227;
        g.fillRect(x, y, w, h, bg, 255);
        g.drawRect(x, y, w, h, border);
        g.drawHorizontalLine(x + 1, y + 1, w - 2, 0x090705);
        g.drawVerticalLine(x + 1, y + 1, h - 2, 0x090705);
        boolean hasQuery = searchQuery != null && !searchQuery.isEmpty();
        String prefix = "Search:";
        int prefixW = g.getTextWidthBold(prefix) + 5;
        g.drawStringBold(prefix, x + 6, y + 14, 0xff981f, true);
        int textX = x + 6 + prefixW;
        int textMaxW = (hasQuery ? (w - 28) : (w - 12)) - prefixW;
        if (hasQuery) {
            String display = searchFocused ? (searchQuery + "_") : searchQuery;
            g.drawStringTruncated(display, textX, y + 14, textMaxW, 0xffffff, true);
            int clearX = x + w - 20;
            g.fillRect(clearX, y + 1, 19, h - 2, 0x382e23, 255);
            g.drawString("X", clearX + 6, y + 14, 0xff9090, true);
        } else {
            String placeholder = searchFocused ? "_" : "Type to filter...";
            int col = searchFocused ? 0xffffff : 0x7c7060;
            g.drawStringTruncated(placeholder, textX, y + 14, textMaxW, col, true);
        }
    }

    private static void drawPluginsList(PluginGraphics g, PluginManager pm, int x, int y, int w) {
        List<ClientPlugin> list = getFilteredPlugins(pm);
        int rowY = y;
        int i = 0;
        if (list != null && !list.isEmpty()) {
            for (; i < list.size(); i++) {
                if (rowY + 36 >= DrawingArea.topY && rowY <= DrawingArea.bottomY) {
                    ClientPlugin p = list.get(i);
                    int rowFill = (i % 2 == 0) ? 0x2a241d : 0x231e18;
                    g.fillRect(x, rowY, w, 38, rowFill, 255);
                    g.drawHorizontalLine(x, rowY, w, 0x16130f);
                    g.drawHorizontalLine(x, rowY + 37, w, 0x383025);

                    int groupW = 84;
                    int groupX = x + w - groupW - 4;
                    int btnY = rowY + 4;
                    int maxTextW = groupX - (x + 10) - 8;

                    String name = p.getName();
                    String ver = " v" + p.getVersion();
                    int verW = g.getTextWidth(ver);
                    int nameColor = p.isEnabled() ? 0xffd700 : 0xffffff;
                    int nameMaxW = Math.max(40, maxTextW - verW);
                    g.drawStringBoldTruncated(name, x + 10, rowY + 15, nameMaxW, nameColor, true);
                    int drawnNameW = Math.min(nameMaxW, g.getTextWidthBold(name));
                    g.drawString(ver, x + 10 + drawnNameW + 2, rowY + 15, 0x9c8e7a, true);
                    g.drawStringTruncated(p.getDescription(), x + 10, rowY + 30, maxTextW, 0xb5a794, true);

                    drawSegmentedToggleGroup(g, groupX, btnY, 50, 34, 30, p.isEnabled(), p.isEnabled() ? "ON" : "OFF");
                }
                rowY += 38;
            }
        } else if (searchQuery != null && !searchQuery.isEmpty()) {
            g.drawString("No matching plugins.", x + 10, y + 20, 0xa09484, true);
        }
    }

    private static void drawScriptsList(PluginGraphics g, PluginManager pm, int x, int y, int w) {
        List<ClientScript> list = getFilteredScripts(pm);
        int rowY = y;
        int i = 0;
        if (list != null && !list.isEmpty()) {
            for (; i < list.size(); i++) {
                if (rowY + 36 >= DrawingArea.topY && rowY <= DrawingArea.bottomY) {
                    ClientScript s = list.get(i);
                    int rowFill = (i % 2 == 0) ? 0x2a241d : 0x231e18;
                    g.fillRect(x, rowY, w, 38, rowFill, 255);
                    g.drawHorizontalLine(x, rowY, w, 0x16130f);
                    g.drawHorizontalLine(x, rowY + 37, w, 0x383025);

                    int btnY = rowY + 4;
                    int groupW = s.isRunning() ? (32 + 32 + 32) : (50 + 34);
                    int groupX = x + w - groupW - 4;
                    int maxTextW = groupX - (x + 10) - 8;

                    String name = s.getName();
                    String ver = " v" + s.getVersion();
                    int verW = g.getTextWidth(ver);
                    int nameColor = s.isRunning() ? 0xffd700 : 0xffffff;
                    int nameMaxW = Math.max(40, maxTextW - verW);
                    g.drawStringBoldTruncated(name, x + 10, rowY + 15, nameMaxW, nameColor, true);
                    int drawnNameW = Math.min(nameMaxW, g.getTextWidthBold(name));
                    g.drawString(ver, x + 10 + drawnNameW + 2, rowY + 15, 0x9c8e7a, true);
                    g.drawStringTruncated(s.getDescription() + " [" + s.getStatus() + "]", x + 10, rowY + 30, maxTextW, s.isRunning() ? 0x8cff8c : 0xb5a794, true);

                    if (s.isRunning()) {
                        drawSegmentedScriptGroup(g, groupX, btnY, 32, 32, 32, 30, s.isPaused());
                    } else {
                        drawSegmentedToggleGroup(g, groupX, btnY, 50, 34, 30, false, "START");
                    }
                }
                rowY += 38;
            }
        } else if (searchQuery != null && !searchQuery.isEmpty()) {
            g.drawString("No matching scripts.", x + 10, y + 20, 0xa09484, true);
        }
    }

    private static List<PluginRepoClient.RepoEntry> getFilteredRepoEntries() {
        List<PluginRepoClient.RepoEntry> all = PluginRepoClient.getEntries();
        List<PluginRepoClient.RepoEntry> filtered = new java.util.ArrayList<>();
        if (all == null) return filtered;
        boolean wantPlugin = (currentRepoSubTab == 0);
        for (PluginRepoClient.RepoEntry entry : all) {
            boolean isPlugin = "plugin".equalsIgnoreCase(entry.type);
            if (isPlugin == wantPlugin && matchesSearch(entry.name, entry.description, entry.author)) {
                filtered.add(entry);
            }
        }
        return filtered;
    }

    private static void drawRepoList(PluginGraphics g, PluginManager pm, int x, int y, int w) {
        if (PluginRepoClient.isLoading() && PluginRepoClient.getEntries().isEmpty()) {
            g.drawString("Fetching online repository index...", x + 10, y + 20, 0xa09484, false);
            return;
        }
        String err = PluginRepoClient.getLastError();
        List<PluginRepoClient.RepoEntry> allEntries = PluginRepoClient.getEntries();
        if ((allEntries == null || allEntries.isEmpty()) && err != null) {
            g.drawStringTruncated("Repo error: " + err, x + 10, y + 20, w - 20, 0xff6060, false);
            return;
        }
        List<PluginRepoClient.RepoEntry> entries = getFilteredRepoEntries();
        if (entries.isEmpty()) {
            String emptyMsg = (searchQuery != null && !searchQuery.isEmpty())
                    ? "No matching entries."
                    : ((currentRepoSubTab == 0)
                            ? "No plugins found in online repository."
                            : "No scripts found in online repository.");
            g.drawString(emptyMsg, x + 10, y + 20, 0xa09484, false);
            return;
        }

        int rowY = y;
        if (err != null && !err.isEmpty()) {
            g.fillRect(x, rowY, w, 20, 0x3b1818, 255);
            g.drawStringTruncated(err, x + 8, rowY + 14, w - 16, 0xff7070, false);
            rowY += 22;
        }
        int i = 0;
        String busyId = PluginRepoClient.getBusyEntryId();
        for (; i < entries.size(); i++) {
            if (rowY + 36 >= DrawingArea.topY && rowY <= DrawingArea.bottomY) {
                PluginRepoClient.RepoEntry entry = entries.get(i);
                int rowFill = (i % 2 == 0) ? 0x2a241d : 0x231e18;
                g.fillRect(x, rowY, w, 38, rowFill, 255);
                g.drawHorizontalLine(x, rowY, w, 0x16130f);
                g.drawHorizontalLine(x, rowY + 37, w, 0x383025);

                int btnW = 74;
                int btnX = x + w - btnW - 4;
                int maxTextW = btnX - (x + 10) - 8;

                String entryKey = entry.id.isEmpty() ? entry.name : entry.id;
                boolean isBusy = busyId != null && busyId.equals(entryKey);
                PluginRepoClient.InstallStatus status = PluginRepoClient.getInstallStatus(entry, pm);
                String verText = " v" + entry.version;
                if (status == PluginRepoClient.InstallStatus.UPDATE_AVAILABLE) {
                    SemVer installedVer = PluginRepoClient.findInstalledVersion(entry, pm);
                    if (installedVer != null) {
                        verText = " v" + installedVer + " -> v" + entry.version;
                    }
                }
                String meta = verText + " (" + entry.author + ")";
                int metaW = g.getTextWidth(meta);
                int nameMaxW = Math.max(40, maxTextW - metaW);
                g.drawStringBoldTruncated(entry.name, x + 10, rowY + 15, nameMaxW, 0xffffff, true);
                int drawnNameW = Math.min(nameMaxW, g.getTextWidthBold(entry.name));
                g.drawString(meta, x + 10 + drawnNameW + 2, rowY + 15, 0x9c8e7a, true);
                g.drawStringTruncated(entry.description, x + 10, rowY + 30, maxTextW, 0xb5a794, true);
                String btnLabel;
                int btnColor;
                if (isBusy) {
                    btnLabel = "...";
                    btnColor = 0xa09484;
                } else if (status == PluginRepoClient.InstallStatus.INCOMPATIBLE) {
                    btnLabel = "API " + entry.minApi;
                    btnColor = 0xff6060;
                } else if (status == PluginRepoClient.InstallStatus.UPDATE_AVAILABLE) {
                    btnLabel = "Update";
                    btnColor = 0x55d0ff;
                } else if (status == PluginRepoClient.InstallStatus.UP_TO_DATE) {
                    btnLabel = "Remove";
                    btnColor = 0xe06060;
                } else {
                    btnLabel = "Install";
                    btnColor = 0x8cff8c;
                }
                drawStoneButton(g, btnX, rowY + 4, btnW, 30, btnLabel, btnColor, false);
            }
            rowY += 38;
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
        List<PluginConfigItem> items = getVisibleConfigItems(pm, configTarget);

        if (items == null || items.isEmpty()) {
            g.drawString("No configurable settings available.", x + 8, y + 16, 0xa09484, false);
            return;
        }

        int rowY = y;
        String lastSection = null;
        for (int i = 0; i < items.size(); i++) {
            PluginConfigItem item = items.get(i);
            String section = item.getSection();
            if (section != null && !section.isEmpty() && !section.equals(lastSection)) {
                lastSection = section;
                if (rowY + 20 >= DrawingArea.topY && rowY <= DrawingArea.bottomY) {
                    g.fillRect(x, rowY, w, 20, 0x1b1712, 255);
                    g.drawHorizontalLine(x, rowY, w, 0x4e4230);
                    g.drawHorizontalLine(x, rowY + 19, w, 0x322b22);
                    g.drawStringBold(section.toUpperCase(), x + 10, rowY + 14, 0xffd700, true);
                }
                rowY += 20;
            }
            if (rowY + 28 >= DrawingArea.topY && rowY <= DrawingArea.bottomY) {
                int rowFill = (i % 2 == 0) ? 0x26211b : 0x201b15;
                g.fillRect(x, rowY, w, 32, rowFill, 255);
                g.drawHorizontalLine(x, rowY, w, 0x16130f);
                g.drawHorizontalLine(x, rowY + 31, w, 0x322b22);

                int maxLabelW = (item.getType() == PluginConfigItem.Type.BOOLEAN) ? (w - 60 - 20)
                        : (item.getType() == PluginConfigItem.Type.INTEGER) ? (w - 126 - 20)
                        : (item.getType() == PluginConfigItem.Type.SLIDER) ? (w - 150 - 52)
                        : (item.getType() == PluginConfigItem.Type.COLOR) ? (w - 110 - 20)
                        : (item.getType() == PluginConfigItem.Type.KEYBIND) ? (w - 110 - 20)
                        : (item.getType() == PluginConfigItem.Type.CHOICE) ? (w - DROPDOWN_WIDTH - 20) : (w - 230);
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
                } else if (item.getType() == PluginConfigItem.Type.SLIDER) {
                    int currentVal = pm.getConfigInt(configTarget, item);
                    int minV = item.getMinValue();
                    int maxV = Math.max(minV + 1, item.getMaxValue());
                    int clamped = Math.max(minV, Math.min(maxV, currentVal));
                    int trackW = 150;
                    int trackX = x + w - trackW;
                    int trackY = rowY + 6;
                    int trackH = 20;
                    int fillW = (int) (((long) (clamped - minV) * (trackW - 4)) / (maxV - minV));
                    g.fillRect(trackX, trackY, trackW, trackH, 0x1a1712, 255);
                    g.drawRect(trackX, trackY, trackW, trackH, 0x4e4230);
                    if (fillW > 0) {
                        g.fillRect(trackX + 2, trackY + 2, fillW, trackH - 4, 0xb8860b, 255);
                    }
                    int knobX = Math.max(trackX + 2, Math.min(trackX + trackW - 6, trackX + 2 + fillW - 2));
                    g.fillRect(knobX, trackY + 1, 4, trackH - 2, 0xffd700, 255);
                    g.drawRightString(String.valueOf(clamped), trackX - 8, trackY + 14, 0xffd700);
                } else if (item.getType() == PluginConfigItem.Type.COLOR) {
                    int rgb = pm.getConfigInt(configTarget, item) & 0xffffff;
                    int boxW = 110;
                    int boxX = x + w - boxW;
                    int boxY = rowY + 3;
                    int boxH = 26;
                    g.fillRect(boxX, boxY, boxW, boxH, 0x2a251e, 255);
                    g.drawRect(boxX, boxY, boxW, boxH, 0x4e4230);
                    g.fillRect(boxX + 4, boxY + 4, 22, boxH - 8, rgb, 255);
                    g.drawRect(boxX + 4, boxY + 4, 22, boxH - 8, 0x010101);
                    g.drawString(formatHexRgb(rgb), boxX + 34, boxY + 17, 0xffd700, true);
                } else if (item.getType() == PluginConfigItem.Type.KEYBIND) {
                    boolean capturing = item.getKey().equals(capturingKeybindKey);
                    Object rawVal = pm.getConfigValue(configTarget, item);
                    String keyLabel = capturing ? "Press key..." : (rawVal == null || String.valueOf(rawVal).isEmpty() ? "None" : String.valueOf(rawVal));
                    int boxW = 110;
                    int boxX = x + w - boxW;
                    int boxY = rowY + 3;
                    int boxH = 26;
                    g.fillRect(boxX, boxY, boxW, boxH, capturing ? 0x3b2d14 : 0x2a251e, 255);
                    g.drawRect(boxX, boxY, boxW, boxH, capturing ? 0xffd700 : 0x4e4230);
                    g.drawCenteredStringShadow(keyLabel, boxX + boxW / 2, boxY + 17, capturing ? 0xffd700 : 0xffffff);
                } else if (item.getType() == PluginConfigItem.Type.CHOICE) {
                    String currentVal = String.valueOf(pm.getConfigValue(configTarget, item));
                    int dropX = x + w - DROPDOWN_WIDTH;
                    int btnY = rowY + 1;
                    int btnH = 30;
                    boolean isOpen = item.getKey().equals(openDropdownKey);

                    g.drawRect(dropX, btnY, DROPDOWN_WIDTH, btnH, 0x010101);
                    g.fillRect(dropX + 1, btnY + 1, DROPDOWN_WIDTH - 25, btnH - 2, isOpen ? 0x352e25 : 0x2a251e, 255);
                    g.drawHorizontalLine(dropX + 1, btnY + 1, DROPDOWN_WIDTH - 2, 0x52473a);
                    g.drawVerticalLine(dropX + 1, btnY + 1, btnH - 2, 0x52473a);
                    g.drawStringTruncated(currentVal, dropX + 8, btnY + 19, DROPDOWN_WIDTH - 34, 0xffd700, true);

                    // Arrow compartment [v] / [^]
                    int arrowX = dropX + DROPDOWN_WIDTH - 24;
                    g.drawVerticalLine(arrowX, btnY, btnH, 0x010101);
                    g.fillRect(arrowX + 1, btnY + 1, 22, btnH - 2, 0x3e3529, 255);
                    g.drawHorizontalLine(arrowX + 1, btnY + 1, 22, 0x655542);
                    g.drawStringBold(isOpen ? "^" : "v", arrowX + 8, btnY + 19, 0xffffff, true);
                } else {
                    int boxW = 220;
                    int boxX = x + w - boxW;
                    int boxY = rowY + 3;
                    int boxH = 24;
                    boolean isEditing = item.getKey().equals(editingStringKey);
                    Object rawVal = pm.getConfigValue(configTarget, item);
                    String strVal = isEditing ? editingStringValue : (rawVal != null ? String.valueOf(rawVal) : "");
                    String displayVal = strVal.isEmpty() ? "(click to edit)" : strVal;

                    g.fillRect(boxX, boxY, boxW, boxH, isEditing ? 0x1a1712 : 0x221d17, 255);
                    g.drawRect(boxX, boxY, boxW, boxH, isEditing ? 0xd9a84e : 0x4e4230);
                    g.drawStringTruncated(displayVal, boxX + 6, boxY + 17, boxW - 12,
                            isEditing ? 0xffffff : (strVal.isEmpty() ? 0x807566 : 0xe6d5a8), false);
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

    private static void drawConfigDropdownOverlay(PluginGraphics g, PluginManager pm, int wellInnerX, int wellInnerW, int contentY, int contentH, int headerH) {
        int[] b = getOpenDropdownBounds(pm);
        if (b == null) return;
        List<PluginConfigItem> items = getVisibleConfigItems(pm, configTarget);
        if (items == null || b[4] >= items.size()) return;
        PluginConfigItem item = items.get(b[4]);
        String[] choices = item.getChoices();
        if (choices == null || choices.length == 0) return;

        int dropX = b[0];
        int dropY = b[1];
        int dropW = b[2];
        int dropH = b[3];
        int maxDropScroll = Math.max(0, choices.length * DROPDOWN_ROW_H + 2 - dropH);
        if (dropdownScrollOffset > maxDropScroll) dropdownScrollOffset = maxDropScroll;
        if (dropdownScrollOffset < 0) dropdownScrollOffset = 0;

        g.fillRect(dropX, dropY, dropW, dropH, 0x1e1914, 248);
        g.drawRect(dropX, dropY, dropW, dropH, 0x655542);

        String currentVal = String.valueOf(pm.getConfigValue(configTarget, item));
        int listW = (maxDropScroll > 0) ? (dropW - 8) : (dropW - 2);
        int savedTopX = DrawingArea.topX;
        int savedTopY = DrawingArea.topY;
        int savedBottomX = DrawingArea.bottomX;
        int savedBottomY = DrawingArea.bottomY;
        try {
            int clipTopY = Math.max(savedTopY, dropY + 1);
            int clipBottomY = Math.min(savedBottomY, dropY + dropH - 1);
            DrawingArea.setDrawingArea(clipBottomY, Math.max(savedTopX, dropX + 1), Math.min(savedBottomX, dropX + 1 + listW), clipTopY);
            int optY = dropY + 1 - dropdownScrollOffset;
            for (int ci = 0; ci < choices.length; ci++) {
                if (optY + DROPDOWN_ROW_H >= dropY && optY <= dropY + dropH) {
                    boolean selected = choices[ci].equalsIgnoreCase(currentVal);
                    int bg = selected ? 0x3b3226 : ((ci % 2 == 0) ? 0x241f19 : 0x1e1914);
                    g.fillRect(dropX + 1, optY, listW, DROPDOWN_ROW_H, bg, 255);
                    g.drawHorizontalLine(dropX + 1, optY + DROPDOWN_ROW_H - 1, listW, 0x14100c);
                    g.drawStringTruncated(choices[ci], dropX + 8, optY + 15, listW - 14, selected ? 0xffd700 : 0xffffff, selected);
                }
                optY += DROPDOWN_ROW_H;
            }
        } finally {
            DrawingArea.setDrawingArea(savedBottomY, savedTopX, savedBottomX, savedTopY);
        }

        if (maxDropScroll > 0) {
            int trackX = dropX + dropW - 6;
            int trackY = dropY + 2;
            int trackH = dropH - 4;
            g.fillRect(trackX, trackY, 4, trackH, 0x14100c, 255);
            int thumbH = Math.max(10, (trackH * dropH) / (choices.length * DROPDOWN_ROW_H + 2));
            int avail = Math.max(0, trackH - thumbH);
            int thumbY = trackY + (avail * dropdownScrollOffset) / maxDropScroll;
            g.fillRect(trackX, thumbY, 4, thumbH, 0x766654, 255);
        }
    }

    private static int[] getStringEditorBounds(int wellInnerX, int wellInnerW, int contentY, int contentH, int headerH) {
        int edX = wellInnerX + 12;
        int edW = Math.max(200, wellInnerW - 24);
        int availH = Math.max(100, contentH - headerH);
        int edH = Math.min(166, availH - 12);
        int edY = contentY + headerH + Math.max(4, (availH - edH) / 2);
        return new int[]{edX, edY, edW, edH};
    }

    private static void wrapTextForWidth(PluginGraphics g, String text, int maxW, List<String> outLines, List<Integer> outStarts) {
        outLines.clear();
        outStarts.clear();
        if (text == null || text.isEmpty()) {
            outLines.add("");
            outStarts.add(0);
            return;
        }
        int start = 0;
        int len = text.length();
        while (start < len) {
            int end = start;
            int lastBreak = -1;
            while (end < len) {
                char c = text.charAt(end);
                if (c == ',' || c == ' ') {
                    lastBreak = end + 1;
                }
                if (g.getTextWidth(text.substring(start, end + 1)) > maxW) {
                    break;
                }
                end++;
            }
            if (end == start) {
                end = start + 1;
            } else if (end < len && lastBreak > start) {
                end = lastBreak;
            }
            outLines.add(text.substring(start, end));
            outStarts.add(start);
            start = end;
        }
    }

    private static void drawConfigStringEditorOverlay(PluginGraphics g, PluginManager pm, int wellInnerX, int wellInnerW,
            int contentY, int contentH, int headerH) {
        if (editingStringKey == null || configTarget == null) {
            return;
        }
        List<PluginConfigItem> items = getVisibleConfigItems(pm, configTarget);
        PluginConfigItem targetItem = null;
        if (items != null) {
            for (PluginConfigItem item : items) {
                if (editingStringKey.equals(item.getKey())) {
                    targetItem = item;
                    break;
                }
            }
        }
        if (targetItem == null) {
            return;
        }

        // Dim background over config list
        g.fillRect(wellInnerX, contentY + headerH, wellInnerW, contentH - headerH, 0x0a0907, 175);

        int[] b = getStringEditorBounds(wellInnerX, wellInnerW, contentY, contentH, headerH);
        int edX = b[0], edY = b[1], edW = b[2], edH = b[3];

        g.fillRect(edX, edY, edW, edH, 0x2a241d, 255);
        g.drawRect(edX, edY, edW, edH, 0x0e0c09);
        g.drawRect(edX + 1, edY + 1, edW - 2, edH - 2, 0x52473a);

        g.drawStringBoldTruncated("Edit: " + targetItem.getLabel(), edX + 10, edY + 18, edW - 20, 0xff981f, true);

        int inputX = edX + 10;
        int inputY = edY + 25;
        int inputW = edW - 20;
        int inputH = edH - 61;
        g.fillRect(inputX, inputY, inputW, inputH, 0x16130f, 255);
        g.drawRect(inputX, inputY, inputW, inputH, 0xd9a84e);

        String val = editingStringValue != null ? editingStringValue : "";
        int cursor = Math.max(0, Math.min(val.length(), editingStringCursor));
        if (editorLines == null) editorLines = new java.util.ArrayList<String>();
        if (editorLineStarts == null) editorLineStarts = new java.util.ArrayList<Integer>();
        wrapTextForWidth(g, val, inputW - 14, editorLines, editorLineStarts);
        lastEditorGraphics = g;

        int cursorLine = Math.max(0, editorLines.size() - 1);
        for (int li = 0; li < editorLines.size(); li++) {
            int lStart = editorLineStarts.get(li);
            int lEnd = lStart + editorLines.get(li).length();
            boolean isLast = (li == editorLines.size() - 1);
            if (cursor >= lStart && (cursor < lEnd || isLast)) {
                cursorLine = li;
                break;
            }
        }

        int lineH = 14;
        int maxLines = Math.max(1, (inputH - 8) / lineH);
        if (editorLines.size() <= maxLines) {
            editorStartLine = 0;
        } else {
            if (cursorLine < editorStartLine) {
                editorStartLine = cursorLine;
            } else if (cursorLine >= editorStartLine + maxLines) {
                editorStartLine = cursorLine - maxLines + 1;
            }
            if (editorStartLine > editorLines.size() - maxLines) {
                editorStartLine = editorLines.size() - maxLines;
            }
            if (editorStartLine < 0) editorStartLine = 0;
        }

        int textY = inputY + 16;
        int endLine = Math.min(editorLines.size(), editorStartLine + maxLines);
        for (int li = editorStartLine; li < endLine; li++) {
            String line = editorLines.get(li);
            g.drawString(line, inputX + 7, textY, 0xffffff, false);
            if (li == cursorLine) {
                int inLine = Math.max(0, Math.min(line.length(), cursor - editorLineStarts.get(li)));
                int caretX = inputX + 7 + g.getTextWidth(line.substring(0, inLine));
                g.drawVerticalLine(caretX, textY - 11, 13, 0xffd700);
            }
            textY += lineH;
        }

        int btnY = edY + edH - 28;
        int btnH = 22;
        int btnW = 64;
        drawColoredButton(g, edX + 10, btnY, btnW, btnH, "Clear", 0x4a2020, 0x6e3232, 0x281111, 0xffb0b0);
        drawColoredButton(g, edX + edW - 10 - btnW * 2 - 8, btnY, btnW, btnH, "Cancel", 0x332c23, 0x52473a, 0x181410, 0xffffff);
        drawColoredButton(g, edX + edW - 10 - btnW, btnY, btnW, btnH, "Save", 0x1b461f, 0x347c3c, 0x0f2611, 0x76ff76);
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
            searchFocused = false;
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
                // Tab 2: Online Repo
                if (cx >= contentX + (tabW * 2) && cx <= contentX + contentW) {
                    currentModalTab = 2;
                    configTarget = null;
                    scrollOffset = 0;
                    PluginRepoClient.ensureLoaded();
                    return true;
                }
            } else {
                // Tab 0: Plugins
                if (cx >= contentX && cx < contentX + tabW) {
                    currentModalTab = 0;
                    scrollOffset = 0;
                    return true;
                }
                // Tab 2: Online Repo
                if (cx >= contentX + tabW && cx <= contentX + contentW) {
                    currentModalTab = 2;
                    configTarget = null;
                    scrollOffset = 0;
                    PluginRepoClient.ensureLoaded();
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
            if (handleSearchBarClick(cx, cy, wellInnerX + 4, contentY + 2, wellInnerW - 8, 20)) {
                return true;
            }
            searchFocused = false;
            if (cy < contentY + 26 || cy > contentY + contentH) {
                return true;
            }
            List<ClientPlugin> list = getFilteredPlugins(pm);
            int rowY = contentY + 28 - scrollOffset;
            for (ClientPlugin p : list) {
                if (rowY + 36 >= contentY + 26 && rowY <= contentY + contentH) {
                    int groupW = 84;
                    int groupX = wellInnerX + wellInnerW - groupW - 4;
                    int btnY = rowY + 4;
                    int btnH = 30;

                    // Toggle segment
                    if (cx >= groupX && cx < groupX + 50 && cy >= btnY && cy <= btnY + btnH) {
                        pm.togglePlugin(p);
                        return true;
                    }
                    // CFG segment
                    if (cx >= groupX + 50 && cx <= groupX + groupW && cy >= btnY && cy <= btnY + btnH) {
                        configTarget = p;
                        configReturnTab = 0;
                        currentModalTab = 3;
                        scrollOffset = 0;
                        return true;
                    }
                }
                rowY += 38;
            }
        } else if (currentModalTab == 1) {
            if (handleSearchBarClick(cx, cy, wellInnerX + 4, contentY + 2, wellInnerW - 8, 20)) {
                return true;
            }
            searchFocused = false;
            if (cy < contentY + 26 || cy > contentY + contentH) {
                return true;
            }
            List<ClientScript> list = getFilteredScripts(pm);
            int rowY = contentY + 28 - scrollOffset;
            for (ClientScript s : list) {
                if (rowY + 36 >= contentY + 26 && rowY <= contentY + contentH) {
                    int btnY = rowY + 4;
                    int btnH = 30;
                    if (s.isRunning()) {
                        int groupW = 32 + 32 + 32; // 96px
                        int groupX = wellInnerX + wellInnerW - groupW - 4;
                        // STOP
                        if (cx >= groupX && cx < groupX + 32 && cy >= btnY && cy <= btnY + btnH) {
                            pm.stopScript(s);
                            return true;
                        }
                        // PAUSE / RESUME
                        if (cx >= groupX + 32 && cx < groupX + 64 && cy >= btnY && cy <= btnY + btnH) {
                            pm.pauseResumeScript(s);
                            return true;
                        }
                        // CFG
                        if (cx >= groupX + 64 && cx <= groupX + groupW && cy >= btnY && cy <= btnY + btnH) {
                            configTarget = s;
                            configReturnTab = 1;
                            currentModalTab = 3;
                            scrollOffset = 0;
                            return true;
                        }
                    } else {
                        int groupW = 50 + 34; // 84px
                        int groupX = wellInnerX + wellInnerW - groupW - 4;
                        // START
                        if (cx >= groupX && cx < groupX + 50 && cy >= btnY && cy <= btnY + btnH) {
                            pm.startScript(s);
                            return true;
                        }
                        // CFG
                        if (cx >= groupX + 50 && cx <= groupX + groupW && cy >= btnY && cy <= btnY + btnH) {
                            configTarget = s;
                            configReturnTab = 1;
                            currentModalTab = 3;
                            scrollOffset = 0;
                            return true;
                        }
                    }
                }
                rowY += 38;
            }
        } else if (currentModalTab == 2) {
            int searchX = wellInnerX + 155;
            int searchRight = (PluginRepoClient.countUpdatesAvailable(pm) > 0)
                    ? (wellInnerX + wellInnerW - 148)
                    : (wellInnerX + wellInnerW - 68);
            if (searchRight - searchX >= 60 && handleSearchBarClick(cx, cy, searchX, contentY + 3, searchRight - searchX, 20)) {
                return true;
            }
            searchFocused = false;
            if (cx >= wellInnerX + 4 && cx <= wellInnerX + 76
                    && cy >= contentY + 2 && cy <= contentY + 24) {
                currentRepoSubTab = 0;
                scrollOffset = 0;
                return true;
            }
            if (cx >= wellInnerX + 79 && cx <= wellInnerX + 151
                    && cy >= contentY + 2 && cy <= contentY + 24) {
                currentRepoSubTab = 1;
                scrollOffset = 0;
                return true;
            }
            if (cx >= wellInnerX + wellInnerW - 144 && cx <= wellInnerX + wellInnerW - 68
                    && cy >= contentY + 2 && cy <= contentY + 24
                    && PluginRepoClient.countUpdatesAvailable(pm) > 0) {
                PluginRepoClient.updateAllAsync(pm, null);
                return true;
            }
            if (cx >= wellInnerX + wellInnerW - 64 && cx <= wellInnerX + wellInnerW - 2
                    && cy >= contentY + 2 && cy <= contentY + 24) {
                PluginRepoClient.fetchIndexAsync(null);
                return true;
            }
            if (cy < contentY + 26 || cy > contentY + contentH) {
                return true;
            }
            List<PluginRepoClient.RepoEntry> entries = getFilteredRepoEntries();
            if (entries == null || PluginRepoClient.getBusyEntryId() != null) {
                return true;
            }
            int rowY = contentY + 28 - scrollOffset;
            String err = PluginRepoClient.getLastError();
            if (err != null && !err.isEmpty()) {
                rowY += 22;
            }
            for (PluginRepoClient.RepoEntry entry : entries) {
                if (rowY + 36 >= contentY + 26 && rowY <= contentY + contentH) {
                    int btnW = 74;
                    int btnX = wellInnerX + wellInnerW - btnW;
                    int btnY = rowY + 1;
                    int btnH = 36;
                    if (cx >= btnX && cx <= btnX + btnW && cy >= btnY && cy <= btnY + btnH) {
                        PluginRepoClient.InstallStatus status = PluginRepoClient.getInstallStatus(entry, pm);
                        if (status == PluginRepoClient.InstallStatus.NOT_INSTALLED
                                || status == PluginRepoClient.InstallStatus.UPDATE_AVAILABLE) {
                            PluginRepoClient.installOrUpdateAsync(entry, pm, null);
                        } else if (status == PluginRepoClient.InstallStatus.UP_TO_DATE) {
                            PluginRepoClient.uninstall(entry, pm);
                        }
                        return true;
                    }
                }
                rowY += 38;
            }
        } else if (currentModalTab == 3) {
            if (configTarget == null) {
                currentModalTab = configReturnTab;
                return true;
            }
            if (cx >= wellInnerX + wellInnerW - 58 && cx <= wellInnerX + wellInnerW - 2
                    && cy >= contentY + 2 && cy <= contentY + 22) {
                commitStringEdit(pm);
                currentModalTab = configReturnTab;
                configTarget = null;
                scrollOffset = 0;
                openDropdownKey = null;
                dropdownScrollOffset = 0;
                return true;
            }

            List<PluginConfigItem> items = getVisibleConfigItems(pm, configTarget);
            if (items == null) return true;

            int headerH = getConfigHeaderHeight();
            if (editingStringKey != null) {
                int[] b = getStringEditorBounds(wellInnerX, wellInnerW, contentY, contentH, headerH);
                int edX = b[0], edY = b[1], edW = b[2], edH = b[3];
                int btnY = edY + edH - 28;
                int btnH = 22;
                int btnW = 64;
                // Clear
                if (cx >= edX + 10 && cx <= edX + 10 + btnW && cy >= btnY && cy <= btnY + btnH) {
                    editingStringValue = "";
                    editingStringCursor = 0;
                    return true;
                }
                // Cancel
                int cancelX = edX + edW - 10 - btnW * 2 - 8;
                if (cx >= cancelX && cx <= cancelX + btnW && cy >= btnY && cy <= btnY + btnH) {
                    capturingKeybindKey = null;
        editingStringKey = null;
                    editingStringValue = "";
                    editingStringCursor = 0;
                    editorLines = null;
                    editorLineStarts = null;
                    return true;
                }
                // Save
                int saveX = edX + edW - 10 - btnW;
                if (cx >= saveX && cx <= saveX + btnW && cy >= btnY && cy <= btnY + btnH) {
                    commitStringEdit(pm);
                    return true;
                }
                // Click inside text box to position cursor
                int inputX = edX + 10;
                int inputY = edY + 25;
                int inputW = edW - 20;
                int inputH = edH - 61;
                if (cx >= inputX && cx <= inputX + inputW && cy >= inputY && cy <= inputY + inputH
                        && editorLines != null && !editorLines.isEmpty() && editorLineStarts != null) {
                    int row = Math.max(0, (cy - (inputY + 5)) / 14);
                    int lineIdx = Math.min(editorLines.size() - 1, editorStartLine + row);
                    String lineText = editorLines.get(lineIdx);
                    int lineStart = editorLineStarts.get(lineIdx);
                    int relX = Math.max(0, cx - (inputX + 7));
                    int bestIdx = lineText.length();
                    if (lastEditorGraphics != null) {
                        int bestDist = Integer.MAX_VALUE;
                        for (int ci = 0; ci <= lineText.length(); ci++) {
                            int wAt = lastEditorGraphics.getTextWidth(lineText.substring(0, ci));
                            int dist = Math.abs(relX - wAt);
                            if (dist <= bestDist) {
                                bestDist = dist;
                                bestIdx = ci;
                            }
                        }
                    }
                    int valLen = editingStringValue != null ? editingStringValue.length() : 0;
                    editingStringCursor = Math.min(valLen, lineStart + bestIdx);
                    return true;
                }
                // Click outside overlay commits & closes; inside consumes
                if (cx < edX || cx > edX + edW || cy < edY || cy > edY + edH) {
                    commitStringEdit(pm);
                }
                return true;
            }
            if (cy < contentY + headerH || cy > contentY + contentH) {
                openDropdownKey = null;
                dropdownScrollOffset = 0;
                return true;
            }

            // Handle open dropdown popup clicks first
            int[] dropBounds = getOpenDropdownBounds(pm);
            if (dropBounds != null) {
                PluginConfigItem openItem = items.get(dropBounds[4]);
                if (cx >= dropBounds[0] && cx <= dropBounds[0] + dropBounds[2]
                        && cy >= dropBounds[1] && cy <= dropBounds[1] + dropBounds[3]) {
                    String[] choices = openItem.getChoices();
                    int idx = (cy - (dropBounds[1] + 1) + dropdownScrollOffset) / DROPDOWN_ROW_H;
                    if (idx >= 0 && idx < choices.length) {
                        pm.setConfigValue(configTarget, openItem, choices[idx]);
                    }
                    openDropdownKey = null;
                    dropdownScrollOffset = 0;
                    return true;
                }
                int headerDropX = wellInnerX + wellInnerW - DROPDOWN_WIDTH;
                int headerRowY = contentY + headerH + 2 - scrollOffset;
                String hdrLastSec = null;
                for (int hi = 0; hi <= dropBounds[4] && hi < items.size(); hi++) {
                    String hSec = items.get(hi).getSection();
                    if (hSec != null && !hSec.isEmpty() && !hSec.equals(hdrLastSec)) {
                        hdrLastSec = hSec;
                        headerRowY += 20;
                    }
                    if (hi < dropBounds[4]) {
                        headerRowY += 32;
                    }
                }
                if (cx >= headerDropX && cx <= headerDropX + DROPDOWN_WIDTH
                        && cy >= headerRowY + 1 && cy <= headerRowY + 31) {
                    openDropdownKey = null;
                    dropdownScrollOffset = 0;
                    return true;
                }
                openDropdownKey = null;
                dropdownScrollOffset = 0;
            }

            int rowY = contentY + headerH + 2 - scrollOffset;
            String lastSection = null;
            for (PluginConfigItem item : items) {
                String section = item.getSection();
                if (section != null && !section.isEmpty() && !section.equals(lastSection)) {
                    lastSection = section;
                    rowY += 20;
                }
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
                    } else if (item.getType() == PluginConfigItem.Type.SLIDER) {
                        int trackW = 150;
                        int trackX = wellInnerX + wellInnerW - trackW;
                        if (cx >= trackX && cx <= trackX + trackW && cy >= btnY && cy <= btnY + btnH) {
                            applySliderValue(pm, item, cx, trackX, trackW);
                            return true;
                        }
                    } else if (item.getType() == PluginConfigItem.Type.COLOR) {
                        int boxW = 110;
                        int boxX = wellInnerX + wellInnerW - boxW;
                        if (cx >= boxX && cx <= boxX + boxW && cy >= btnY && cy <= btnY + btnH) {
                            int curRgb = pm.getConfigInt(configTarget, item) & 0xffffff;
                            int nextIdx = 0;
                            for (int pi = 0; pi < COLOR_PALETTE.length; pi++) {
                                if (COLOR_PALETTE[pi] == curRgb) {
                                    nextIdx = (pi + 1) % COLOR_PALETTE.length;
                                    break;
                                }
                            }
                            pm.setConfigValue(configTarget, item, COLOR_PALETTE[nextIdx]);
                            return true;
                        }
                    } else if (item.getType() == PluginConfigItem.Type.KEYBIND) {
                        int boxW = 110;
                        int boxX = wellInnerX + wellInnerW - boxW;
                        if (cx >= boxX && cx <= boxX + boxW && cy >= btnY && cy <= btnY + btnH) {
                            String targetKey = item.getKey().equals(capturingKeybindKey) ? null : item.getKey();
                            commitStringEdit(pm);
                            capturingKeybindKey = targetKey;
                            return true;
                        }
                    } else if (item.getType() == PluginConfigItem.Type.CHOICE && item.getChoices() != null && item.getChoices().length > 0) {
                        int dropX = wellInnerX + wellInnerW - DROPDOWN_WIDTH;
                        if (cx >= dropX && cx <= dropX + DROPDOWN_WIDTH && cy >= btnY && cy <= btnY + btnH) {
                            String[] choices = item.getChoices();
                            openDropdownKey = item.getKey();
                            String currentVal = String.valueOf(pm.getConfigValue(configTarget, item));
                            int curIdx = 0;
                            for (int ci = 0; ci < choices.length; ci++) {
                                if (choices[ci].equalsIgnoreCase(currentVal)) {
                                    curIdx = ci;
                                    break;
                                }
                            }
                            int visibleH = Math.min(DROPDOWN_MAX_VISIBLE, choices.length) * DROPDOWN_ROW_H + 2;
                            int maxDropScroll = Math.max(0, choices.length * DROPDOWN_ROW_H + 2 - visibleH);
                            dropdownScrollOffset = Math.min(maxDropScroll, Math.max(0, (curIdx - 2) * DROPDOWN_ROW_H));
                            return true;
                        }
                    } else {
                        int boxW = 220;
                        int boxX = wellInnerX + wellInnerW - boxW;
                        if (cx >= boxX && cx <= boxX + boxW && cy >= btnY && cy <= btnY + btnH) {
                            if (!item.getKey().equals(editingStringKey)) {
                                commitStringEdit(pm);
                                Object rawVal = pm.getConfigValue(configTarget, item);
                                editingStringKey = item.getKey();
                                editingStringValue = rawVal != null ? String.valueOf(rawVal) : "";
                                editingStringCursor = editingStringValue.length();
                            }
                            return true;
                        }
                    }
                }
                rowY += 32;
            }
            commitStringEdit(pm);
        }

        return true; // Consume any other click inside modal
    }

    private static boolean handleSearchBarClick(int cx, int cy, int bx, int by, int bw, int bh) {
        if (cx >= bx && cx <= bx + bw && cy >= by && cy <= by + bh) {
            if (searchQuery != null && !searchQuery.isEmpty() && cx >= bx + bw - 20) {
                searchQuery = "";
                scrollOffset = 0;
            }
            searchFocused = true;
            return true;
        }
        return false;
    }
}
