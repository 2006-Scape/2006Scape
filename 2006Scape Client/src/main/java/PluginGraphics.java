/**
 * 2D & 3D projected overlay rendering utilities for plugins and scripts.
 * Renders directly into the current DrawingArea buffer.
 */
public class PluginGraphics {

    private final Game game;
    private int topLeftStackY = 0;
    private int topRightStackY = 0;
    private int bottomLeftStackY = 0;
    private int bottomRightStackY = 0;
    private static final int PANEL_BG_KEY = 0x121212;
    private static final class CachedPanel {
        Object rowsRef;
        int rowsSize;
        int width;
        int height;
        int[] pixels;
    }
    private final java.util.Map<String, CachedPanel> panelCache = new java.util.HashMap<>();

    public void resetOverlayPanelStack() {
        topLeftStackY = 0;
        if (game != null && ClientSettings.isModernLayout()) {
            if (game.showInfo) {
                topLeftStackY = 106;
            } else if (game.customSettingShowExperiencePerHour) {
                topLeftStackY = 61;
            }
        }
        topRightStackY = 0;
        bottomLeftStackY = 0;
        bottomRightStackY = 0;
    }

    public PluginGraphics(Game game) {
        this.game = game;
    }

    public int getViewportWidth() {
        return DrawingArea.width;
    }

    public int getViewportHeight() {
        return DrawingArea.height;
    }

    public void fillRect(int x, int y, int w, int h, int rgb, int alpha) {
        if (alpha >= 255) {
            DrawingArea.fillArea(h, y, rgb, w, x);
        } else if (alpha > 0) {
            DrawingArea.fillArea(rgb, y, w, h, alpha, x);
        }
    }

    public void drawRect(int x, int y, int w, int h, int rgb) {
        DrawingArea.fillPixels(y, h, rgb, x, w);
    }

    public void drawHorizontalLine(int x, int y, int length, int rgb) {
        DrawingArea.drawHorizontalLine(y, rgb, length, x);
    }

    public void drawVerticalLine(int x, int y, int length, int rgb) {
        DrawingArea.drawVerticalLine(y, rgb, length, x);
    }

    /**
     * Draws a RuneLite-style RS translucent panel with border and optional header.
     */
    public void drawPanel(int x, int y, int w, int h, String title) {
        // Dark translucent background
        fillRect(x, y, w, h, 0x121212, 190);
        // Outer dark stone border
        drawRect(x, y, w, h, 0x5a5243);
        drawRect(x + 1, y + 1, w - 2, h - 2, 0x2b271f);

        if (title != null && !title.isEmpty()) {
            fillRect(x + 2, y + 2, w - 4, 18, 0x2b271f, 220);
            drawHorizontalLine(x + 1, y + 20, w - 2, 0x5a5243);
            if (game.aTextDrawingArea_1271 != null) {
                game.aTextDrawingArea_1271.textLeft(RSColors.WHITE_DARKER, title, y + 15, x + 6);
            }
        }
    }

    /**
     * Draws an anchored translucent overlay panel from prebuilt row descriptors in compiled Java,
     * avoiding per-frame script interpretation overhead.
     */
    public void drawOverlayPanel(String position, int maxWidth, String title, java.util.List<?> rows) {
        if (game == null || rows == null) return;
        int vw = getViewportWidth();
        int vh = getViewportHeight();
        int panelW = Math.max(170, Math.min(maxWidth, vw - 20));
        int innerW = panelW - 14;

        int contentH = 0;
        for (int i = 0; i < rows.size(); i++) {
            Object entry = rows.get(i);
            int gap = 0;
            int step = 12;
            if (entry instanceof java.util.Map<?, ?>) {
                java.util.Map<?, ?> m = (java.util.Map<?, ?>) entry;
                Object gObj = m.get("gap");
                if (gObj instanceof Number) gap = ((Number) gObj).intValue();
                Object hObj = m.get("height");
                if (hObj instanceof Number) step = ((Number) hObj).intValue();
            }
            contentH += gap + step;
        }
        int panelH = 38 + contentH + 8;

        int px = 8;
        int py = 28;
        if ("Top Right".equals(position)) {
            px = Math.max(8, vw - panelW - 8);
            py = 28 + topRightStackY;
            topRightStackY += panelH + 4;
        } else if ("Bottom Left".equals(position)) {
            py = Math.max(28, vh - panelH - 8 - bottomLeftStackY);
            bottomLeftStackY += panelH + 4;
        } else if ("Bottom Right".equals(position)) {
            px = Math.max(8, vw - panelW - 8);
            py = Math.max(28, vh - panelH - 8 - bottomRightStackY);
            bottomRightStackY += panelH + 4;
        } else {
            py = 28 + topLeftStackY;
            topLeftStackY += panelH + 4;
        }

        String cacheKey = title != null ? title : "";
        CachedPanel cp = panelCache.get(cacheKey);
        if (cp == null || cp.rowsRef != rows || cp.rowsSize != rows.size() || cp.width != panelW || cp.height != panelH) {
            if (panelCache.size() > 16) {
                panelCache.clear();
            }
            if (cp == null) {
                cp = new CachedPanel();
                panelCache.put(cacheKey, cp);
            }
            int total = panelW * panelH;
            int[] buf = (cp.pixels != null && cp.pixels.length == total) ? cp.pixels : new int[total];
            java.util.Arrays.fill(buf, PANEL_BG_KEY);

            // Save DrawingArea state
            int[] oldPixels = DrawingArea.pixels;
            int oldW = DrawingArea.width;
            int oldH = DrawingArea.height;
            int oldTopX = DrawingArea.topX;
            int oldTopY = DrawingArea.topY;
            int oldBotX = DrawingArea.bottomX;
            int oldBotY = DrawingArea.bottomY;

            DrawingArea.initDrawingArea(panelH, panelW, buf);

            // Render opaque border, header, and text into cached buffer (background stays PANEL_BG_KEY)
            drawRect(0, 0, panelW, panelH, 0x5a5243);
            drawRect(1, 1, panelW - 2, panelH - 2, 0x2b271f);
            if (title != null && !title.isEmpty()) {
                fillRect(2, 2, panelW - 4, 18, 0x2b271f, 255);
                drawHorizontalLine(1, 20, panelW - 2, 0x5a5243);
                if (game.aTextDrawingArea_1271 != null) {
                    game.aTextDrawingArea_1271.textLeft(RSColors.WHITE_DARKER, title, 15, 6);
                }
            }

            int y = 33;
            for (int i = 0; i < rows.size(); i++) {
                Object entry = rows.get(i);
                if (entry instanceof java.util.Map<?, ?>) {
                    java.util.Map<?, ?> m = (java.util.Map<?, ?>) entry;
                    Object gObj = m.get("gap");
                    if (gObj instanceof Number) y += ((Number) gObj).intValue();
                    String text = m.get("text") != null ? String.valueOf(m.get("text")) : "";
                    int color = (m.get("color") instanceof Number) ? ((Number) m.get("color")).intValue() : 0xFFFFFF;
                    boolean bold = Boolean.TRUE.equals(m.get("bold"));
                    int indent = (m.get("indent") instanceof Number) ? ((Number) m.get("indent")).intValue() : 0;
                    int rightReserve = (m.get("rightReserve") instanceof Number) ? ((Number) m.get("rightReserve")).intValue() : 0;
                    int rowMaxW = innerW - indent - rightReserve;
                    if (!text.isEmpty() && rowMaxW > 0) {
                        if (bold) {
                            drawStringBoldTruncated(text, 7 + indent, y, rowMaxW, color, true);
                        } else {
                            drawStringTruncated(text, 7 + indent, y, rowMaxW, color, true);
                        }
                    }
                    if (m.get("rightText") != null) {
                        String rText = String.valueOf(m.get("rightText"));
                        int rCol = (m.get("rightColor") instanceof Number) ? ((Number) m.get("rightColor")).intValue() : 0xFFFFFF;
                        drawRightString(rText, panelW - 7, y, rCol);
                    }
                    Object hObj = m.get("height");
                    y += (hObj instanceof Number) ? ((Number) hObj).intValue() : 12;
                } else if (entry != null) {
                    drawStringTruncated(String.valueOf(entry), 7, y, innerW, 0xFFFFFF, true);
                    y += 12;
                }
            }

            // Restore DrawingArea state
            DrawingArea.pixels = oldPixels;
            DrawingArea.width = oldW;
            DrawingArea.height = oldH;
            DrawingArea.topX = oldTopX;
            DrawingArea.topY = oldTopY;
            DrawingArea.bottomX = oldBotX;
            DrawingArea.bottomY = oldBotY;

            cp.rowsRef = rows;
            cp.rowsSize = rows.size();
            cp.width = panelW;
            cp.height = panelH;
            cp.pixels = buf;
        }

        // Fast blit cached panel into DrawingArea (blend background pixels at alpha=190, copy others opaque)
        int[] src = cp.pixels;
        int[] dst = DrawingArea.pixels;
        if (dst == null || src == null) return;
        int dw = DrawingArea.width;
        int minX = Math.max(DrawingArea.topX, px);
        int maxX = Math.min(DrawingArea.bottomX, px + panelW);
        int minY = Math.max(DrawingArea.topY, py);
        int maxY = Math.min(DrawingArea.bottomY, py + panelH);
        int inv = 65; // 255 - 190
        int bgR = 0x12 * 190;
        int bgG = 0x12 * 190;
        int bgB = 0x12 * 190;
        for (int dy = minY; dy < maxY; dy++) {
            int sRow = (dy - py) * panelW;
            int dRow = dy * dw;
            for (int dx = minX; dx < maxX; dx++) {
                int c = src[sRow + (dx - px)];
                if (c == PANEL_BG_KEY) {
                    int bg = dst[dRow + dx];
                    int r = (bgR + ((bg >> 16) & 0xff) * inv) >> 8;
                    int g = (bgG + ((bg >> 8) & 0xff) * inv) >> 8;
                    int b = (bgB + (bg & 0xff) * inv) >> 8;
                    dst[dRow + dx] = (r << 16) | (g << 8) | b;
                } else {
                    dst[dRow + dx] = c;
                }
            }
        }
    }

    public void drawString(String text, int x, int y, int rgb, boolean shadow) {
        if (text == null || text.isEmpty() || game == null) return;
        TextDrawingArea font = game.aTextDrawingArea_1270 != null ? game.aTextDrawingArea_1270 : game.aTextDrawingArea_1271;
        if (font != null) {
            if (shadow) {
                font.textLeftShadow(true, x, rgb, text, y);
            } else {
                font.textLeft(rgb, text, y, x);
            }
        }
    }

    public void drawStringBold(String text, int x, int y, int rgb, boolean shadow) {
        if (text == null || text.isEmpty() || game == null) return;
        TextDrawingArea font = game.aTextDrawingArea_1271 != null ? game.aTextDrawingArea_1271 : game.aTextDrawingArea_1270;
        if (font != null) {
            if (shadow) {
                font.textLeftShadow(true, x, rgb, text, y);
            } else {
                font.textLeft(rgb, text, y, x);
            }
        }
    }

    public void drawCenteredString(String text, int x, int y, int rgb) {
        drawCenteredString(text, x, y, rgb, 255);
    }

    public void drawCenteredString(String text, int x, int y, int rgb, int alpha) {
        if (text == null || text.isEmpty() || game == null || alpha <= 0) return;
        TextDrawingArea font = game.aTextDrawingArea_1270 != null ? game.aTextDrawingArea_1270 : game.aTextDrawingArea_1271;
        if (font != null) {
            if (alpha >= 255) {
                font.textCenter(rgb, text, y, x);
            } else {
                font.textCenterAlpha(rgb, text, y, x, alpha, false);
            }
        }
    }

    public void drawRightString(String text, int rightX, int y, int rgb) {
        if (text == null || text.isEmpty() || game == null) return;
        TextDrawingArea font = game.aTextDrawingArea_1270 != null ? game.aTextDrawingArea_1270 : game.aTextDrawingArea_1271;
        if (font != null) {
            font.textRight(rgb, text, y, rightX);
        }
    }

    public int getTextWidth(String text) {
        if (text == null || text.isEmpty()) return 0;
        if (game == null) return text.length() * 6;
        TextDrawingArea font = game.aTextDrawingArea_1270 != null ? game.aTextDrawingArea_1270 : game.aTextDrawingArea_1271;
        return font != null ? font.getTextWidth(text) : text.length() * 6;
    }

    public int getTextWidthBold(String text) {
        if (text == null || text.isEmpty()) return 0;
        if (game == null) return text.length() * 7;
        TextDrawingArea font = game.aTextDrawingArea_1271 != null ? game.aTextDrawingArea_1271 : game.aTextDrawingArea_1270;
        return font != null ? font.getTextWidth(text) : text.length() * 7;
    }

    public void drawStringTruncated(String text, int x, int y, int maxWidth, int rgb, boolean shadow) {
        if (text == null || text.isEmpty() || maxWidth <= 0) return;
        if (getTextWidth(text) <= maxWidth) {
            drawString(text, x, y, rgb, shadow);
            return;
        }
        String ellipsis = "...";
        int ellipsisW = getTextWidth(ellipsis);
        if (maxWidth <= ellipsisW) return;
        int targetW = maxWidth - ellipsisW;

        int len = text.length();
        while (len > 0 && getTextWidth(text.substring(0, len)) > targetW) {
            len--;
        }
        if (len > 0) {
            drawString(text.substring(0, len).trim() + ellipsis, x, y, rgb, shadow);
        }
    }

    public void drawStringBoldTruncated(String text, int x, int y, int maxWidth, int rgb, boolean shadow) {
        if (text == null || text.isEmpty() || maxWidth <= 0) return;
        if (getTextWidthBold(text) <= maxWidth) {
            drawStringBold(text, x, y, rgb, shadow);
            return;
        }
        String ellipsis = "...";
        int ellipsisW = getTextWidthBold(ellipsis);
        if (maxWidth <= ellipsisW) return;
        int targetW = maxWidth - ellipsisW;

        int len = text.length();
        while (len > 0 && getTextWidthBold(text.substring(0, len)) > targetW) {
            len--;
        }
        if (len > 0) {
            drawStringBold(text.substring(0, len).trim() + ellipsis, x, y, rgb, shadow);
        }
    }

    /**
     * Projects world coordinate to screen (viewport) coordinate.
     * @return int[] {screenX, screenY} or null if not on screen.
     */
    public int[] worldToScreen(int worldX, int worldY, int heightOffset) {
        int localX = worldX - game.baseX;
        int localY = worldY - game.baseY;
        if (localX < 0 || localX >= 104 || localY < 0 || localY >= 104) {
            return null;
        }
        int sceneX = localX * 128 + 64;
        int sceneY = localY * 128 + 64;
        game.calcEntityScreenPos(sceneX, heightOffset, sceneY);
        if (game.spriteDrawX < 0 || game.spriteDrawY < 0) {
            return null;
        }
        return new int[]{game.spriteDrawX, game.spriteDrawY};
    }

    /**
     * Projects world coordinate to screen (viewport) coordinate as a 2-element List [x, y], or null if off-screen.
     */
    public java.util.List<Integer> worldToScreenList(int worldX, int worldY, int heightOffset) {
        int[] pos = worldToScreen(worldX, worldY, heightOffset);
        if (pos == null) return null;
        java.util.List<Integer> list = new java.util.ArrayList<>(2);
        list.add(pos[0]);
        list.add(pos[1]);
        return list;
    }

    /**
     * Draws a tile highlight marker and label in the 3D world.
     */
    public void drawTileOverlay(int worldX, int worldY, int rgb, String label) {
        int[] center = worldToScreen(worldX, worldY, 0);
        if (center == null) return;

        // Draw cross/diamond at tile center
        int cx = center[0];
        int cy = center[1];
        drawHorizontalLine(cx - 5, cy, 11, rgb);
        drawVerticalLine(cx, cy - 5, 11, rgb);

        if (label != null && !label.isEmpty()) {
            int w = getTextWidth(label);
            fillRect(cx - (w / 2) - 3, cy - 16, w + 6, 12, 0x000000, 160);
            drawCenteredString(label, cx, cy - 7, rgb);
        }
    }

    /**
     * Draws a vertical radiant lootbeam rising from the ground tile into the sky.
     */
    public void drawLootbeam(int worldX, int worldY, int rgb) {
        int[] ground = worldToScreen(worldX, worldY, 0);
        int[] sky = worldToScreen(worldX, worldY, 160);
        if (ground == null || sky == null) return;

        int gx = ground[0];
        int gy = ground[1];
        int sy = sky[1];
        if (gy <= sy) return;

        int height = gy - sy;
        // Outer radiant glow
        fillRect(gx - 2, sy, 5, height, rgb, 90);
        // Inner intense beam
        fillRect(gx - 1, sy, 3, height, rgb, 180);
        fillRect(gx, sy, 1, height, 0xffffff, 240);

        // Ground target highlight
        drawHorizontalLine(gx - 6, gy, 13, rgb);
        drawVerticalLine(gx, gy - 6, 13, rgb);
        drawHorizontalLine(gx - 3, gy + 1, 7, rgb);
    }

    /**
     * Renders pre-computed ground item tile batches in compiled Java, avoiding per-frame
     * script loop and reflection overhead (critical for TeaVM/Web performance).
     */
    @SuppressWarnings("unchecked")
    public void drawTileLabelBatches(java.util.List<?> tiles, int boxOpacity, int textOpacity) {
        if (tiles == null || tiles.isEmpty()) return;
        for (int t = 0; t < tiles.size(); t++) {
            Object tileObj = tiles.get(t);
            if (!(tileObj instanceof java.util.Map)) continue;
            java.util.Map<Object, Object> tile = (java.util.Map<Object, Object>) tileObj;

            int tileX = toIntValue(tile.get("x"), 0);
            int tileY = toIntValue(tile.get("y"), 0);

            Object beamFlag = tile.get("hasBeam");
            if (beamFlag instanceof Boolean && ((Boolean) beamFlag).booleanValue()) {
                drawLootbeam(tileX, tileY, toIntValue(tile.get("beamColor"), 0xffffff));
            }

            int baseX;
            int baseY;
            if (game != null) {
                int[] pos = worldToScreen(tileX, tileY, 20);
                if (pos == null) continue;
                baseX = pos[0];
                baseY = pos[1];
            } else {
                java.util.List<Integer> screen = worldToScreenList(tileX, tileY, 20);
                if (screen == null || screen.size() < 2) continue;
                baseX = screen.get(0);
                baseY = screen.get(1);
            }

            Object itemsObj = tile.get("items");
            if (!(itemsObj instanceof java.util.List)) continue;
            java.util.List<?> itemsOnTile = (java.util.List<?>) itemsObj;

            for (int rowIdx = 0; rowIdx < itemsOnTile.size(); rowIdx++) {
                Object itemObj = itemsOnTile.get(rowIdx);
                if (!(itemObj instanceof java.util.Map)) continue;
                java.util.Map<Object, Object> item = (java.util.Map<Object, Object>) itemObj;

                int rowY = baseY - (rowIdx * 14);
                int color = toIntValue(item.get("color"), 0xffffff);
                int borderColor = toIntValue(item.get("borderColor"), -1);
                Object labelObj = item.get("label");
                String label = labelObj != null ? labelObj.toString() : "";

                int textW = toIntValue(item.get("textW"), -1);
                if (textW < 0) {
                    textW = getTextWidth(label);
                    item.put("textW", textW);
                }

                int halfW = textW / 2;
                int boxX = baseX - halfW - 3;
                int boxY = rowY - 11;
                int boxW = textW + 6;
                int boxH = 13;

                if (boxOpacity > 0) {
                    fillRect(boxX, boxY, boxW, boxH, 0x000000, boxOpacity);
                }
                if (borderColor != -1) {
                    drawRect(boxX, boxY, boxW, boxH, borderColor);
                }
                drawCenteredString(label, baseX, rowY - 1, color, textOpacity);
            }
        }
    }

    private static int toIntValue(Object val, int fallback) {
        if (val instanceof Number) {
            return ((Number) val).intValue();
        }
        return fallback;
    }

    /**
     * Renders a list of world {x, y} path tiles as step markers on screen.
     */
    public void drawPathOverlay(java.util.List<int[]> path, int rgb) {
        if (path == null || path.isEmpty()) return;
        for (int i = 0; i < path.size(); i++) {
            int[] tile = path.get(i);
            if (tile == null || tile.length < 2) continue;
            String label = (i == path.size() - 1) ? "Goal" : null;
            drawTileOverlay(tile[0], tile[1], rgb, label);
        }
    }

    /**
     * Renders the four corners and center label of a WorldArea in the 3D viewport.
     */
    public void drawAreaOverlay(PluginContext.WorldArea area, int rgb, String label) {
        if (area == null) return;
        drawTileOverlay(area.minX, area.minY, rgb, null);
        drawTileOverlay(area.maxX, area.minY, rgb, null);
        drawTileOverlay(area.minX, area.maxY, rgb, null);
        drawTileOverlay(area.maxX, area.maxY, rgb, null);
        if (label != null && !label.isEmpty()) {
            drawTileOverlay(area.centerX(), area.centerY(), rgb, label);
        }
    }

    public void drawCenteredStringShadow(String text, int x, int y, int rgb) {
        if (text == null || text.isEmpty() || game == null) return;
        TextDrawingArea font = game.aTextDrawingArea_1270 != null ? game.aTextDrawingArea_1270 : game.aTextDrawingArea_1271;
        if (font != null) {
            font.textCenterShadow(rgb, x, text, y, true);
        }
    }

    public void drawPixel(int x, int y, int rgb) {
        if (DrawingArea.pixels != null && x >= 0 && y >= 0 && x < DrawingArea.width && y < DrawingArea.height) {
            DrawingArea.pixels[y * DrawingArea.width + x] = rgb;
        }
    }

    public void fillCircle(int cx, int cy, int radius, int rgb) {
        fillCircleClippedY(cx, cy, radius, cy - radius, rgb);
    }

    public void fillCircleClippedY(int cx, int cy, int radius, int minY, int rgb) {
        if (DrawingArea.pixels == null || radius <= 0) return;
        int rSq = radius * radius;
        for (int dy = -radius; dy <= radius; dy++) {
            int py = cy + dy;
            if (py < minY || py < 0 || py >= DrawingArea.height) continue;
            for (int dx = -radius; dx <= radius; dx++) {
                int px = cx + dx;
                if (px < 0 || px >= DrawingArea.width) continue;
                if (dx * dx + dy * dy <= rSq) {
                    DrawingArea.pixels[py * DrawingArea.width + px] = rgb;
                }
            }
        }
    }

    public void drawCircle(int cx, int cy, int radius, int rgb) {
        if (DrawingArea.pixels == null || radius <= 0) return;
        int innerSq = (radius - 1) * (radius - 1);
        int outerSq = radius * radius;
        for (int dy = -radius; dy <= radius; dy++) {
            int py = cy + dy;
            if (py < 0 || py >= DrawingArea.height) continue;
            for (int dx = -radius; dx <= radius; dx++) {
                int px = cx + dx;
                if (px < 0 || px >= DrawingArea.width) continue;
                int distSq = dx * dx + dy * dy;
                if (distSq > innerSq && distSq <= outerSq) {
                    DrawingArea.pixels[py * DrawingArea.width + px] = rgb;
                }
            }
        }
    }

    public void drawMonoBitmap(int x, int y, String rowsCsv, int rgb, boolean shadow) {
        if (DrawingArea.pixels == null || rowsCsv == null || rowsCsv.isEmpty()) return;
        String[] rows = rowsCsv.split(",");
        for (int row = 0; row < rows.length; row++) {
            String bits = rows[row];
            for (int col = 0; col < bits.length(); col++) {
                if (bits.charAt(col) == '1') {
                    if (shadow) {
                        drawPixel(x + col + 1, y + row + 1, 0x0b0907);
                    }
                    drawPixel(x + col, y + row, rgb);
                }
            }
        }
    }

    private static final class CachedSprite {
        final int width;
        final int height;
        final int[] pixels;

        CachedSprite(int width, int height, int[] pixels) {
            this.width = width;
            this.height = height;
            this.pixels = pixels;
        }
    }

    private static final java.util.Map<String, CachedSprite> SPRITE_CACHE = new java.util.HashMap<>();

    /**
     * Decodes (once, cached by cacheKey) and alpha-blends a palette-RLE Base64 ARGB sprite.
     */
    public void drawBase64Sprite(String cacheKey, String base64Data, int x, int y) {
        if (DrawingArea.pixels == null || cacheKey == null || base64Data == null || base64Data.isEmpty()) return;
        CachedSprite sprite = SPRITE_CACHE.get(cacheKey);
        if (sprite == null) {
            sprite = decodeBase64Sprite(base64Data);
            if (sprite == null) return;
            SPRITE_CACHE.put(cacheKey, sprite);
        }
        int sw = sprite.width;
        int sh = sprite.height;
        int[] src = sprite.pixels;
        int[] dst = DrawingArea.pixels;
        int dw = DrawingArea.width;
        int dh = DrawingArea.height;

        for (int sy = 0; sy < sh; sy++) {
            int dy = y + sy;
            if (dy < 0 || dy >= dh) continue;
            int srcRow = sy * sw;
            int dstRow = dy * dw;
            for (int sx = 0; sx < sw; sx++) {
                int dx = x + sx;
                if (dx < 0 || dx >= dw) continue;
                int argb = src[srcRow + sx];
                int alpha = (argb >>> 24) & 0xff;
                if (alpha == 0) continue;
                if (alpha == 255) {
                    dst[dstRow + dx] = argb & 0xffffff;
                } else {
                    int inv = 255 - alpha;
                    int bg = dst[dstRow + dx];
                    int r = (((argb >> 16) & 0xff) * alpha + ((bg >> 16) & 0xff) * inv) / 255;
                    int g = (((argb >> 8) & 0xff) * alpha + ((bg >> 8) & 0xff) * inv) / 255;
                    int b = ((argb & 0xff) * alpha + (bg & 0xff) * inv) / 255;
                    dst[dstRow + dx] = (r << 16) | (g << 8) | b;
                }
            }
        }
    }

    private static CachedSprite decodeBase64Sprite(String b64) {
        byte[] raw = decodeBase64Bytes(b64);
        if (raw == null || raw.length < 6) return null;
        int w = ((raw[0] & 0xff) << 8) | (raw[1] & 0xff);
        int h = ((raw[2] & 0xff) << 8) | (raw[3] & 0xff);
        int palLen = ((raw[4] & 0xff) << 8) | (raw[5] & 0xff);
        int pos = 6;
        if (w <= 0 || h <= 0 || palLen <= 0 || pos + palLen * 4 > raw.length) return null;
        int[] palette = new int[palLen];
        for (int i = 0; i < palLen; i++) {
            palette[i] = ((raw[pos] & 0xff) << 24)
                | ((raw[pos + 1] & 0xff) << 16)
                | ((raw[pos + 2] & 0xff) << 8)
                | (raw[pos + 3] & 0xff);
            pos += 4;
        }
        int total = w * h;
        int[] pixels = new int[total];
        int out = 0;
        while (pos < raw.length && out < total) {
            int ctrl = raw[pos++] & 0xff;
            if ((ctrl & 0x80) != 0) {
                if (pos >= raw.length) break;
                int count = (ctrl & 0x7f) + 1;
                int idx = raw[pos++] & 0xff;
                int col = (idx < palLen) ? palette[idx] : 0;
                for (int k = 0; k < count && out < total; k++) {
                    pixels[out++] = col;
                }
            } else {
                pixels[out++] = (ctrl < palLen) ? palette[ctrl] : 0;
            }
        }
        return new CachedSprite(w, h, pixels);
    }

    private static byte[] decodeBase64Bytes(String s) {
        int len = s.length();
        byte[] out = new byte[(len * 3) / 4];
        int outIdx = 0;
        int buf = 0;
        int bits = 0;
        for (int i = 0; i < len; i++) {
            char c = s.charAt(i);
            int val;
            if (c >= 'A' && c <= 'Z') val = c - 'A';
            else if (c >= 'a' && c <= 'z') val = c - 'a' + 26;
            else if (c >= '0' && c <= '9') val = c - '0' + 52;
            else if (c == '+') val = 62;
            else if (c == '/') val = 63;
            else continue;
            buf = (buf << 6) | val;
            bits += 6;
            if (bits >= 8) {
                bits -= 8;
                out[outIdx++] = (byte) ((buf >> bits) & 0xff);
            }
        }
        if (outIdx == out.length) return out;
        byte[] trimmed = new byte[outIdx];
        System.arraycopy(out, 0, trimmed, 0, outIdx);
        return trimmed;
    }

    /**
     * Draws a 3x3 colored dot on the minimap at the given world tile coordinates.
     * Intended to be called from onRenderMinimap() while DrawingArea is bound to the minimap buffer.
     */
    public void drawMinimapDot(int worldX, int worldY, int rgb) {
        if (game.myPlayer == null) return;
        int dx = ((worldX - game.baseX) * 4 + 2) - (game.myPlayer.x / 32);
        int dy = ((worldY - game.baseY) * 4 + 2) - (game.myPlayer.y / 32);
        if (dx * dx + dy * dy > 6400) return;

        int angle = (game.minimapInt1 + game.minimapInt2) & 0x7ff;
        int sin = Model.modelIntArray1[angle] * 256 / (game.minimapInt3 + 256);
        int cos = Model.modelIntArray2[angle] * 256 / (game.minimapInt3 + 256);
        int mx = (dy * sin + dx * cos) >> 16;
        int my = (dy * cos - dx * sin) >> 16;
        int sx = 94 + mx + 4;
        int sy = 83 - my - 4;
        if (sx < 1 || sy < 1 || sx + 1 >= DrawingArea.width || sy + 1 >= DrawingArea.height) return;
        DrawingArea.fillArea(3, sy - 1, rgb, 3, sx - 1);
    }

    /**
     * Draws a clipped 1px line in screen coordinates using Bresenham's algorithm.
     */
    public void drawLine(int x0, int y0, int x1, int y1, int rgb) {
        int[] pixels = DrawingArea.pixels;
        int w = DrawingArea.width;
        if (pixels == null || w <= 0) return;
        int minX = Math.max(0, DrawingArea.topX);
        int maxX = Math.min(w, DrawingArea.bottomX);
        int minY = Math.max(0, DrawingArea.topY);
        int maxY = Math.min(DrawingArea.height, DrawingArea.bottomY);
        int color = rgb & 0xffffff;

        int dx = Math.abs(x1 - x0);
        int sx = x0 < x1 ? 1 : -1;
        int dy = -Math.abs(y1 - y0);
        int sy = y0 < y1 ? 1 : -1;
        int err = dx + dy;
        while (true) {
            if (x0 >= minX && x0 < maxX && y0 >= minY && y0 < maxY) {
                pixels[x0 + y0 * w] = color;
            }
            if (x0 == x1 && y0 == y1) break;
            int e2 = 2 * err;
            if (e2 >= dy) {
                err += dy;
                x0 += sx;
            }
            if (e2 <= dx) {
                err += dx;
                y0 += sy;
            }
        }
    }

    /**
     * Draws a line between two world coordinates projected to screen space.
     */
    public void drawWorldLine(int x1, int y1, int x2, int y2, int heightOffset, int rgb) {
        int[] p1 = worldToScreen(x1, y1, heightOffset);
        int[] p2 = worldToScreen(x2, y2, heightOffset);
        if (p1 == null || p2 == null) return;
        drawLine(p1[0], p1[1], p2[0], p2[1], rgb);
    }

    /**
     * Draws an item icon sprite at the given screen coordinates.
     */
    public void drawItemSprite(int itemId, int x, int y) {
        drawItemSprite(itemId, 1, x, y);
    }

    /**
     * Draws an item icon sprite for the specified stack amount at the given screen coordinates.
     */
    public void drawItemSprite(int itemId, int amount, int x, int y) {
        if (itemId < 0) return;
        try {
            Sprite sprite = ItemDef.getSprite(itemId, Math.max(1, amount), 0);
            if (sprite != null) {
                sprite.drawSprite(x, y);
            }
        } catch (Throwable ignored) {}
    }

    /**
     * Draws a projected 3D bounding-box hull around an NPC.
     */
    public void drawNpcHull(PluginContext.NpcWrapper npc, int rgb) {
        if (npc == null) return;
        int size = Math.max(1, npc.size);
        drawTileBox(npc.worldX, npc.worldY, size, size, 120, rgb);
    }

    /**
     * Draws a projected 3D bounding-box outline around a scene object.
     */
    public void drawObjectOutline(PluginContext.SceneObjectWrapper obj, int rgb) {
        if (obj == null) return;
        drawTileBox(obj.worldX, obj.worldY, 1, 1, 110, rgb);
    }

    private int[] worldCornerToScreen(int worldX, int worldY, int heightOffset) {
        int localX = worldX - game.baseX;
        int localY = worldY - game.baseY;
        if (localX < 0 || localX > 104 || localY < 0 || localY > 104) {
            return null;
        }
        game.calcEntityScreenPos(localX * 128, heightOffset, localY * 128);
        if (game.spriteDrawX < 0 || game.spriteDrawY < 0) {
            return null;
        }
        return new int[]{game.spriteDrawX, game.spriteDrawY};
    }

    private void drawTileBox(int worldX, int worldY, int sizeX, int sizeY, int height, int rgb) {
        int x2 = worldX + sizeX;
        int y2 = worldY + sizeY;
        int[] b0 = worldCornerToScreen(worldX, worldY, 0);
        int[] b1 = worldCornerToScreen(x2, worldY, 0);
        int[] b2 = worldCornerToScreen(x2, y2, 0);
        int[] b3 = worldCornerToScreen(worldX, y2, 0);
        int[] t0 = worldCornerToScreen(worldX, worldY, height);
        int[] t1 = worldCornerToScreen(x2, worldY, height);
        int[] t2 = worldCornerToScreen(x2, y2, height);
        int[] t3 = worldCornerToScreen(worldX, y2, height);
        if (b0 != null && b1 != null) drawLine(b0[0], b0[1], b1[0], b1[1], rgb);
        if (b1 != null && b2 != null) drawLine(b1[0], b1[1], b2[0], b2[1], rgb);
        if (b2 != null && b3 != null) drawLine(b2[0], b2[1], b3[0], b3[1], rgb);
        if (b3 != null && b0 != null) drawLine(b3[0], b3[1], b0[0], b0[1], rgb);
        if (t0 != null && t1 != null) drawLine(t0[0], t0[1], t1[0], t1[1], rgb);
        if (t1 != null && t2 != null) drawLine(t1[0], t1[1], t2[0], t2[1], rgb);
        if (t2 != null && t3 != null) drawLine(t2[0], t2[1], t3[0], t3[1], rgb);
        if (t3 != null && t0 != null) drawLine(t3[0], t3[1], t0[0], t0[1], rgb);
        if (b0 != null && t0 != null) drawLine(b0[0], b0[1], t0[0], t0[1], rgb);
        if (b1 != null && t1 != null) drawLine(b1[0], b1[1], t1[0], t1[1], rgb);
        if (b2 != null && t2 != null) drawLine(b2[0], b2[1], t2[0], t2[1], rgb);
        if (b3 != null && t3 != null) drawLine(b3[0], b3[1], t3[0], t3[1], rgb);
    }

    public static final class OverlayButton {
        public final String id;
        public final int x;
        public final int y;
        public final int w;
        public final int h;

        OverlayButton(String id, int x, int y, int w, int h) {
            this.id = id;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }

        boolean contains(int px, int py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }
    }

    private final java.util.List<OverlayButton> overlayButtons = new java.util.ArrayList<>();

    public void clearOverlayButtons() {
        if (!overlayButtons.isEmpty()) {
            overlayButtons.clear();
        }
    }

    public void registerOverlayButton(String id, int x, int y, int w, int h) {
        if (id == null || w <= 0 || h <= 0) return;
        overlayButtons.add(new OverlayButton(id, x, y, w, h));
    }

    public String hitTestOverlayButton(int screenX, int screenY) {
        for (int i = overlayButtons.size() - 1; i >= 0; i--) {
            OverlayButton btn = overlayButtons.get(i);
            if (btn.contains(screenX, screenY)) {
                return btn.id;
            }
        }
        return null;
    }
}
