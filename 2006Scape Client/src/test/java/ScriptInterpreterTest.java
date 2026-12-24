import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

public class ScriptInterpreterTest {

    @Test
    public void parsesMetadataAndConfigItems() {
        String src =
            "// @name Test Script\n" +
            "// @author Tester\n" +
            "// @version 1.2.3\n" +
            "// @minApi 1.0.0\n" +
            "// @command test,tst\n" +
            "// @config attackCows|Attack Cows|bool|true\n" +
            "// @config maxRadius|Max Radius|int|18|5|35\n" +
            "// @config style|Style|choice|Aggressive|Accurate,Aggressive,Defensive\n" +
            "void onStart(ctx) {}\n";

        ScriptInterpreter.ScriptMetadata meta = ScriptInterpreter.parseMetadata(src);
        assertEquals("Test Script", meta.name);
        assertEquals("Tester", meta.author);
        assertEquals("1.2.3", meta.version);
        assertEquals("1.0.0", meta.minApiVersion);
        assertEquals(2, meta.commands.size());
        assertEquals("test", meta.commands.get(0));
        assertTrue(meta.configItems.size() >= 3);
    }

    @Test
    public void evaluatesControlFlowMathAndStringDispatch() {
        String src =
            "int total = 0;\n" +
            "String lastMsg = \"\";\n" +
            "int compute(int a, int b) {\n" +
            "    int i = 0;\n" +
            "    while (i < 3) {\n" +
            "        total += a + b;\n" +
            "        i++;\n" +
            "    }\n" +
            "    return Math.max(total, 10);\n" +
            "}\n" +
            "boolean checkChat(String msg) {\n" +
            "    lastMsg = msg.trim().toLowerCase();\n" +
            "    return lastMsg.contains(\"can't reach\") && lastMsg.length() > 5;\n" +
            "}\n";

        ScriptInterpreter.Environment env = ScriptInterpreter.compile(src);
        Object res = env.invoke("compute", 2, 3);
        assertEquals(15, ((Number) res).intValue());
        assertEquals(15, ((Number) env.getVariable("total")).intValue());

        Object matched = env.invoke("checkChat", "  I Can't Reach That! ");
        assertEquals(Boolean.TRUE, matched);
        assertEquals("i can't reach that!", env.getVariable("lastMsg"));
    }

    @Test
    public void evaluatesCollectionsNumbersAndStaticMethods() {
        String src =
            "int radius = 18;\n" +
            "void onConfigChanged(String key, Object value) {\n" +
            "    if (key == \"radius\") {\n" +
            "        radius = value.intValue();\n" +
            "    }\n" +
            "}\n" +
            "int sumList(Object list) {\n" +
            "    int acc = 0;\n" +
            "    int i = 0;\n" +
            "    while (i < list.size()) {\n" +
            "        acc += list.get(i);\n" +
            "        i++;\n" +
            "    }\n" +
            "    return acc;\n" +
            "}\n" +
            "String mapLookup(Object m, String k) {\n" +
            "    if (m.containsKey(k)) { return m.get(k); }\n" +
            "    return \"none\";\n" +
            "}\n" +
            "boolean checkHasAction(Object arr, String act) {\n" +
            "    return PluginContext.hasAction(arr, act);\n" +
            "}\n";

        ScriptInterpreter.Environment env = ScriptInterpreter.compile(src);
        env.invoke("onConfigChanged", "radius", Integer.valueOf(30));
        assertEquals(30, ((Number) env.getVariable("radius")).intValue());

        List<Integer> nums = new ArrayList<>();
        nums.add(4);
        nums.add(6);
        nums.add(10);
        assertEquals(20, ((Number) env.invoke("sumList", nums)).intValue());

        String[] actions = new String[] { "Talk-to", "Attack", null };
        assertEquals(Boolean.TRUE, env.invoke("checkHasAction", actions, "Attack"));
        assertEquals(Boolean.FALSE, env.invoke("checkHasAction", actions, "Trade"));

        Map<String, String> map = new HashMap<>();
        map.put("cow", "hide");
        assertTrue(map.containsKey("cow"));
        assertEquals("hide", env.invoke("mapLookup", map, "cow"));
    }

    @Test
    public void evaluatesTernaryModuloConstructorsAndIndexing() {
        String src =
            "int runCalc(int x) {\n" +
            "    int val = x > 5 ? x * 2 : x + 10;\n" +
            "    val *= 2;\n" +
            "    val /= 4;\n" +
            "    val %= 7;\n" +
            "    return val;\n" +
            "}\n" +
            "String testContainersAndIndexing() {\n" +
            "    List items = [10, 20, 30];\n" +
            "    items[1] = 25;\n" +
            "    Map m = new HashMap();\n" +
            "    m[\"key\"] = \"hello\";\n" +
            "    StringBuilder sb = new StringBuilder();\n" +
            "    sb.append(m[\"key\"]).append(\" (\").append(items[1]).append(\")-\").append(17 % 5);\n" +
            "    return sb.toString();\n" +
            "}\n";

        ScriptInterpreter.Environment env = ScriptInterpreter.compile(src);
        // x = 6 -> 12 * 2 = 24 / 4 = 6 % 7 = 6
        assertEquals(6, ((Number) env.invoke("runCalc", 6)).intValue());
        // x = 3 -> 13 * 2 = 26 / 4 = 6 % 7 = 6
        assertEquals(6, ((Number) env.invoke("runCalc", 3)).intValue());
        assertEquals("hello (25)-2", env.invoke("testContainersAndIndexing"));
    }

    @Test
    public void evaluatesForLoopsBreakContinueBracelessAndSwitch() {
        String src =
            "int sumForAndBreakContinue() {\n" +
            "    int sum = 0;\n" +
            "    for (int i = 0; i < 10; i++) {\n" +
            "        if (i % 2 == 0) continue;\n" +
            "        if (i > 7) break;\n" +
            "        sum += i;\n" +
            "    }\n" +
            "    return sum;\n" +
            "}\n" +
            "int sumForEach(List items) {\n" +
            "    int total = 0;\n" +
            "    for (Object item : items) total += item;\n" +
            "    return total;\n" +
            "}\n" +
            "String testSwitchAndBracelessIf(int v) {\n" +
            "    if (v < 0) return \"neg\";\n" +
            "    String res = \"\";\n" +
            "    switch (v) {\n" +
            "        case 1:\n" +
            "        case 2:\n" +
            "            res = \"low\";\n" +
            "            break;\n" +
            "        case 3:\n" +
            "            res = \"three\";\n" +
            "            break;\n" +
            "        default:\n" +
            "            res = \"other\";\n" +
            "    }\n" +
            "    return res;\n" +
            "}\n" +
            "String testMenuEntryFastPath() {\n" +
            "    MenuEntry me = new MenuEntry(\"Take @lre@Coins\", 234, 995, 10, 10);\n" +
            "    return me.matches(\"Take\", \"Coins\") ? MenuEntry.stripColorTags(me.getTarget()) : \"no\";\n" +
            "}\n";

        ScriptInterpreter.Environment env = ScriptInterpreter.compile(src);
        // 1 + 3 + 5 + 7 = 16
        assertEquals(16, ((Number) env.invoke("sumForAndBreakContinue")).intValue());
        assertEquals(60, ((Number) env.invoke("sumForEach", java.util.Arrays.asList(10, 20, 30))).intValue());
        assertEquals("neg", env.invoke("testSwitchAndBracelessIf", -1));
        assertEquals("low", env.invoke("testSwitchAndBracelessIf", 1));
        assertEquals("low", env.invoke("testSwitchAndBracelessIf", 2));
        assertEquals("three", env.invoke("testSwitchAndBracelessIf", 3));
        assertEquals("other", env.invoke("testSwitchAndBracelessIf", 99));
        assertEquals("Coins", env.invoke("testMenuEntryFastPath"));
    }

    @Test
    public void executesDrawingAndConfigChangeInInterpreter() {
        String src =
            "// @name Inline Orb Test\n" +
            "// @config showIcons|Show Icons|bool|true\n" +
            "boolean showIcons = true;\n" +
            "void drawOrb(Object g, int x, int y, int color) {\n" +
            "    g.fillRect(x, y, 20, 20, 0x151310, 256);\n" +
            "    g.fillRect(x + 2, y + 2, 16, 16, color, 256);\n" +
            "    g.drawRect(x, y, 20, 20, 0x5c5347);\n" +
            "}\n" +
            "void onConfigChanged(String key, Object value) {\n" +
            "    if (key == \"showIcons\") {\n" +
            "        showIcons = value;\n" +
            "    }\n" +
            "}\n";

        DrawingArea.initDrawingArea(156, 249, new int[249 * 156]);
        PluginGraphics g = new PluginGraphics(null);
        ScriptInterpreter.Environment env = ScriptInterpreter.compile(src);
        env.invoke("drawOrb", g, 1, 39, 0x9b1818);

        boolean foundLiquid = false;
        boolean foundFrame = false;
        for (int px : DrawingArea.pixels) {
            if (px == 0x9b1818) foundLiquid = true;
            if (px == 0x5c5347) foundFrame = true;
        }
        assertTrue("Expected liquid fill color in DrawingArea.pixels", foundLiquid);
        assertTrue("Expected frame border color in DrawingArea.pixels", foundFrame);

        ScriptInterpreter.ScriptMetadata meta = ScriptInterpreter.parseMetadata(src);
        ScriptInterpreter.InterpretedPlugin plugin = new ScriptInterpreter.InterpretedPlugin(meta, env);
        plugin.onConfigChanged("showIcons", Boolean.FALSE);
        assertEquals(Boolean.FALSE, env.getVariable("showIcons"));
        plugin.onConfigChanged("showIcons", Boolean.TRUE);
        assertEquals(Boolean.TRUE, env.getVariable("showIcons"));
    }
}
