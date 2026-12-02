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
}
