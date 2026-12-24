import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.*;

/**
 * Lightweight, zero-dependency Java/BeanShell-compatible script interpreter.
 * Runs on both Desktop JVM and Android ART without compiling bytecodes.
 */
public class ScriptInterpreter {

    private static final Map<Class<?>, Map<String, List<Method>>> METHOD_CACHE = new HashMap<>();
    private static final int MAX_ARITY_CACHE_SIZE = 512;
    private static final Map<String, Method> METHOD_BY_ARITY_CACHE = new HashMap<>();

    private static List<Method> getCachedMethods(Class<?> clazz, String methodName) {
        Map<String, List<Method>> byName = METHOD_CACHE.get(clazz);
        if (byName == null) {
            byName = new HashMap<>();
            try {
                for (Method m : clazz.getMethods()) {
                    String key = m.getName().toLowerCase(Locale.ROOT);
                    List<Method> bucket = byName.get(key);
                    if (bucket == null) {
                        bucket = new ArrayList<>(2);
                        byName.put(key, bucket);
                    }
                    bucket.add(m);
                }
            } catch (Throwable ignored) {
                // TeaVM may strip metadata for unscriptable classes; fast-paths handle common APIs.
            }
            METHOD_CACHE.put(clazz, byName);
        }
        List<Method> result = byName.get(methodName.toLowerCase(Locale.ROOT));
        return result != null ? result : Collections.<Method>emptyList();
    }

    public static class ScriptMetadata {
        public String name = "Unnamed Script";
        public String author = "Anonymous";
        public String description = "";
        public String version = "1.0.0";
        public String minApiVersion = "1.0.0";
        public String type = "script"; // "plugin" or "script"
        public boolean defaultEnabled = false;
        public List<String> commands = new ArrayList<>();
        public List<PluginConfigItem> configItems = new ArrayList<>();
    }

    public static ScriptMetadata parseMetadata(String source) {
        ScriptMetadata meta = new ScriptMetadata();
        String[] lines = source.split("\\r?\\n");
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.startsWith("//") || trimmed.startsWith("#")) {
                String comment = trimmed.substring(trimmed.startsWith("//") ? 2 : 1).trim();
                if (comment.startsWith("@name")) {
                    meta.name = comment.substring(5).trim();
                } else if (comment.startsWith("@author")) {
                    meta.author = comment.substring(7).trim();
                } else if (comment.startsWith("@desc")) {
                    meta.description = comment.substring(comment.indexOf(' ')).trim();
                } else if (comment.startsWith("@type")) {
                    meta.type = comment.substring(5).trim().toLowerCase();
                } else if (comment.startsWith("@version")) {
                    meta.version = comment.substring(8).trim();
                } else if (comment.startsWith("@minApi")) {
                    meta.minApiVersion = comment.substring(7).trim();
                } else if (comment.startsWith("@defaultEnabled")) {
                    meta.defaultEnabled = Boolean.parseBoolean(comment.substring(15).trim());
                } else if (comment.startsWith("@command")) {
                    String rawCmds = comment.substring(8).trim();
                    for (String c : rawCmds.split(",")) {
                        String clean = c.trim();
                        if (clean.startsWith("::")) clean = clean.substring(2).trim();
                        if (!clean.isEmpty()) {
                            meta.commands.add(clean.toLowerCase());
                        }
                    }
                } else if (comment.startsWith("@config")) {
                    // format: @config key|label|type|defaultValue[|extra][|section:Name][|when:otherKey]
                    String[] parts = comment.substring(7).trim().split("\\|");
                    String visibleWhen = null;
                    String section = null;
                    int partCount = parts.length;
                    while (partCount >= 5) {
                        String tail = parts[partCount - 1].trim();
                        if (tail.startsWith("when:")) {
                            visibleWhen = tail.substring(5).trim();
                            partCount--;
                        } else if (tail.startsWith("section:")) {
                            section = tail.substring(8).trim();
                            partCount--;
                        } else {
                            break;
                        }
                    }
                    if (partCount >= 4) {
                        String key = parts[0].trim();
                        String label = parts[1].trim();
                        String typeStr = parts[2].trim().toLowerCase();
                        String defStr = parts[3].trim();
                        PluginConfigItem item;
                        try {
                            if ("bool".equals(typeStr) || "boolean".equals(typeStr)) {
                                item = new PluginConfigItem(key, label, "", Boolean.parseBoolean(defStr));
                            } else if ("int".equals(typeStr) || "integer".equals(typeStr)) {
                                int min = partCount >= 5 ? Integer.parseInt(parts[4].trim()) : 0;
                                int max = partCount >= 6 ? Integer.parseInt(parts[5].trim()) : 100;
                                item = new PluginConfigItem(key, label, "", Integer.parseInt(defStr), min, max);
                            } else if ("slider".equals(typeStr)) {
                                int min = partCount >= 5 ? Integer.parseInt(parts[4].trim()) : 0;
                                int max = partCount >= 6 ? Integer.parseInt(parts[5].trim()) : 100;
                                int step = partCount >= 7 ? Integer.parseInt(parts[6].trim()) : 1;
                                item = PluginConfigItem.slider(key, label, "", Integer.parseInt(defStr), min, max, step);
                            } else if ("color".equals(typeStr)) {
                                int rgb = defStr.startsWith("#") ? Integer.parseInt(defStr.substring(1), 16)
                                        : (defStr.startsWith("0x") || defStr.startsWith("0X")) ? Integer.parseInt(defStr.substring(2), 16)
                                        : Integer.parseInt(defStr);
                                item = PluginConfigItem.color(key, label, "", rgb);
                            } else if ("keybind".equals(typeStr)) {
                                item = PluginConfigItem.keybind(key, label, "", defStr);
                            } else if ("choice".equals(typeStr) && partCount >= 5) {
                                String[] choices = parts[4].split(",");
                                for (int ci = 0; ci < choices.length; ci++) {
                                    choices[ci] = choices[ci].trim();
                                }
                                item = new PluginConfigItem(key, label, "", defStr, choices);
                            } else {
                                item = new PluginConfigItem(key, label, "", defStr);
                            }
                        } catch (NumberFormatException badNum) {
                            continue;
                        }
                        if (section != null && !section.isEmpty()) {
                            item.setSection(section);
                        }
                        if (visibleWhen != null && !visibleWhen.isEmpty()) {
                            item.setVisibleWhen(visibleWhen);
                        }
                        meta.configItems.add(item);
                    }
                }
            } else if (!trimmed.isEmpty()) {
                // First non-comment line, stop header parsing
                break;
            }
        }
        if (!meta.commands.isEmpty()) {
            boolean hasToggle = false;
            for (PluginConfigItem item : meta.configItems) {
                if ("chatCommands".equals(item.getKey())) {
                    hasToggle = true;
                    break;
                }
            }
            if (!hasToggle) {
                StringBuilder cmdLabel = new StringBuilder();
                for (int i = 0; i < meta.commands.size(); i++) {
                    if (i > 0) cmdLabel.append(", ");
                    cmdLabel.append("::").append(meta.commands.get(i));
                }
                meta.configItems.add(new PluginConfigItem("chatCommands", "Chat Commands",
                        "Allow " + cmdLabel + " in chat", true));
            }
        }
        return meta;
    }

    /**
     * Runtime execution environment holding functions, global variables, and evaluator.
     */
    private static String lastEvalExpr = "";
    private static String lastPhase = "";

    public static class Environment {
        private final Map<String, Object> globals = new HashMap<>();
        private final Map<String, FunctionDef> functions = new HashMap<>();
        private final Set<String> reportedErrors = new HashSet<>();

        public Environment() {
            globals.put("Skills", buildSkillConstants());
            globals.put("Tabs", buildTabConstants());
        }

        private static Map<String, Integer> buildSkillConstants() {
            Map<String, Integer> m = new HashMap<>();
            m.put("ATTACK", 0); m.put("DEFENCE", 1); m.put("STRENGTH", 2);
            m.put("HITPOINTS", 3); m.put("RANGED", 4); m.put("PRAYER", 5);
            m.put("MAGIC", 6); m.put("COOKING", 7); m.put("WOODCUTTING", 8);
            m.put("FLETCHING", 9); m.put("FISHING", 10); m.put("FIREMAKING", 11);
            m.put("CRAFTING", 12); m.put("SMITHING", 13); m.put("MINING", 14);
            m.put("HERBLORE", 15); m.put("AGILITY", 16); m.put("THIEVING", 17);
            m.put("SLAYER", 18); m.put("FARMING", 19); m.put("RUNECRAFTING", 20);
            return m;
        }

        private static Map<String, Integer> buildTabConstants() {
            Map<String, Integer> m = new HashMap<>();
            m.put("COMBAT", 0); m.put("STATS", 1); m.put("QUESTS", 2);
            m.put("INVENTORY", 3); m.put("EQUIPMENT", 4); m.put("PRAYER", 5);
            m.put("MAGIC", 6); m.put("FRIENDS", 8); m.put("IGNORES", 9);
            m.put("LOGOUT", 10); m.put("OPTIONS", 11); m.put("EMOTES", 12);
            m.put("MUSIC", 13);
            return m;
        }

        public void setVariable(String name, Object value) {
            globals.put(name, value);
        }

        public Object getVariable(String name) {
            return globals.get(name);
        }

        public boolean hasFunction(String name) {
            return functions.containsKey(name);
        }

        public void registerFunction(String name, List<String> paramNames, String body) {
            functions.put(name, new FunctionDef(name, paramNames, body));
        }

        public Object invoke(String name, Object... args) {
            FunctionDef fn = functions.get(name);
            if (fn == null) return null;
            return fn.execute(this, args);
        }

        /**
         * Invokes a hook function whether the script declares a leading {@code ctx} parameter or not.
         */
        public Object invokeWithOptionalCtx(String name, PluginContext ctx, Object... args) {
            FunctionDef fn = functions.get(name);
            if (fn == null) return null;
            if (fn.params.size() == args.length) {
                return fn.execute(this, args);
            }
            Object[] withCtx = new Object[args.length + 1];
            withCtx[0] = ctx;
            System.arraycopy(args, 0, withCtx, 1, args.length);
            return fn.execute(this, withCtx);
        }

        void reportRuntimeError(String fnName, Throwable t) {
            if (!reportedErrors.add(fnName)) return;
            String msg = t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName();
            msg = msg.replace("(JavaScript) TypeError: Cannot read properties of ", "NPE ");
            StackTraceElement[] st = t.getStackTrace();
            String loc = (st != null && st.length > 0) ? " @" + st[0].getMethodName() + ":" + st[0].getLineNumber() : "";
            PluginManager pm = PluginManager.get();
            if (pm != null && pm.getContext() != null && pm.getContext().isLoggedIn()) {
                String exprHint = (lastEvalExpr != null && !lastEvalExpr.isEmpty()) ? " [" + lastEvalExpr + "|" + lastPhase + "]" : "";
                pm.getContext().sendClientMessage("@red@[Script Error] " + fnName + exprHint + loc + ": " + msg);
            }
        }
    }

    public static class FunctionDef {
        final String name;
        final List<String> params;
        final List<Stmt> stmts;
        final Map<String, Integer> localSlotMap = new HashMap<>();

        FunctionDef(String name, List<String> params, String body) {
            this.name = name;
            this.params = params;
            for (int i = 0; i < params.size(); i++) {
                localSlotMap.put(params.get(i), i);
            }
            this.stmts = parseBlock(body);
        }

        public Object execute(Environment parentEnv, Object[] argValues) {
            Scope scope = new Scope(parentEnv.globals, false, localSlotMap);
            for (int i = 0; i < params.size() && i < argValues.length; i++) {
                scope.setLocalSlot(i, argValues[i]);
            }
            try {
                return executeStmts(stmts, scope, parentEnv);
            } catch (ReturnSignal r) {
                return r.value;
            } catch (Throwable t) {
                System.err.println("Script runtime error in function " + name + " [expr=" + lastEvalExpr + "]: " + t.getMessage());
                t.printStackTrace();
                parentEnv.reportRuntimeError(name, t);
                return null;
            }
        }
    }

    public static class Scope {
        private final Map<String, Object> globals;
        private final Map<String, Integer> slotMap;
        private Object[] slots;
        private boolean[] slotAssigned;
        private final boolean isGlobal;

        public Scope(Map<String, Object> globals) {
            this(globals, false, new HashMap<String, Integer>());
        }

        public Scope(Map<String, Object> globals, boolean isGlobal) {
            this(globals, isGlobal, isGlobal ? null : new HashMap<String, Integer>());
        }

        public Scope(Map<String, Object> globals, boolean isGlobal, Map<String, Integer> slotMap) {
            this.globals = globals;
            this.isGlobal = isGlobal;
            this.slotMap = slotMap;
            if (!isGlobal && slotMap != null) {
                int cap = Math.max(8, slotMap.size());
                this.slots = new Object[cap];
                this.slotAssigned = new boolean[cap];
            }
        }

        private int ensureSlot(String name) {
            Integer idx = slotMap.get(name);
            if (idx == null) {
                idx = slotMap.size();
                slotMap.put(name, idx);
            }
            if (idx >= slots.length) {
                int newCap = Math.max(idx + 1, slots.length * 2);
                slots = Arrays.copyOf(slots, newCap);
                slotAssigned = Arrays.copyOf(slotAssigned, newCap);
            }
            return idx;
        }

        public void setLocalSlot(int idx, Object value) {
            if (idx >= slots.length) {
                int newCap = Math.max(idx + 1, slots.length * 2);
                slots = Arrays.copyOf(slots, newCap);
                slotAssigned = Arrays.copyOf(slotAssigned, newCap);
            }
            slots[idx] = value;
            slotAssigned[idx] = true;
        }

        private boolean hasAssignedLocal(String name) {
            if (isGlobal || slotMap == null) return false;
            Integer idx = slotMap.get(name);
            return idx != null && idx < slotAssigned.length && slotAssigned[idx];
        }

        public void set(String name, Object value) {
            if (isGlobal) {
                globals.put(name, value);
            } else if (globals.containsKey(name) && !hasAssignedLocal(name)) {
                globals.put(name, value);
            } else {
                setLocalSlot(ensureSlot(name), value);
            }
        }

        public void setLocal(String name, Object value) {
            if (isGlobal) {
                globals.put(name, value);
            } else {
                setLocalSlot(ensureSlot(name), value);
            }
        }

        public Object get(String name) {
            if (!isGlobal && slotMap != null) {
                Integer idx = slotMap.get(name);
                if (idx != null && idx < slotAssigned.length && slotAssigned[idx]) {
                    return slots[idx];
                }
            }
            return globals.get(name);
        }

        public boolean contains(String name) {
            return hasAssignedLocal(name) || globals.containsKey(name);
        }
    }

    private static class ReturnSignal extends RuntimeException {
        final Object value;
        ReturnSignal(Object value) {
            this.value = value;
        }
    }

    private static class BreakSignal extends RuntimeException {}

    private static class ContinueSignal extends RuntimeException {}

    /**
     * Parses source code into functions and initial statements, returning an Environment.
     */
    public static Environment compile(String source) {
        Environment env = new Environment();
        env.setVariable("Math", Math.class);
        env.setVariable("System", System.class);
        env.setVariable("RSColors", RSColors.class);
        env.setVariable("ItemID", ItemID.class);
        env.setVariable("SkillID", SkillID.class);
        env.setVariable("NpcID", NpcID.class);
        env.setVariable("ObjectID", ObjectID.class);
        env.setVariable("PluginContext", PluginContext.class);
        env.setVariable("MenuEntry", MenuEntry.class);
        String cleaned = cleanComments(source);
        Scope globalScope = new Scope(env.globals, true);

        // Find function declarations: void onStart(...) { ... } or int loop(...) { ... }
        int pos = 0;
        int len = cleaned.length();

        while (pos < len) {
            // Find next function signature or statement
            int openBrace = cleaned.indexOf('{', pos);
            if (openBrace == -1) {
                // Execute trailing statements
                String statementBlock = cleaned.substring(pos).trim();
                if (!statementBlock.isEmpty()) {
                    executeBlock(statementBlock, globalScope, env);
                }
                break;
            }

            String prefix = cleaned.substring(pos, openBrace).trim();
            int lastSemi = prefix.lastIndexOf(';');
            if (lastSemi != -1) {
                String precedingStmts = prefix.substring(0, lastSemi + 1);
                executeBlock(precedingStmts, globalScope, env);
                prefix = prefix.substring(lastSemi + 1).trim();
            }

            int closeParen = prefix.lastIndexOf(')');
            int openParen = prefix.lastIndexOf('(');

            if (openParen != -1 && closeParen != -1 && openParen < closeParen) {
                // Looks like function: [type] name(arg1, arg2...)
                String funcHeader = prefix.substring(0, openParen).trim();
                String[] words = funcHeader.split("\\s+");
                String funcName = words[words.length - 1];

                String paramsStr = prefix.substring(openParen + 1, closeParen).trim();
                List<String> paramList = new ArrayList<>();
                if (!paramsStr.isEmpty()) {
                    for (String p : paramsStr.split(",")) {
                        String[] pParts = p.trim().split("\\s+");
                        paramList.add(pParts[pParts.length - 1]);
                    }
                }

                // Match closing brace
                int closeBrace = findMatchingBrace(cleaned, openBrace);
                if (closeBrace != -1) {
                    String funcBody = cleaned.substring(openBrace + 1, closeBrace);
                    env.registerFunction(funcName, paramList, funcBody);
                    pos = closeBrace + 1;
                    continue;
                }
            }

            // Not a function, advance pos to semicolon
            int semi = cleaned.indexOf(';', pos);
            if (semi != -1 && semi < openBrace) {
                String stmt = cleaned.substring(pos, semi + 1);
                executeBlock(stmt, globalScope, env);
                pos = semi + 1;
            } else {
                pos = openBrace + 1;
            }
        }

        return env;
    }

    private static int findMatchingBrace(String s, int openIndex) {
        int depth = 1;
        for (int i = openIndex + 1; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '{') depth++;
            else if (c == '}') {
                depth--;
                if (depth == 0) return i;
            }
        }
        return -1;
    }

    private static String cleanComments(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        int len = s.length();
        boolean inStr = false;
        for (int i = 0; i < len; i++) {
            char c = s.charAt(i);
            if (c == '"' && (i == 0 || s.charAt(i - 1) != '\\')) {
                inStr = !inStr;
                sb.append(c);
            } else if (!inStr && c == '/' && i + 1 < len && s.charAt(i + 1) == '/') {
                // Line comment
                int nextNl = s.indexOf('\n', i);
                if (nextNl == -1) break;
                i = nextNl - 1;
            } else if (!inStr && c == '/' && i + 1 < len && s.charAt(i + 1) == '*') {
                // Block comment
                int close = s.indexOf("*/", i + 2);
                if (close == -1) break;
                i = close + 1;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private interface Stmt {
        void execute(Scope scope, Environment env);
    }

    private static boolean isKeywordAt(String s, int pos, String kw) {
        int len = s.length();
        int kwLen = kw.length();
        return pos + kwLen <= len && s.startsWith(kw, pos)
                && (pos + kwLen == len || !Character.isJavaIdentifierPart(s.charAt(pos + kwLen)));
    }

    private static List<Stmt> parseBlock(String block) {
        List<Stmt> list = new ArrayList<>();
        int pos = 0;
        int len = block.length();
        int[] nextPos = new int[1];

        while (pos < len) {
            while (pos < len && Character.isWhitespace(block.charAt(pos))) pos++;
            if (pos >= len) break;
            Stmt s = parseOneStatement(block, pos, nextPos);
            if (s != null) {
                list.add(s);
            }
            pos = nextPos[0];
        }
        return list;
    }

    private static List<Stmt> parseBodyOrSingleStatement(String block, int pos, int[] outNextPos) {
        int len = block.length();
        while (pos < len && Character.isWhitespace(block.charAt(pos))) pos++;
        if (pos < len && block.charAt(pos) == '{') {
            int closeBrace = findMatchingBrace(block, pos);
            outNextPos[0] = closeBrace + 1;
            return parseBlock(block.substring(pos + 1, closeBrace));
        }
        Stmt single = parseOneStatement(block, pos, outNextPos);
        return single != null ? Collections.singletonList(single) : Collections.emptyList();
    }

    private static Stmt parseOneStatement(String block, int pos, int[] outNextPos) {
        int len = block.length();

        if (isKeywordAt(block, pos, "if")) {
            return parseIfStatement(block, pos, outNextPos);
        }

        if (isKeywordAt(block, pos, "while")) {
            int openParen = block.indexOf('(', pos);
            int closeParen = findMatchingParen(block, openParen);
            String condStr = block.substring(openParen + 1, closeParen);
            List<Stmt> loopStmts = parseBodyOrSingleStatement(block, closeParen + 1, outNextPos);
            return (scope, env) -> {
                int guard = 0;
                try {
                    while (guard++ < 1000 && isTruthy(evalExpression(condStr, scope, env))) {
                        try {
                            executeStmts(loopStmts, scope, env);
                        } catch (ContinueSignal ignored) {}
                    }
                } catch (BreakSignal ignored) {}
            };
        }

        if (isKeywordAt(block, pos, "for")) {
            return parseForStatement(block, pos, outNextPos);
        }

        if (isKeywordAt(block, pos, "switch")) {
            return parseSwitchStatement(block, pos, outNextPos);
        }

        if (isKeywordAt(block, pos, "return")) {
            int semi = block.indexOf(';', pos);
            String retExpr = semi != -1 ? block.substring(pos + 6, semi).trim() : block.substring(pos + 6).trim();
            outNextPos[0] = semi != -1 ? semi + 1 : len;
            return (scope, env) -> {
                Object val = retExpr.isEmpty() ? null : evalExpression(retExpr, scope, env);
                throw new ReturnSignal(val);
            };
        }

        if (isKeywordAt(block, pos, "break")) {
            int semi = block.indexOf(';', pos);
            outNextPos[0] = semi != -1 ? semi + 1 : len;
            return (scope, env) -> { throw new BreakSignal(); };
        }

        if (isKeywordAt(block, pos, "continue")) {
            int semi = block.indexOf(';', pos);
            outNextPos[0] = semi != -1 ? semi + 1 : len;
            return (scope, env) -> { throw new ContinueSignal(); };
        }

        int semi = block.indexOf(';', pos);
        if (semi == -1) {
            semi = len;
        }
        String stmt = block.substring(pos, semi).trim();
        outNextPos[0] = semi + 1;
        return stmt.isEmpty() ? null : parseSimpleStatement(stmt);
    }

    private static Stmt parseForStatement(String block, int pos, int[] outNextPos) {
        int openParen = block.indexOf('(', pos);
        int closeParen = findMatchingParen(block, openParen);
        String header = block.substring(openParen + 1, closeParen).trim();
        List<Stmt> bodyStmts = parseBodyOrSingleStatement(block, closeParen + 1, outNextPos);

        int colonIdx = findTopLevelOp(header, ":");
        int semiIdx = findTopLevelOp(header, ";");
        if (colonIdx != -1 && semiIdx == -1) {
            String left = header.substring(0, colonIdx).trim();
            String[] parts = left.split("\\s+");
            String varName = parts.length > 1 ? parts[parts.length - 1] : left;
            String iterableExpr = header.substring(colonIdx + 1).trim();
            return (scope, env) -> {
                Object iterObj = evalExpression(iterableExpr, scope, env);
                if (iterObj instanceof Iterable<?>) {
                    try {
                        int guard = 0;
                        for (Object item : (Iterable<?>) iterObj) {
                            if (guard++ >= 1000) break;
                            scope.set(varName, item);
                            try {
                                executeStmts(bodyStmts, scope, env);
                            } catch (ContinueSignal ignored) {}
                        }
                    } catch (BreakSignal ignored) {}
                } else if (iterObj != null && iterObj.getClass().isArray()) {
                    try {
                        int lenArr = Math.min(1000, java.lang.reflect.Array.getLength(iterObj));
                        for (int idx = 0; idx < lenArr; idx++) {
                            scope.set(varName, java.lang.reflect.Array.get(iterObj, idx));
                            try {
                                executeStmts(bodyStmts, scope, env);
                            } catch (ContinueSignal ignored) {}
                        }
                    } catch (BreakSignal ignored) {}
                }
            };
        }

        String initStr = "";
        String condStr = "";
        String updateStr = "";
        if (semiIdx != -1) {
            initStr = header.substring(0, semiIdx).trim();
            String rest = header.substring(semiIdx + 1);
            int semi2 = findTopLevelOp(rest, ";");
            if (semi2 != -1) {
                condStr = rest.substring(0, semi2).trim();
                updateStr = rest.substring(semi2 + 1).trim();
            } else {
                condStr = rest.trim();
            }
        }
        final Stmt initStmt = initStr.isEmpty() ? null : parseSimpleStatement(initStr);
        final String finalCond = condStr;
        final Stmt updateStmt = updateStr.isEmpty() ? null : parseSimpleStatement(updateStr);

        return (scope, env) -> {
            if (initStmt != null) {
                initStmt.execute(scope, env);
            }
            int guard = 0;
            try {
                while (guard++ < 1000 && (finalCond.isEmpty() || isTruthy(evalExpression(finalCond, scope, env)))) {
                    try {
                        executeStmts(bodyStmts, scope, env);
                    } catch (ContinueSignal ignored) {}
                    if (updateStmt != null) {
                        updateStmt.execute(scope, env);
                    }
                }
            } catch (BreakSignal ignored) {}
        };
    }

    private static Stmt parseSwitchStatement(String block, int pos, int[] outNextPos) {
        int openParen = block.indexOf('(', pos);
        int closeParen = findMatchingParen(block, openParen);
        String switchExpr = block.substring(openParen + 1, closeParen).trim();
        int openBrace = block.indexOf('{', closeParen);
        int closeBrace = findMatchingBrace(block, openBrace);
        outNextPos[0] = closeBrace + 1;

        String body = block.substring(openBrace + 1, closeBrace);
        List<String> caseExprs = new ArrayList<>();
        List<List<Stmt>> caseBodies = new ArrayList<>();
        int[] defaultIdx = new int[]{-1};

        int p = 0;
        int bLen = body.length();
        int currentStart = -1;
        String currentLabel = null;
        boolean currentIsDefault = false;

        int depthParen = 0;
        int depthBrace = 0;
        boolean inStr = false;
        while (p < bLen) {
            char c = body.charAt(p);
            if (c == '"' && (p == 0 || body.charAt(p - 1) != '\\')) {
                inStr = !inStr;
                p++;
                continue;
            }
            if (!inStr) {
                if (c == '(') { depthParen++; p++; continue; }
                if (c == ')') { depthParen--; p++; continue; }
                if (c == '{') { depthBrace++; p++; continue; }
                if (c == '}') { depthBrace--; p++; continue; }
                if (depthParen == 0 && depthBrace == 0) {
                    boolean isCase = isKeywordAt(body, p, "case");
                    boolean isDef = !isCase && isKeywordAt(body, p, "default");
                    if (isCase || isDef) {
                        int colon = body.indexOf(':', p);
                        if (colon != -1) {
                            if (currentStart != -1) {
                                int idx = caseBodies.size();
                                caseExprs.add(currentLabel);
                                caseBodies.add(parseBlock(body.substring(currentStart, p)));
                                if (currentIsDefault) defaultIdx[0] = idx;
                            }
                            currentIsDefault = isDef;
                            currentLabel = isCase ? body.substring(p + 4, colon).trim() : null;
                            currentStart = colon + 1;
                            p = colon + 1;
                            continue;
                        }
                    }
                }
            }
            p++;
        }
        if (currentStart != -1) {
            int idx = caseBodies.size();
            caseExprs.add(currentLabel);
            caseBodies.add(parseBlock(body.substring(currentStart)));
            if (currentIsDefault) defaultIdx[0] = idx;
        }

        final int defIndex = defaultIdx[0];
        return (scope, env) -> {
            Object val = evalExpression(switchExpr, scope, env);
            int matchIdx = -1;
            for (int i = 0; i < caseExprs.size(); i++) {
                String lbl = caseExprs.get(i);
                if (lbl != null && safeEquals(val, evalExpression(lbl, scope, env))) {
                    matchIdx = i;
                    break;
                }
            }
            if (matchIdx == -1) matchIdx = defIndex;
            if (matchIdx != -1) {
                try {
                    for (int i = matchIdx; i < caseBodies.size(); i++) {
                        executeStmts(caseBodies.get(i), scope, env);
                    }
                } catch (BreakSignal ignored) {}
            }
        };
    }

    private static Stmt parseIfStatement(String block, int pos, int[] outNextPos) {
        int len = block.length();
        int openParen = block.indexOf('(', pos);
        int closeParen = findMatchingParen(block, openParen);
        String condStr = block.substring(openParen + 1, closeParen);

        int[] bodyNext = new int[1];
        List<Stmt> thenStmts = parseBodyOrSingleStatement(block, closeParen + 1, bodyNext);

        int nextPos = bodyNext[0];
        while (nextPos < len && Character.isWhitespace(block.charAt(nextPos))) nextPos++;

        List<Stmt> elseStmts = null;
        if (isKeywordAt(block, nextPos, "else")) {
            int afterElse = nextPos + 4;
            int[] elseNext = new int[1];
            elseStmts = parseBodyOrSingleStatement(block, afterElse, elseNext);
            nextPos = elseNext[0];
        }

        outNextPos[0] = nextPos;
        final List<Stmt> finalElse = elseStmts;
        return (scope, env) -> {
            if (isTruthy(evalExpression(condStr, scope, env))) {
                executeStmts(thenStmts, scope, env);
            } else if (finalElse != null) {
                executeStmts(finalElse, scope, env);
            }
        };
    }

    private static Stmt parseSimpleStatement(String stmt) {
        int compIdx = -1;
        char compOp = 0;
        String[] compOps = {"+=", "-=", "*=", "/=", "%="};
        for (int k = 0; k < compOps.length; k++) {
            int idx = findTopLevelOp(stmt, compOps[k]);
            if (idx != -1 && (compIdx == -1 || idx < compIdx)) {
                compIdx = idx;
                compOp = compOps[k].charAt(0);
            }
        }
        if (compIdx != -1) {
            final char op = compOp;
            String varName = stmt.substring(0, compIdx).trim();
            String right = stmt.substring(compIdx + 2).trim();
            return (scope, env) -> {
                Object cur = scope.get(varName);
                Object rhs = evalExpression(right, scope, env);
                if (op == '+' && (cur instanceof String || rhs instanceof String)) {
                    scope.set(varName, safeToString(cur) + safeToString(rhs));
                } else if (isIntegral(cur) && isIntegral(rhs)) {
                    long a = ((Number) cur).longValue();
                    long b = ((Number) rhs).longValue();
                    long res;
                    if (op == '+') res = a + b;
                    else if (op == '-') res = a - b;
                    else if (op == '*') res = a * b;
                    else if (op == '/') res = b != 0 ? a / b : 0;
                    else res = b != 0 ? a % b : 0;
                    scope.set(varName, toIntegralResult(cur, rhs, res));
                } else {
                    double a = toDouble(cur);
                    double b = toDouble(rhs);
                    double res;
                    if (op == '+') res = a + b;
                    else if (op == '-') res = a - b;
                    else if (op == '*') res = a * b;
                    else if (op == '/') res = b != 0 ? a / b : 0;
                    else res = b != 0 ? a % b : 0;
                    scope.set(varName, res);
                }
            };
        }

        int eqIndex = findTopLevelOp(stmt, "=");
        if (eqIndex != -1
                && (eqIndex + 1 >= stmt.length() || stmt.charAt(eqIndex + 1) != '=')
                && (eqIndex == 0 || (stmt.charAt(eqIndex - 1) != '!' && stmt.charAt(eqIndex - 1) != '<' && stmt.charAt(eqIndex - 1) != '>'))) {
            String left = stmt.substring(0, eqIndex).trim();
            String right = stmt.substring(eqIndex + 1).trim();
            if (left.endsWith("]")) {
                int openBracket = findMatchingOpenBracket(left);
                if (openBracket > 0) {
                    String targetExpr = left.substring(0, openBracket).trim();
                    String idxExpr = left.substring(openBracket + 1, left.length() - 1).trim();
                    return (scope, env) -> {
                        Object target = evalExpression(targetExpr, scope, env);
                        Object idx = evalExpression(idxExpr, scope, env);
                        Object val = evalExpression(right, scope, env);
                        setIndexValue(target, idx, val);
                    };
                }
            }
            String[] parts = left.split("\\s+");
            String varName = parts.length > 1 ? parts[parts.length - 1] : left;
            return (scope, env) -> {
                Object val = evalExpression(right, scope, env);
                scope.set(varName, val);
            };
        }

        if (stmt.endsWith("++") || stmt.endsWith("--")) {
            boolean isInc = stmt.endsWith("++");
            String varName = stmt.substring(0, stmt.length() - 2).trim();
            return (scope, env) -> {
                Object cur = scope.get(varName);
                int num = (cur instanceof Number) ? ((Number) cur).intValue() : 0;
                scope.set(varName, isInc ? num + 1 : num - 1);
            };
        }

        return (scope, env) -> evalExpression(stmt, scope, env);
    }

    private static Object executeStmts(List<Stmt> stmts, Scope scope, Environment env) {
        for (int i = 0; i < stmts.size(); i++) {
            stmts.get(i).execute(scope, env);
        }
        return null;
    }

    private static Object executeBlock(String block, Scope scope, Environment env) {
        return executeStmts(parseBlock(block), scope, env);
    }

    private static int findMatchingParen(String s, int openIndex) {
        int depth = 1;
        for (int i = openIndex + 1; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '(') depth++;
            else if (c == ')') {
                depth--;
                if (depth == 0) return i;
            }
        }
        return -1;
    }

    public static Object evalExpression(String expr, Scope scope, Environment env) {
        if (expr == null) return null;
        expr = expr.trim();
        lastEvalExpr = expr;
        lastPhase = "eval";
        if (expr.isEmpty()) return null;

        // Parentheses
        if (expr.startsWith("(") && expr.endsWith(")")) {
            int closeParen = findMatchingParen(expr, 0);
            if (closeParen == expr.length() - 1) {
                return evalExpression(expr.substring(1, expr.length() - 1), scope, env);
            }
        }

        // Ternary conditional: cond ? a : b
        int qIdx = findTopLevelOp(expr, "?");
        if (qIdx != -1) {
            int colonIdx = findMatchingTernaryColon(expr, qIdx);
            if (colonIdx != -1) {
                boolean cond = isTruthy(evalExpression(expr.substring(0, qIdx), scope, env));
                return cond
                        ? evalExpression(expr.substring(qIdx + 1, colonIdx), scope, env)
                        : evalExpression(expr.substring(colonIdx + 1), scope, env);
            }
        }

        // Logical OR: ||
        int orIdx = findTopLevelOp(expr, "||");
        if (orIdx != -1) {
            boolean left = isTruthy(evalExpression(expr.substring(0, orIdx), scope, env));
            if (left) return true;
            return isTruthy(evalExpression(expr.substring(orIdx + 2), scope, env));
        }

        // Logical AND: &&
        int andIdx = findTopLevelOp(expr, "&&");
        if (andIdx != -1) {
            boolean left = isTruthy(evalExpression(expr.substring(0, andIdx), scope, env));
            if (!left) return false;
            return isTruthy(evalExpression(expr.substring(andIdx + 2), scope, env));
        }

        // Equality: == and !=
        int eqIdx = findTopLevelOp(expr, "==");
        if (eqIdx != -1) {
            Object a = evalExpression(expr.substring(0, eqIdx), scope, env);
            Object b = evalExpression(expr.substring(eqIdx + 2), scope, env);
            return safeEquals(a, b);
        }
        int neIdx = findTopLevelOp(expr, "!=");
        if (neIdx != -1) {
            Object a = evalExpression(expr.substring(0, neIdx), scope, env);
            Object b = evalExpression(expr.substring(neIdx + 2), scope, env);
            return !safeEquals(a, b);
        }

        // Comparison: <=, >=, <, >
        int lteIdx = findTopLevelOp(expr, "<=");
        if (lteIdx != -1) {
            double a = toDouble(evalExpression(expr.substring(0, lteIdx), scope, env));
            double b = toDouble(evalExpression(expr.substring(lteIdx + 2), scope, env));
            return a <= b;
        }
        int gteIdx = findTopLevelOp(expr, ">=");
        if (gteIdx != -1) {
            double a = toDouble(evalExpression(expr.substring(0, gteIdx), scope, env));
            double b = toDouble(evalExpression(expr.substring(gteIdx + 2), scope, env));
            return a >= b;
        }
        int ltIdx = findTopLevelOp(expr, "<");
        if (ltIdx != -1) {
            double a = toDouble(evalExpression(expr.substring(0, ltIdx), scope, env));
            double b = toDouble(evalExpression(expr.substring(ltIdx + 1), scope, env));
            return a < b;
        }
        int gtIdx = findTopLevelOp(expr, ">");
        if (gtIdx != -1) {
            double a = toDouble(evalExpression(expr.substring(0, gtIdx), scope, env));
            double b = toDouble(evalExpression(expr.substring(gtIdx + 1), scope, env));
            return a > b;
        }

        // Addition & Subtraction: + and -
        int addIdx = findTopLevelOp(expr, "+");
        if (addIdx != -1) {
            Object a = evalExpression(expr.substring(0, addIdx), scope, env);
            Object b = evalExpression(expr.substring(addIdx + 1), scope, env);
            if (a instanceof String || b instanceof String) {
                return safeToString(a) + safeToString(b);
            }
            if (isIntegral(a) && isIntegral(b)) {
                return toIntegralResult(a, b, ((Number) a).longValue() + ((Number) b).longValue());
            }
            return toDouble(a) + toDouble(b);
        }
        int subIdx = findTopLevelOp(expr, "-");
        if (subIdx != -1 && subIdx > 0 && !isOperator(expr.charAt(subIdx - 1))) {
            Object a = evalExpression(expr.substring(0, subIdx), scope, env);
            Object b = evalExpression(expr.substring(subIdx + 1), scope, env);
            if (isIntegral(a) && isIntegral(b)) {
                return toIntegralResult(a, b, ((Number) a).longValue() - ((Number) b).longValue());
            }
            return toDouble(a) - toDouble(b);
        }

        // Multiplication & Division: * and /
        int mulIdx = findTopLevelOp(expr, "*");
        if (mulIdx != -1) {
            Object a = evalExpression(expr.substring(0, mulIdx), scope, env);
            Object b = evalExpression(expr.substring(mulIdx + 1), scope, env);
            if (isIntegral(a) && isIntegral(b)) {
                return toIntegralResult(a, b, ((Number) a).longValue() * ((Number) b).longValue());
            }
            return toDouble(a) * toDouble(b);
        }
        int divIdx = findTopLevelOp(expr, "/");
        if (divIdx != -1) {
            Object a = evalExpression(expr.substring(0, divIdx), scope, env);
            Object b = evalExpression(expr.substring(divIdx + 1), scope, env);
            if (isIntegral(a) && isIntegral(b)) {
                long lb = ((Number) b).longValue();
                return lb != 0 ? toIntegralResult(a, b, ((Number) a).longValue() / lb) : 0;
            }
            double db = toDouble(b);
            return db != 0 ? toDouble(a) / db : 0;
        }
        int modIdx = findTopLevelOp(expr, "%");
        if (modIdx != -1) {
            Object a = evalExpression(expr.substring(0, modIdx), scope, env);
            Object b = evalExpression(expr.substring(modIdx + 1), scope, env);
            if (isIntegral(a) && isIntegral(b)) {
                long lb = ((Number) b).longValue();
                return lb != 0 ? toIntegralResult(a, b, ((Number) a).longValue() % lb) : 0;
            }
            double db = toDouble(b);
            return db != 0 ? toDouble(a) % db : 0;
        }

        // Unary NOT: !
        if (expr.startsWith("!")) {
            return !isTruthy(evalExpression(expr.substring(1), scope, env));
        }

        // Unary Negation: -
        if (expr.startsWith("-")) {
            return -toDouble(evalExpression(expr.substring(1), scope, env));
        }

        // Literals
        if (expr.startsWith("\"") && expr.endsWith("\"") && expr.length() >= 2) {
            return expr.substring(1, expr.length() - 1);
        }
        if ("true".equalsIgnoreCase(expr)) return Boolean.TRUE;
        if ("false".equalsIgnoreCase(expr)) return Boolean.FALSE;
        if ("null".equalsIgnoreCase(expr)) return null;

        if (expr.matches("^0[xX][0-9a-fA-F]+$")) {
            return (int) Long.parseLong(expr.substring(2), 16);
        }
        if (expr.matches("^-?\\d+[lL]$")) {
            return Long.parseLong(expr.substring(0, expr.length() - 1));
        }
        if (expr.matches("^-?\\d+$")) {
            try {
                return Integer.parseInt(expr);
            } catch (NumberFormatException e) {
                return Long.parseLong(expr);
            }
        }
        if (expr.matches("^-?\\d*\\.\\d+$")) {
            return Double.parseDouble(expr);
        }

        // List literals: [a, b, c]
        if (expr.startsWith("[") && expr.endsWith("]")) {
            int closeBracket = findMatchingCloseBracket(expr, 0);
            if (closeBracket == expr.length() - 1) {
                String inner = expr.substring(1, expr.length() - 1).trim();
                return new ArrayList<>(parseArguments(inner, scope, env));
            }
        }

        // Constructor invocation: new ClassName(args)
        if (expr.startsWith("new ") && expr.endsWith(")")) {
            int openParen = findMethodOpenParen(expr);
            if (openParen > 4) {
                String className = expr.substring(4, openParen).trim();
                int genericIdx = className.indexOf('<');
                if (genericIdx != -1) {
                    className = className.substring(0, genericIdx).trim();
                }
                String argsStr = expr.substring(openParen + 1, expr.length() - 1).trim();
                List<Object> argsList = parseArguments(argsStr, scope, env);
                return constructObject(className, argsList, env);
            }
        }

        // Index access: target[idx]
        if (expr.endsWith("]")) {
            int openBracket = findMatchingOpenBracket(expr);
            if (openBracket > 0) {
                String targetExpr = expr.substring(0, openBracket).trim();
                String idxExpr = expr.substring(openBracket + 1, expr.length() - 1).trim();
                Object target = evalExpression(targetExpr, scope, env);
                Object idx = evalExpression(idxExpr, scope, env);
                return getIndexValue(target, idx);
            }
        }

        // Method invocation or member access: obj.method(args) or func(args)
        if (expr.endsWith(")")) {
            int openParen = findMethodOpenParen(expr);
            if (openParen != -1) {
                String callerAndMethod = expr.substring(0, openParen).trim();
                String argsStr = expr.substring(openParen + 1, expr.length() - 1).trim();
                List<Object> argsList = parseArguments(argsStr, scope, env);

                int dot = callerAndMethod.lastIndexOf('.');
                if (dot != -1) {
                    String targetExpr = callerAndMethod.substring(0, dot).trim();
                    String methodName = callerAndMethod.substring(dot + 1).trim();
                    Object target = evalExpression(targetExpr, scope, env);
                    return invokeMethod(target, methodName, argsList);
                } else {
                    // Function call in current environment
                    return env.invoke(callerAndMethod, argsList.toArray());
                }
            }
        }

        // Field / property access: obj.field
        if (expr.contains(".")) {
            int dot = expr.lastIndexOf('.');
            String targetExpr = expr.substring(0, dot).trim();
            String fieldName = expr.substring(dot + 1).trim();
            Object target = evalExpression(targetExpr, scope, env);
            return getProperty(target, fieldName);
        }

        // Variable lookup
        if (scope.contains(expr)) {
            return scope.get(expr);
        }

        return null;
    }

    private static int findTopLevelOp(String s, String op) {
        int depthParen = 0;
        int depthBrace = 0;
        int depthBracket = 0;
        boolean inStr = false;
        int len = s.length();
        int opLen = op.length();

        for (int i = 0; i <= len - opLen; i++) {
            char c = s.charAt(i);
            if (c == '"' && (i == 0 || s.charAt(i - 1) != '\\')) {
                inStr = !inStr;
            } else if (!inStr) {
                if (c == '(') depthParen++;
                else if (c == ')') depthParen--;
                else if (c == '{') depthBrace++;
                else if (c == '}') depthBrace--;
                else if (c == '[') depthBracket++;
                else if (c == ']') depthBracket--;
                else if (depthParen == 0 && depthBrace == 0 && depthBracket == 0) {
                    if (s.startsWith(op, i)) {
                        return i;
                    }
                }
            }
        }
        return -1;
    }

    private static int findMatchingTernaryColon(String s, int qIdx) {
        int depthParen = 0;
        int depthBrace = 0;
        int depthBracket = 0;
        int ternaryDepth = 1;
        boolean inStr = false;
        for (int i = qIdx + 1; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"' && (i == 0 || s.charAt(i - 1) != '\\')) {
                inStr = !inStr;
            } else if (!inStr) {
                if (c == '(') depthParen++;
                else if (c == ')') depthParen--;
                else if (c == '{') depthBrace++;
                else if (c == '}') depthBrace--;
                else if (c == '[') depthBracket++;
                else if (c == ']') depthBracket--;
                else if (depthParen == 0 && depthBrace == 0 && depthBracket == 0) {
                    if (c == '?') ternaryDepth++;
                    else if (c == ':') {
                        ternaryDepth--;
                        if (ternaryDepth == 0) return i;
                    }
                }
            }
        }
        return -1;
    }

    private static int findMatchingCloseBracket(String s, int openIndex) {
        int depth = 1;
        boolean inStr = false;
        for (int i = openIndex + 1; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"' && (i == 0 || s.charAt(i - 1) != '\\')) {
                inStr = !inStr;
            } else if (!inStr) {
                if (c == '[') depth++;
                else if (c == ']') {
                    depth--;
                    if (depth == 0) return i;
                }
            }
        }
        return -1;
    }

    private static int findMatchingOpenBracket(String s) {
        int depth = 0;
        boolean inStr = false;
        for (int i = s.length() - 1; i >= 0; i--) {
            char c = s.charAt(i);
            if (c == '"' && (i == 0 || s.charAt(i - 1) != '\\')) {
                inStr = !inStr;
            } else if (!inStr) {
                if (c == ']') depth++;
                else if (c == '[') {
                    depth--;
                    if (depth == 0) return i;
                }
            }
        }
        return -1;
    }

    private static Object getIndexValue(Object target, Object idx) {
        lastPhase = "getIdx";
        if (target == null || idx == null) return null;
        if (target instanceof List<?>) {
            return ((List<?>) target).get(((Number) idx).intValue());
        }
        if (target instanceof Map<?, ?>) {
            return ((Map<?, ?>) target).get(idx);
        }
        if (target instanceof String) {
            return String.valueOf(((String) target).charAt(((Number) idx).intValue()));
        }
        if (target.getClass().isArray()) {
            return java.lang.reflect.Array.get(target, ((Number) idx).intValue());
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private static void setIndexValue(Object target, Object idx, Object val) {
        lastPhase = "setIdx:" + idx;
        if (target == null || idx == null) return;
        if (target instanceof List<?>) {
            ((List<Object>) target).set(((Number) idx).intValue(), val);
        } else if (target instanceof Map<?, ?>) {
            ((Map<Object, Object>) target).put(idx, val);
        } else if (target.getClass().isArray()) {
            java.lang.reflect.Array.set(target, ((Number) idx).intValue(), convertArg(val, target.getClass().getComponentType()));
        }
    }

    private static Object constructObject(String className, List<Object> args, Environment env) {
        if ("ArrayList".equals(className) || "java.util.ArrayList".equals(className) || "List".equals(className)) {
            if (args.size() == 1 && args.get(0) instanceof Collection<?>) {
                return new ArrayList<>((Collection<?>) args.get(0));
            }
            if (args.size() == 1 && args.get(0) instanceof Number) {
                return new ArrayList<>(((Number) args.get(0)).intValue());
            }
            return new ArrayList<>();
        }
        if ("HashMap".equals(className) || "java.util.HashMap".equals(className) || "Map".equals(className)) {
            if (args.size() == 1 && args.get(0) instanceof Map<?, ?>) {
                return new HashMap<>((Map<?, ?>) args.get(0));
            }
            return new HashMap<>();
        }
        if ("LinkedHashMap".equals(className) || "java.util.LinkedHashMap".equals(className)) {
            if (args.size() == 1 && args.get(0) instanceof Map<?, ?>) {
                return new LinkedHashMap<>((Map<?, ?>) args.get(0));
            }
            return new LinkedHashMap<>();
        }
        if ("HashSet".equals(className) || "java.util.HashSet".equals(className) || "Set".equals(className)) {
            if (args.size() == 1 && args.get(0) instanceof Collection<?>) {
                return new HashSet<>((Collection<?>) args.get(0));
            }
            return new HashSet<>();
        }
        if ("StringBuilder".equals(className) || "java.lang.StringBuilder".equals(className)) {
            if (args.size() == 1 && args.get(0) != null) {
                return new StringBuilder(safeToString(args.get(0)));
            }
            return new StringBuilder();
        }
        if (("WorldArea".equals(className) || "PluginContext.WorldArea".equals(className)) && args.size() == 4) {
            return new PluginContext.WorldArea(
                    (int) toDouble(args.get(0)),
                    (int) toDouble(args.get(1)),
                    (int) toDouble(args.get(2)),
                    (int) toDouble(args.get(3)));
        }
        if ("MenuEntry".equals(className) && args.size() == 5) {
            return new MenuEntry(
                    safeToString(args.get(0)),
                    (int) toDouble(args.get(1)),
                    (int) toDouble(args.get(2)),
                    (int) toDouble(args.get(3)),
                    (int) toDouble(args.get(4)));
        }
        try {
            Object var = env != null ? env.getVariable(className) : null;
            Class<?> clazz = (var instanceof Class<?>) ? (Class<?>) var : Class.forName(className);
            for (java.lang.reflect.Constructor<?> ctor : clazz.getConstructors()) {
                Class<?>[] pTypes = ctor.getParameterTypes();
                if (pTypes.length == args.size()) {
                    Object[] converted = new Object[args.size()];
                    for (int i = 0; i < args.size(); i++) {
                        converted[i] = convertArg(args.get(i), pTypes[i]);
                    }
                    return ctor.newInstance(converted);
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static boolean isOperator(char c) {
        return c == '+' || c == '-' || c == '*' || c == '/' || c == '%' || c == '=' || c == '<' || c == '>' || c == '!' || c == '&' || c == '|';
    }

    private static int findMethodOpenParen(String s) {
        int depth = 0;
        boolean inStr = false;
        for (int i = s.length() - 1; i >= 0; i--) {
            char c = s.charAt(i);
            if (c == '"' && (i == 0 || s.charAt(i - 1) != '\\')) {
                inStr = !inStr;
            } else if (!inStr) {
                if (c == ')') depth++;
                else if (c == '(') {
                    depth--;
                    if (depth == 0) return i;
                }
            }
        }
        return -1;
    }

    private static List<Object> parseArguments(String argsStr, Scope scope, Environment env) {
        if (argsStr == null || argsStr.trim().isEmpty()) return Collections.emptyList();
        List<Object> list = new ArrayList<>();
        int depthParen = 0;
        int depthBrace = 0;
        int depthBracket = 0;
        boolean inStr = false;
        int start = 0;
        int len = argsStr.length();

        for (int i = 0; i < len; i++) {
            char c = argsStr.charAt(i);
            if (c == '"' && (i == 0 || argsStr.charAt(i - 1) != '\\')) {
                inStr = !inStr;
            } else if (!inStr) {
                if (c == '(') depthParen++;
                else if (c == ')') depthParen--;
                else if (c == '{') depthBrace++;
                else if (c == '}') depthBrace--;
                else if (c == '[') depthBracket++;
                else if (c == ']') depthBracket--;
                else if (c == ',' && depthParen == 0 && depthBrace == 0 && depthBracket == 0) {
                    list.add(evalExpression(argsStr.substring(start, i), scope, env));
                    start = i + 1;
                }
            }
        }
        if (start < len) {
            list.add(evalExpression(argsStr.substring(start), scope, env));
        }
        return list;
    }

    private static Object invokeMethod(Object target, String methodName, List<Object> args) {
        lastPhase = "invoke:" + methodName;
        if (target == null) return null;
        if (target == Math.class) {
            if ("max".equalsIgnoreCase(methodName) && args.size() == 2) {
                double a = toDouble(args.get(0)), b = toDouble(args.get(1));
                if (args.get(0) instanceof Double || args.get(1) instanceof Double || args.get(0) instanceof Float || args.get(1) instanceof Float) {
                    return Math.max(a, b);
                }
                long la = (args.get(0) instanceof Number) ? ((Number) args.get(0)).longValue() : (long) a;
                long lb = (args.get(1) instanceof Number) ? ((Number) args.get(1)).longValue() : (long) b;
                return Math.max(la, lb);
            }
            if ("min".equalsIgnoreCase(methodName) && args.size() == 2) {
                double a = toDouble(args.get(0)), b = toDouble(args.get(1));
                if (args.get(0) instanceof Double || args.get(1) instanceof Double || args.get(0) instanceof Float || args.get(1) instanceof Float) {
                    return Math.min(a, b);
                }
                long la = (args.get(0) instanceof Number) ? ((Number) args.get(0)).longValue() : (long) a;
                long lb = (args.get(1) instanceof Number) ? ((Number) args.get(1)).longValue() : (long) b;
                return Math.min(la, lb);
            }
            if ("abs".equalsIgnoreCase(methodName) && args.size() == 1) {
                if (args.get(0) instanceof Double || args.get(0) instanceof Float) {
                    return Math.abs(toDouble(args.get(0)));
                }
                long la = (args.get(0) instanceof Number) ? ((Number) args.get(0)).longValue() : (long) toDouble(args.get(0));
                return Math.abs(la);
            }
            if ("round".equalsIgnoreCase(methodName) && args.size() == 1) {
                return Math.round(toDouble(args.get(0)));
            }
            if ("floor".equalsIgnoreCase(methodName) && args.size() == 1) {
                return Math.floor(toDouble(args.get(0)));
            }
            if ("ceil".equalsIgnoreCase(methodName) && args.size() == 1) {
                return Math.ceil(toDouble(args.get(0)));
            }
            if ("sqrt".equalsIgnoreCase(methodName) && args.size() == 1) {
                return Math.sqrt(toDouble(args.get(0)));
            }
            if ("pow".equalsIgnoreCase(methodName) && args.size() == 2) {
                return Math.pow(toDouble(args.get(0)), toDouble(args.get(1)));
            }
            if ("hypot".equalsIgnoreCase(methodName) && args.size() == 2) {
                return Math.hypot(toDouble(args.get(0)), toDouble(args.get(1)));
            }
            if ("random".equalsIgnoreCase(methodName) && args.isEmpty()) {
                return Math.random();
            }
        }
        if (target == System.class) {
            if ("currentTimeMillis".equalsIgnoreCase(methodName) && args.isEmpty()) {
                return System.currentTimeMillis();
            }
            if ("nanoTime".equalsIgnoreCase(methodName) && args.isEmpty()) {
                return System.nanoTime();
            }
        }
        if (target == MenuEntry.class) {
            if ("stripColorTags".equals(methodName) && args.size() == 1) {
                return MenuEntry.stripColorTags(args.get(0) != null ? safeToString(args.get(0)) : null);
            }
        }
        if (target instanceof String) {
            String s = (String) target;
            if ("length".equals(methodName) && args.isEmpty()) return s.length();
            if ("isEmpty".equals(methodName) && args.isEmpty()) return s.isEmpty();
            if ("toLowerCase".equals(methodName) && args.isEmpty()) return s.toLowerCase();
            if ("toUpperCase".equals(methodName) && args.isEmpty()) return s.toUpperCase();
            if ("trim".equals(methodName) && args.isEmpty()) return s.trim();
            if ("equals".equals(methodName) && args.size() == 1) return s.equals(safeToString(args.get(0)));
            if ("equalsIgnoreCase".equals(methodName) && args.size() == 1) return s.equalsIgnoreCase(safeToString(args.get(0)));
            if ("contains".equals(methodName) && args.size() == 1) return s.contains(safeToString(args.get(0)));
            if ("startsWith".equals(methodName) && args.size() == 1) return s.startsWith(safeToString(args.get(0)));
            if ("endsWith".equals(methodName) && args.size() == 1) return s.endsWith(safeToString(args.get(0)));
            if ("indexOf".equals(methodName) && args.size() == 1) return s.indexOf(safeToString(args.get(0)));
            if ("indexOf".equals(methodName) && args.size() == 2) return s.indexOf(safeToString(args.get(0)), (int) toDouble(args.get(1)));
            if ("lastIndexOf".equals(methodName) && args.size() == 1) return s.lastIndexOf(safeToString(args.get(0)));
            if ("substring".equals(methodName) && args.size() == 1) return s.substring((int) toDouble(args.get(0)));
            if ("substring".equals(methodName) && args.size() == 2) return s.substring((int) toDouble(args.get(0)), (int) toDouble(args.get(1)));
            if ("replace".equals(methodName) && args.size() == 2) return s.replace(safeToString(args.get(0)), safeToString(args.get(1)));
            if ("charAt".equals(methodName) && args.size() == 1) return String.valueOf(s.charAt((int) toDouble(args.get(0))));
            if ("split".equals(methodName) && args.size() == 1) return java.util.Arrays.asList(s.split(safeToString(args.get(0))));
        }
        if (target instanceof java.util.List<?>) {
            @SuppressWarnings("unchecked")
            java.util.List<Object> list = (java.util.List<Object>) target;
            if ("size".equals(methodName) && args.isEmpty()) return list.size();
            if ("isEmpty".equals(methodName) && args.isEmpty()) return list.isEmpty();
            if ("get".equals(methodName) && args.size() == 1) return list.get((int) toDouble(args.get(0)));
            if ("contains".equals(methodName) && args.size() == 1) return list.contains(args.get(0));
            if ("indexOf".equals(methodName) && args.size() == 1) return list.indexOf(args.get(0));
            if ("add".equals(methodName) && args.size() == 1) return list.add(args.get(0));
            if ("set".equals(methodName) && args.size() == 2) return list.set((int) toDouble(args.get(0)), args.get(1));
            if ("remove".equals(methodName) && args.size() == 1) {
                Object arg = args.get(0);
                return (arg instanceof Number) ? list.remove(((Number) arg).intValue()) : list.remove(arg);
            }
            if ("clear".equals(methodName) && args.isEmpty()) { list.clear(); return null; }
        } else if (target instanceof java.util.Collection<?>) {
            @SuppressWarnings("unchecked")
            java.util.Collection<Object> col = (java.util.Collection<Object>) target;
            if ("size".equals(methodName) && args.isEmpty()) return col.size();
            if ("isEmpty".equals(methodName) && args.isEmpty()) return col.isEmpty();
            if ("contains".equals(methodName) && args.size() == 1) return col.contains(args.get(0));
            if ("add".equals(methodName) && args.size() == 1) return col.add(args.get(0));
            if ("clear".equals(methodName) && args.isEmpty()) { col.clear(); return null; }
        } else if (target instanceof java.util.Map<?, ?>) {
            @SuppressWarnings("unchecked")
            java.util.Map<Object, Object> map = (java.util.Map<Object, Object>) target;
            if ("size".equals(methodName) && args.isEmpty()) return map.size();
            if ("isEmpty".equals(methodName) && args.isEmpty()) return map.isEmpty();
            if ("get".equals(methodName) && args.size() == 1) return map.get(args.get(0));
            if ("put".equals(methodName) && args.size() == 2) return map.put(args.get(0), args.get(1));
            if ("containsKey".equals(methodName) && args.size() == 1) return map.containsKey(args.get(0));
            if ("containsValue".equals(methodName) && args.size() == 1) return map.containsValue(args.get(0));
            if ("remove".equals(methodName) && args.size() == 1) return map.remove(args.get(0));
            if ("clear".equals(methodName) && args.isEmpty()) { map.clear(); return null; }
            if ("keySet".equals(methodName) && args.isEmpty()) return new ArrayList<>(map.keySet());
            if ("values".equals(methodName) && args.isEmpty()) return new ArrayList<>(map.values());
        } else if (target instanceof Number) {
            Number n = (Number) target;
            if ("intValue".equals(methodName) && args.isEmpty()) return n.intValue();
            if ("longValue".equals(methodName) && args.isEmpty()) return n.longValue();
            if ("doubleValue".equals(methodName) && args.isEmpty()) return n.doubleValue();
            if ("floatValue".equals(methodName) && args.isEmpty()) return n.floatValue();
            if ("byteValue".equals(methodName) && args.isEmpty()) return n.byteValue();
            if ("shortValue".equals(methodName) && args.isEmpty()) return n.shortValue();
            if ("toString".equals(methodName) && args.isEmpty()) return n.toString();
        } else if (target instanceof Boolean) {
            Boolean b = (Boolean) target;
            if ("booleanValue".equals(methodName) && args.isEmpty()) return b.booleanValue();
            if ("toString".equals(methodName) && args.isEmpty()) return b.toString();
        } else if (target instanceof StringBuilder) {
            StringBuilder sb = (StringBuilder) target;
            if ("append".equals(methodName) && args.size() == 1) {
                return sb.append(safeToString(args.get(0)));
            }
            if ("toString".equals(methodName) && args.isEmpty()) return sb.toString();
            if ("length".equals(methodName) && args.isEmpty()) return sb.length();
            if ("setLength".equals(methodName) && args.size() == 1) {
                sb.setLength((int) toDouble(args.get(0)));
                return null;
            }
        } else if (target instanceof PluginContext.GroundItemWrapper) {
            if ("getDistance".equals(methodName) && args.isEmpty()) {
                return ((PluginContext.GroundItemWrapper) target).getDistance();
            }
        } else if (target instanceof PluginContext) {
            PluginContext pc = (PluginContext) target;
            if ("isLoggedIn".equals(methodName) && args.isEmpty()) return pc.isLoggedIn();
            if ("getGroundItems".equals(methodName)) {
                if (args.isEmpty()) return pc.getGroundItems();
                if (args.size() == 1) return pc.getGroundItems((int) toDouble(args.get(0)));
            }
            if ("getGroundItemsSignature".equals(methodName) && args.size() == 1) {
                return pc.getGroundItemsSignature((int) toDouble(args.get(0)));
            }
            if ("createList".equals(methodName) && args.isEmpty()) return pc.createList();
            if ("createMap".equals(methodName) && args.isEmpty()) return pc.createMap();
            if ("sendClientMessage".equals(methodName) && args.size() == 1) {
                pc.sendClientMessage(safeToString(args.get(0)));
                return null;
            }
            if ("getPlayerX".equals(methodName) && args.isEmpty()) return pc.getPlayerX();
            if ("getPlayerY".equals(methodName) && args.isEmpty()) return pc.getPlayerY();
            if ("getPlane".equals(methodName) && args.isEmpty()) return pc.getPlane();
            if ("getPlayerAnim".equals(methodName) && args.isEmpty()) return pc.getPlayerAnim();
            if ("isBankOpen".equals(methodName) && args.isEmpty()) return pc.isBankOpen();
            if ("getInventoryCount".equals(methodName) && args.isEmpty()) return pc.getInventoryCount();
            if ("walkTo".equals(methodName) && args.size() == 2) {
                pc.walkTo((int) toDouble(args.get(0)), (int) toDouble(args.get(1)));
                return null;
            }
            if ("getSkillLevel".equals(methodName) && args.size() == 1) return pc.getSkillLevel((int) toDouble(args.get(0)));
            if ("getSkillMaxLevel".equals(methodName) && args.size() == 1) return pc.getSkillMaxLevel((int) toDouble(args.get(0)));
            if ("getSkillXp".equals(methodName) && args.size() == 1) return pc.getSkillXp((int) toDouble(args.get(0)));
            if ("getEnergy".equals(methodName) && args.isEmpty()) return pc.getEnergy();
            if ("getSpecialEnergy".equals(methodName) && args.isEmpty()) return pc.getSpecialEnergy();
            if ("getPlayerHp".equals(methodName) && args.isEmpty()) return pc.getPlayerHp();
            if ("getPlayerMaxHp".equals(methodName) && args.isEmpty()) return pc.getPlayerMaxHp();
            if ("getPlayerHpPercent".equals(methodName) && args.isEmpty()) return pc.getPlayerHpPercent();
            if ("isRunEnabled".equals(methodName) && args.isEmpty()) return pc.isRunEnabled();
            if ("setRunEnabled".equals(methodName) && args.size() == 1) return pc.setRunEnabled(isTruthy(args.get(0)));
            if ("toggleRun".equals(methodName) && args.isEmpty()) return pc.toggleRun();
            if ("isAnyPrayerActive".equals(methodName) && args.isEmpty()) return pc.isAnyPrayerActive();
            if ("isSpecialAttackActive".equals(methodName) && args.isEmpty()) return pc.isSpecialAttackActive();
            if ("toggleSpecialAttack".equals(methodName) && args.isEmpty()) return pc.toggleSpecialAttack();
            if ("setSpecialAttack".equals(methodName) && args.size() == 1) return pc.setSpecialAttack(isTruthy(args.get(0)));
            if ("setTab".equals(methodName) && args.size() == 1) {
                pc.setTab((int) toDouble(args.get(0)));
                return null;
            }
            if ("switchTab".equals(methodName) && args.size() == 1) {
                pc.switchTab((int) toDouble(args.get(0)));
                return null;
            }
        } else if (target instanceof MenuEntry) {
            MenuEntry me = (MenuEntry) target;
            if ("matches".equals(methodName) && args.size() == 2) {
                return me.matches(safeToString(args.get(0)), safeToString(args.get(1)));
            }
            if ("getAction".equals(methodName) && args.isEmpty()) return me.getAction();
            if ("getTarget".equals(methodName) && args.isEmpty()) return me.getTarget();
            if ("getRawText".equals(methodName) && args.isEmpty()) return me.getRawText();
            if ("setRawText".equals(methodName) && args.size() == 1) {
                me.setRawText(safeToString(args.get(0)));
                return null;
            }
        } else if (target instanceof PluginGraphics) {
            PluginGraphics pg = (PluginGraphics) target;
            if ("drawTileLabelBatches".equals(methodName) && args.size() == 3 && args.get(0) instanceof List<?>) {
                pg.drawTileLabelBatches((List<?>) args.get(0), (int) toDouble(args.get(1)), (int) toDouble(args.get(2)));
                return null;
            }
            if ("fillRect".equals(methodName) && args.size() == 6) {
                pg.fillRect((int) toDouble(args.get(0)), (int) toDouble(args.get(1)), (int) toDouble(args.get(2)),
                        (int) toDouble(args.get(3)), (int) toDouble(args.get(4)), (int) toDouble(args.get(5)));
                return null;
            }
            if ("drawRect".equals(methodName) && args.size() == 5) {
                pg.drawRect((int) toDouble(args.get(0)), (int) toDouble(args.get(1)), (int) toDouble(args.get(2)),
                        (int) toDouble(args.get(3)), (int) toDouble(args.get(4)));
                return null;
            }
            if ("drawCenteredString".equals(methodName)) {
                if (args.size() == 4) {
                    pg.drawCenteredString(safeToString(args.get(0)), (int) toDouble(args.get(1)), (int) toDouble(args.get(2)), (int) toDouble(args.get(3)));
                    return null;
                }
                if (args.size() == 5) {
                    pg.drawCenteredString(safeToString(args.get(0)), (int) toDouble(args.get(1)), (int) toDouble(args.get(2)), (int) toDouble(args.get(3)), (int) toDouble(args.get(4)));
                    return null;
                }
            }
            if ("drawString".equals(methodName) && args.size() == 5) {
                pg.drawString(safeToString(args.get(0)), (int) toDouble(args.get(1)), (int) toDouble(args.get(2)), (int) toDouble(args.get(3)), isTruthy(args.get(4)));
                return null;
            }
            if ("drawStringBold".equals(methodName) && args.size() == 5) {
                pg.drawStringBold(safeToString(args.get(0)), (int) toDouble(args.get(1)), (int) toDouble(args.get(2)), (int) toDouble(args.get(3)), isTruthy(args.get(4)));
                return null;
            }
            if ("getTextWidth".equals(methodName) && args.size() == 1) return pg.getTextWidth(safeToString(args.get(0)));
            if ("getTextWidthBold".equals(methodName) && args.size() == 1) return pg.getTextWidthBold(safeToString(args.get(0)));
            if ("worldToScreenList".equals(methodName) && args.size() == 3) {
                return pg.worldToScreenList((int) toDouble(args.get(0)), (int) toDouble(args.get(1)), (int) toDouble(args.get(2)));
            }
            if ("drawLootbeam".equals(methodName) && args.size() == 3) {
                pg.drawLootbeam((int) toDouble(args.get(0)), (int) toDouble(args.get(1)), (int) toDouble(args.get(2)));
                return null;
            }
            if ("getViewportWidth".equals(methodName) && args.isEmpty()) return pg.getViewportWidth();
            if ("getViewportHeight".equals(methodName) && args.isEmpty()) return pg.getViewportHeight();
            if ("drawCenteredStringShadow".equals(methodName) && args.size() == 4) {
                pg.drawCenteredStringShadow(safeToString(args.get(0)), (int) toDouble(args.get(1)), (int) toDouble(args.get(2)), (int) toDouble(args.get(3)));
                return null;
            }
            if ("drawPixel".equals(methodName) && args.size() == 3) {
                pg.drawPixel((int) toDouble(args.get(0)), (int) toDouble(args.get(1)), (int) toDouble(args.get(2)));
                return null;
            }
            if ("fillCircle".equals(methodName) && args.size() == 4) {
                pg.fillCircle((int) toDouble(args.get(0)), (int) toDouble(args.get(1)), (int) toDouble(args.get(2)), (int) toDouble(args.get(3)));
                return null;
            }
            if ("fillCircleClippedY".equals(methodName) && args.size() == 5) {
                pg.fillCircleClippedY((int) toDouble(args.get(0)), (int) toDouble(args.get(1)), (int) toDouble(args.get(2)), (int) toDouble(args.get(3)), (int) toDouble(args.get(4)));
                return null;
            }
            if ("drawCircle".equals(methodName) && args.size() == 4) {
                pg.drawCircle((int) toDouble(args.get(0)), (int) toDouble(args.get(1)), (int) toDouble(args.get(2)), (int) toDouble(args.get(3)));
                return null;
            }
            if ("drawMonoBitmap".equals(methodName) && args.size() == 5) {
                pg.drawMonoBitmap((int) toDouble(args.get(0)), (int) toDouble(args.get(1)), safeToString(args.get(2)), (int) toDouble(args.get(3)), isTruthy(args.get(4)));
                return null;
            }
            if ("drawBase64Sprite".equals(methodName) && args.size() == 4) {
                pg.drawBase64Sprite(safeToString(args.get(0)), safeToString(args.get(1)), (int) toDouble(args.get(2)), (int) toDouble(args.get(3)));
                return null;
            }
            if ("drawPanel".equals(methodName) && args.size() == 5) {
                pg.drawPanel((int) toDouble(args.get(0)), (int) toDouble(args.get(1)), (int) toDouble(args.get(2)), (int) toDouble(args.get(3)), safeToString(args.get(4)));
                return null;
            }
            if ("drawRightString".equals(methodName) && args.size() == 4) {
                pg.drawRightString(safeToString(args.get(0)), (int) toDouble(args.get(1)), (int) toDouble(args.get(2)), (int) toDouble(args.get(3)));
                return null;
            }
            if ("drawStringTruncated".equals(methodName) && args.size() == 6) {
                pg.drawStringTruncated(safeToString(args.get(0)), (int) toDouble(args.get(1)), (int) toDouble(args.get(2)), (int) toDouble(args.get(3)), (int) toDouble(args.get(4)), isTruthy(args.get(5)));
                return null;
            }
            if ("drawStringBoldTruncated".equals(methodName) && args.size() == 6) {
                pg.drawStringBoldTruncated(safeToString(args.get(0)), (int) toDouble(args.get(1)), (int) toDouble(args.get(2)), (int) toDouble(args.get(3)), (int) toDouble(args.get(4)), isTruthy(args.get(5)));
                return null;
            }
            if ("drawTileOverlay".equals(methodName) && args.size() == 4) {
                pg.drawTileOverlay((int) toDouble(args.get(0)), (int) toDouble(args.get(1)), (int) toDouble(args.get(2)), args.get(3) == null ? null : safeToString(args.get(3)));
                return null;
            }
            @SuppressWarnings("unchecked")
            boolean isPathCall = "drawPathOverlay".equals(methodName) && args.size() == 2 && (args.get(0) == null || args.get(0) instanceof List<?>);
            if (isPathCall) {
                pg.drawPathOverlay((List<int[]>) args.get(0), (int) toDouble(args.get(1)));
                return null;
            }
            if ("drawOverlayPanel".equals(methodName) && args.size() == 4 && (args.get(3) == null || args.get(3) instanceof List<?>)) {
                pg.drawOverlayPanel(safeToString(args.get(0)), (int) toDouble(args.get(1)), safeToString(args.get(2)), (List<?>) args.get(3));
                return null;
            }
            if ("drawMinimapDot".equals(methodName) && args.size() == 3) {
                pg.drawMinimapDot((int) toDouble(args.get(0)), (int) toDouble(args.get(1)), (int) toDouble(args.get(2)));
                return null;
            }
            if ("drawLine".equals(methodName) && args.size() == 5) {
                pg.drawLine((int) toDouble(args.get(0)), (int) toDouble(args.get(1)), (int) toDouble(args.get(2)), (int) toDouble(args.get(3)), (int) toDouble(args.get(4)));
                return null;
            }
            if ("drawWorldLine".equals(methodName) && args.size() == 6) {
                pg.drawWorldLine((int) toDouble(args.get(0)), (int) toDouble(args.get(1)), (int) toDouble(args.get(2)), (int) toDouble(args.get(3)), (int) toDouble(args.get(4)), (int) toDouble(args.get(5)));
                return null;
            }
            if ("drawItemSprite".equals(methodName)) {
                if (args.size() == 3) {
                    pg.drawItemSprite((int) toDouble(args.get(0)), (int) toDouble(args.get(1)), (int) toDouble(args.get(2)));
                    return null;
                }
                if (args.size() == 4) {
                    pg.drawItemSprite((int) toDouble(args.get(0)), (int) toDouble(args.get(1)), (int) toDouble(args.get(2)), (int) toDouble(args.get(3)));
                    return null;
                }
            }
            if ("drawNpcHull".equals(methodName) && args.size() == 2 && (args.get(0) == null || args.get(0) instanceof PluginContext.NpcWrapper)) {
                pg.drawNpcHull((PluginContext.NpcWrapper) args.get(0), (int) toDouble(args.get(1)));
                return null;
            }
            if ("drawObjectOutline".equals(methodName) && args.size() == 2 && (args.get(0) == null || args.get(0) instanceof PluginContext.SceneObjectWrapper)) {
                pg.drawObjectOutline((PluginContext.SceneObjectWrapper) args.get(0), (int) toDouble(args.get(1)));
                return null;
            }
            if ("registerOverlayButton".equals(methodName) && args.size() == 5) {
                pg.registerOverlayButton(safeToString(args.get(0)), (int) toDouble(args.get(1)), (int) toDouble(args.get(2)), (int) toDouble(args.get(3)), (int) toDouble(args.get(4)));
                return null;
            }
        }
        if (target instanceof PluginContext) {
            PluginContext pc = (PluginContext) target;
            if (args.isEmpty()) {
                if ("isLoggedIn".equals(methodName)) return pc.isLoggedIn();
                if ("getPlayerX".equals(methodName)) return pc.getPlayerX();
                if ("getPlayerY".equals(methodName)) return pc.getPlayerY();
                if ("getPlane".equals(methodName)) return pc.getPlane();
                if ("getPlayerAnim".equals(methodName)) return pc.getPlayerAnim();
                if ("getChatboxText".equals(methodName)) return pc.getChatboxText();
                if ("isPlayerIdle".equals(methodName)) return pc.isPlayerIdle();
                if ("isPlayerMoving".equals(methodName)) return pc.isPlayerMoving();
                if ("isPlayerInCombat".equals(methodName)) return pc.isPlayerInCombat();
                if ("getPlayerHp".equals(methodName)) return pc.getPlayerHp();
                if ("getPlayerMaxHp".equals(methodName)) return pc.getPlayerMaxHp();
                if ("getPlayerHpPercent".equals(methodName)) return pc.getPlayerHpPercent();
                if ("getEnergy".equals(methodName)) return pc.getEnergy();
                if ("getInventoryCount".equals(methodName)) return pc.getInventoryCount();
                if ("getEmptySlots".equals(methodName)) return pc.getEmptySlots();
                if ("isInventoryFull".equals(methodName)) return pc.isInventoryFull();
            } else if (args.size() == 1) {
                if ("getVarp".equals(methodName)) return pc.getVarp((int) toDouble(args.get(0)));
                if ("getSkillLevel".equals(methodName)) return pc.getSkillLevel((int) toDouble(args.get(0)));
                if ("getSkillXp".equals(methodName)) return pc.getSkillXp((int) toDouble(args.get(0)));
                if ("getInventoryItemCount".equals(methodName)) {
                    Object a0 = args.get(0);
                    return (a0 instanceof String) ? pc.getInventoryItemCount((String) a0) : pc.getInventoryItemCount((int) toDouble(a0));
                }
            } else if (args.size() == 2) {
                if ("distanceTo".equals(methodName)) return pc.distanceTo((int) toDouble(args.get(0)), (int) toDouble(args.get(1)));
                if ("isWalkBlocked".equals(methodName)) return pc.isWalkBlocked((int) toDouble(args.get(0)), (int) toDouble(args.get(1)));
                if ("isProjectileBlocked".equals(methodName)) return pc.isProjectileBlocked((int) toDouble(args.get(0)), (int) toDouble(args.get(1)));
                if ("emitEvent".equals(methodName)) {
                    pc.emitEvent(safeToString(args.get(0)), args.get(1));
                    return null;
                }
            } else if (args.size() == 4 && "hasProjectileLineOfSight".equals(methodName)) {
                return pc.hasProjectileLineOfSight((int) toDouble(args.get(0)), (int) toDouble(args.get(1)), (int) toDouble(args.get(2)), (int) toDouble(args.get(3)));
            }
        }
        boolean isStaticClass = target instanceof Class<?>;
        Class<?> clazz = isStaticClass ? (Class<?>) target : target.getClass();
        Object invokeTarget = isStaticClass ? null : target;

        String arityKey = clazz.getName() + "#" + methodName + "#" + args.size() + "#" + isStaticClass;
        Method cached = METHOD_BY_ARITY_CACHE.get(arityKey);
        if (cached != null) {
            try {
                Class<?>[] pTypes = cached.getParameterTypes();
                Object[] convertedArgs = new Object[args.size()];
                for (int i = 0; i < args.size(); i++) {
                    convertedArgs[i] = convertArg(args.get(i), pTypes[i]);
                }
                Object res = cached.invoke(invokeTarget, convertedArgs);
                return cached.getReturnType() == void.class ? null : DesktopHooks.boxReflectValue(res, cached.getReturnType());
            } catch (Throwable ignored) {
                // Fall through to full overload scan if another overload matches these arg types.
            }
        }

        List<Method> candidates = getCachedMethods(clazz, methodName);
        Throwable lastErr = null;
        // 1. Exact fixed-arity match
        for (int c = 0; c < candidates.size(); c++) {
            Method m = candidates.get(c);
            if (isStaticClass && !Modifier.isStatic(m.getModifiers())) continue;
            if (!m.isVarArgs() && m.getParameterTypes().length == args.size()) {
                try {
                    Class<?>[] pTypes = m.getParameterTypes();
                    Object[] convertedArgs = new Object[args.size()];
                    for (int i = 0; i < args.size(); i++) {
                        convertedArgs[i] = convertArg(args.get(i), pTypes[i]);
                    }
                    m.setAccessible(true);
                    Object res = m.invoke(invokeTarget, convertedArgs);
                    if (METHOD_BY_ARITY_CACHE.size() < MAX_ARITY_CACHE_SIZE) {
                        METHOD_BY_ARITY_CACHE.put(arityKey, m);
                    }
                    return m.getReturnType() == void.class ? null : DesktopHooks.boxReflectValue(res, m.getReturnType());
                } catch (Throwable t) {
                    lastErr = t;
                }
            }
        }

        // 2. Varargs match (e.g., depositAllExcept("Coins", "Bread"), named("Cow", "Calf"))
        for (int c = 0; c < candidates.size(); c++) {
            Method m = candidates.get(c);
            if (isStaticClass && !Modifier.isStatic(m.getModifiers())) continue;
            if (m.isVarArgs()) {
                Class<?>[] pTypes = m.getParameterTypes();
                int fixedCount = pTypes.length - 1;
                if (args.size() < fixedCount) continue;
                try {
                    Object[] convertedArgs = new Object[pTypes.length];
                    for (int i = 0; i < fixedCount; i++) {
                        convertedArgs[i] = convertArg(args.get(i), pTypes[i]);
                    }
                    Class<?> varCompType = pTypes[fixedCount].getComponentType();
                    int varCount = args.size() - fixedCount;
                    Object varArray;
                    if (varCount == 1 && args.get(fixedCount) instanceof List<?>) {
                        List<?> listArg = (List<?>) args.get(fixedCount);
                        varArray = java.lang.reflect.Array.newInstance(varCompType, listArg.size());
                        for (int i = 0; i < listArg.size(); i++) {
                            java.lang.reflect.Array.set(varArray, i, convertArg(listArg.get(i), varCompType));
                        }
                    } else if (varCount == 1 && args.get(fixedCount) != null && args.get(fixedCount).getClass().isArray()) {
                        Object rawArr = args.get(fixedCount);
                        int arrLen = java.lang.reflect.Array.getLength(rawArr);
                        varArray = java.lang.reflect.Array.newInstance(varCompType, arrLen);
                        for (int i = 0; i < arrLen; i++) {
                            java.lang.reflect.Array.set(varArray, i, convertArg(java.lang.reflect.Array.get(rawArr, i), varCompType));
                        }
                    } else {
                        varArray = java.lang.reflect.Array.newInstance(varCompType, varCount);
                        for (int i = 0; i < varCount; i++) {
                            java.lang.reflect.Array.set(varArray, i, convertArg(args.get(fixedCount + i), varCompType));
                        }
                    }
                    convertedArgs[fixedCount] = varArray;
                    m.setAccessible(true);
                    Object res = m.invoke(invokeTarget, convertedArgs);
                    return m.getReturnType() == void.class ? null : DesktopHooks.boxReflectValue(res, m.getReturnType());
                } catch (Throwable ignored) {
                }
            }
        }

        String exprHint = (lastEvalExpr != null && !lastEvalExpr.isEmpty()) ? " [" + lastEvalExpr + "|" + lastPhase + "]" : "";
        System.err.println("Method not found or error invoking: " + clazz.getSimpleName() + "." + methodName + " with " + args.size() + " args" + exprHint
                + (lastErr != null ? " (" + lastErr + (lastErr.getCause() != null ? " -> " + lastErr.getCause() : "") + ")" : ""));
        return null;
    }

    private static String safeToString(Object o) {
        if (o == null) return "null";
        o = DesktopHooks.boxReflectValue(o, null);
        if (o == null) return "null";
        try {
            return String.valueOf(o);
        } catch (Throwable t) {
            return "null";
        }
    }

    private static Object convertArg(Object arg, Class<?> targetType) {
        if (arg == null) {
            if (targetType == int.class) return 0;
            if (targetType == boolean.class) return false;
            if (targetType == double.class) return 0.0;
            if (targetType == float.class) return 0.0f;
            if (targetType == long.class) return 0L;
            return null;
        }
        if (targetType.isInstance(arg)) return arg;

        if (targetType.isEnum()) {
            String needle = safeToString(arg).trim();
            for (Object constant : targetType.getEnumConstants()) {
                if (((Enum<?>) constant).name().equalsIgnoreCase(needle)) {
                    return constant;
                }
            }
        }

        if (targetType == int.class || targetType == Integer.class) {
            return (arg instanceof Number) ? ((Number) arg).intValue() : Integer.parseInt(safeToString(arg));
        }
        if (targetType == boolean.class || targetType == Boolean.class) {
            return (arg instanceof Boolean) ? arg : Boolean.parseBoolean(safeToString(arg));
        }
        if (targetType == double.class || targetType == Double.class) {
            return (arg instanceof Number) ? ((Number) arg).doubleValue() : Double.parseDouble(safeToString(arg));
        }
        if (targetType == float.class || targetType == Float.class) {
            return (arg instanceof Number) ? ((Number) arg).floatValue() : Float.parseFloat(safeToString(arg));
        }
        if (targetType == long.class || targetType == Long.class) {
            return (arg instanceof Number) ? ((Number) arg).longValue() : Long.parseLong(safeToString(arg));
        }
        if (targetType == String.class) {
            return safeToString(arg);
        }
        return arg;
    }

    private static Object getProperty(Object target, String propertyName) {
        lastPhase = "prop:" + propertyName;
        if (target == null) return null;
        boolean isStaticClass = target instanceof Class<?>;
        Class<?> clazz = isStaticClass ? (Class<?>) target : target.getClass();
        Object fieldTarget = isStaticClass ? null : target;
        try {
            // First check public field
            java.lang.reflect.Field f = clazz.getField(propertyName);
            f.setAccessible(true);
            return DesktopHooks.boxReflectValue(f.get(fieldTarget), f.getType());
        } catch (Throwable ignored) {
        }
        // Try getter method getX() or isX()
        String cap = Character.toUpperCase(propertyName.charAt(0)) + propertyName.substring(1);
        try {
            Method m = clazz.getMethod("get" + cap);
            return DesktopHooks.boxReflectValue(m.invoke(fieldTarget), m.getReturnType());
        } catch (Throwable ignored) {
        }
        try {
            Method m = clazz.getMethod("is" + cap);
            return DesktopHooks.boxReflectValue(m.invoke(fieldTarget), m.getReturnType());
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static boolean safeEquals(Object a, Object b) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        if (a instanceof Number && b instanceof Number) {
            if (a instanceof Double || a instanceof Float || b instanceof Double || b instanceof Float) {
                return ((Number) a).doubleValue() == ((Number) b).doubleValue();
            }
            return ((Number) a).longValue() == ((Number) b).longValue();
        }
        if (a instanceof String && b instanceof String) {
            return ((String) a).equals((String) b);
        }
        if (a instanceof Boolean && b instanceof Boolean) {
            return ((Boolean) a).booleanValue() == ((Boolean) b).booleanValue();
        }
        try {
            return a.equals(b);
        } catch (Throwable t) {
            return false;
        }
    }

    private static boolean isTruthy(Object o) {
        if (o == null) return false;
        if (o instanceof Boolean) return (Boolean) o;
        if (o instanceof Number) return ((Number) o).doubleValue() != 0;
        if (o instanceof String) return !((String) o).isEmpty();
        return true;
    }

    private static boolean isIntegral(Object o) {
        return o instanceof Integer || o instanceof Long;
    }

    private static Number toIntegralResult(Object a, Object b, long value) {
        if (a instanceof Long || b instanceof Long || value > Integer.MAX_VALUE || value < Integer.MIN_VALUE) {
            return value;
        }
        return (int) value;
    }

    private static double toDouble(Object o) {
        if (o instanceof Number) return ((Number) o).doubleValue();
        if (o instanceof Boolean) return ((Boolean) o) ? 1 : 0;
        if (o != null) {
            try {
                return Double.parseDouble(safeToString(o));
            } catch (Exception ignored) {
            }
        }
        return 0;
    }

    // =========================================================================
    // Interpreted Wrapper Classes
    // =========================================================================

    public static class InterpretedPlugin extends ClientPlugin {
        private final ScriptMetadata metadata;
        private final Environment env;

        public InterpretedPlugin(ScriptMetadata metadata, Environment env) {
            this.metadata = metadata;
            this.env = env;
        }

        @Override
        public String getName() {
            return metadata.name;
        }

        @Override
        public String getDescription() {
            return metadata.description;
        }

        @Override
        public String getAuthor() {
            return metadata.author;
        }

        @Override
        public String getVersion() {
            return metadata.version;
        }

        @Override
        public String getMinApiVersion() {
            return metadata.minApiVersion;
        }

        @Override
        public boolean isEnabledByDefault() {
            return metadata.defaultEnabled;
        }

        @Override
        public List<PluginConfigItem> getConfigItems() {
            return metadata.configItems;
        }

        @Override
        public void onConfigChanged(String key, Object value) {
            env.setVariable(key, value);
            if (env.hasFunction("onConfigChanged")) {
                env.invoke("onConfigChanged", key, value);
            }
        }

        @Override
        public void onStart(PluginContext ctx) {
            super.onStart(ctx);
            env.setVariable("ctx", ctx);
            env.setVariable("script", this);
            if (env.hasFunction("onStart")) {
                env.invoke("onStart", ctx);
            }
        }

        @Override
        public void onStop() {
            if (env.hasFunction("onStop")) {
                env.invoke("onStop", ctx);
            }
        }

        @Override
        public void onGameTick() {
            if (env.hasFunction("onGameTick")) {
                env.invoke("onGameTick", ctx);
            }
        }

        @Override
        public void onPreMenuRender(List<MenuEntry> entries) {
            if (env.hasFunction("onPreMenuRender")) {
                env.invokeWithOptionalCtx("onPreMenuRender", ctx, entries);
            }
        }

        @Override
        public boolean onMenuAction(MenuEntry entry) {
            if (env.hasFunction("onMenuAction")) {
                Object res = env.invokeWithOptionalCtx("onMenuAction", ctx, entry);
                return res == null || isTruthy(res);
            }
            return true;
        }

        @Override
        public void onChatMessage(int type, String sender, String message) {
            if (env.hasFunction("onChatMessage")) {
                env.invokeWithOptionalCtx("onChatMessage", ctx, type, sender, message);
            }
        }

        @Override
        public void onXpGained(int skillId, int deltaXp) {
            if (env.hasFunction("onXpGained")) {
                env.invoke("onXpGained", ctx, skillId, deltaXp);
            }
        }

        @Override
        public void onSkillUpdate(int skillId, int experience, int level) {
            if (env.hasFunction("onSkillUpdate")) {
                env.invoke("onSkillUpdate", ctx, skillId, experience, level);
            }
        }

        @Override
        public void onVarpChanged(int varpId, int oldValue, int newValue) {
            if (env.hasFunction("onVarpChanged")) {
                env.invoke("onVarpChanged", ctx, varpId, oldValue, newValue);
            }
        }

        @Override
        public void onServerTick() {
            if (env.hasFunction("onServerTick")) {
                env.invoke("onServerTick", ctx);
            }
        }

        @Override
        public void onInventoryChanged(int slot, int oldId, int oldAmount, int newId, int newAmount) {
            if (env.hasFunction("onInventoryChanged")) {
                env.invoke("onInventoryChanged", ctx, slot, oldId, oldAmount, newId, newAmount);
            }
        }

        @Override
        public void onInterfaceOpened(int interfaceId) {
            if (env.hasFunction("onInterfaceOpened")) {
                env.invoke("onInterfaceOpened", ctx, interfaceId);
            }
        }

        @Override
        public void onInterfaceClosed(int interfaceId) {
            if (env.hasFunction("onInterfaceClosed")) {
                env.invoke("onInterfaceClosed", ctx, interfaceId);
            }
        }

        @Override
        public void onCustomEvent(String topic, Object payload) {
            if (env.hasFunction("onCustomEvent")) {
                env.invoke("onCustomEvent", ctx, topic, payload);
            }
        }

        @Override
        public void onNpcSpawned(PluginContext.NpcWrapper npc) {
            if (env.hasFunction("onNpcSpawned")) {
                env.invoke("onNpcSpawned", ctx, npc);
            }
        }

        @Override
        public void onNpcDespawned(int npcIndex, int npcId) {
            if (env.hasFunction("onNpcDespawned")) {
                env.invoke("onNpcDespawned", ctx, npcIndex, npcId);
            }
        }

        @Override
        public void onObjectSpawned(int objectId, int worldX, int worldY, int plane, int type) {
            if (env.hasFunction("onObjectSpawned")) {
                env.invoke("onObjectSpawned", ctx, objectId, worldX, worldY, plane, type);
            }
        }

        @Override
        public void onHitsplat(boolean isNpc, int entityIndex, int damage, int hitType, int currentHp, int maxHp) {
            if (env.hasFunction("onHitsplat")) {
                env.invoke("onHitsplat", ctx, isNpc, entityIndex, damage, hitType, currentHp, maxHp);
            }
        }

        @Override
        public void onProjectileMoved(int projectileId, int startWorldX, int startWorldY, int targetWorldX, int targetWorldY, int targetIndex) {
            if (env.hasFunction("onProjectileMoved")) {
                env.invoke("onProjectileMoved", ctx, projectileId, startWorldX, startWorldY, targetWorldX, targetWorldY, targetIndex);
            }
        }

        @Override
        public void onPlayerSpawned(PluginContext.PlayerWrapper player) {
            if (env.hasFunction("onPlayerSpawned")) {
                env.invoke("onPlayerSpawned", ctx, player);
            }
        }

        @Override
        public boolean onOverlayButtonClicked(String buttonId) {
            if (env.hasFunction("onOverlayButtonClicked")) {
                return isTruthy(env.invoke("onOverlayButtonClicked", ctx, buttonId));
            }
            return false;
        }

        @Override
        public void onObjectDespawned(int worldX, int worldY, int plane, int type) {
            if (env.hasFunction("onObjectDespawned")) {
                env.invoke("onObjectDespawned", ctx, worldX, worldY, plane, type);
            }
        }

        @Override
        public void onGroundItemDespawned(int itemId, int worldX, int worldY, int plane) {
            if (env.hasFunction("onGroundItemDespawned")) {
                env.invoke("onGroundItemDespawned", ctx, itemId, worldX, worldY, plane);
            }
        }

        @Override
        public void onPlayerDespawned(int playerIndex) {
            if (env.hasFunction("onPlayerDespawned")) {
                env.invoke("onPlayerDespawned", ctx, playerIndex);
            }
        }

        @Override
        public void onTabChanged(int oldTab, int newTab) {
            if (env.hasFunction("onTabChanged")) {
                env.invoke("onTabChanged", ctx, oldTab, newTab);
            }
        }

        @Override
        public void onOverheadText(boolean isNpc, int entityIndex, String text) {
            if (env.hasFunction("onOverheadText")) {
                env.invoke("onOverheadText", ctx, isNpc, entityIndex, text);
            }
        }

        @Override
        public void onEquipmentChanged(int slot, int oldId, int oldAmount, int newId, int newAmount) {
            if (env.hasFunction("onEquipmentChanged")) {
                env.invoke("onEquipmentChanged", ctx, slot, oldId, oldAmount, newId, newAmount);
            }
        }

        @Override
        public void onSoundEffect(int soundId, int type, int delay) {
            if (env.hasFunction("onSoundEffect")) {
                env.invoke("onSoundEffect", ctx, soundId, type, delay);
            }
        }

        @Override
        public void onKeyPressed(int keyCode) {
            if (env.hasFunction("onKeyPressed")) {
                env.invoke("onKeyPressed", ctx, keyCode);
            }
        }

        @Override
        public void onKeyReleased(int keyCode) {
            if (env.hasFunction("onKeyReleased")) {
                env.invoke("onKeyReleased", ctx, keyCode);
            }
        }

        @Override
        public void onRegionChanged(int regionX, int regionY) {
            if (env.hasFunction("onRegionChanged")) {
                env.invoke("onRegionChanged", ctx, regionX, regionY);
            }
        }

        @Override
        public void onAnimationChanged(int animId) {
            if (env.hasFunction("onAnimationChanged")) {
                env.invoke("onAnimationChanged", ctx, animId);
            }
        }

        @Override
        public void onGroundItemSpawned(PluginContext.GroundItemWrapper item) {
            if (env.hasFunction("onGroundItemSpawned")) {
                env.invokeWithOptionalCtx("onGroundItemSpawned", ctx, item);
            }
        }

        @Override
        public void onLogin() {
            if (env.hasFunction("onLogin")) {
                env.invoke("onLogin", ctx);
            }
        }

        @Override
        public void onDisconnect() {
            if (env.hasFunction("onDisconnect")) {
                env.invoke("onDisconnect", ctx);
            }
        }

        @Override
        public void onLogout() {
            if (env.hasFunction("onLogout")) {
                env.invoke("onLogout", ctx);
            }
        }

        @Override
        public void onPlayerDeath() {
            if (env.hasFunction("onPlayerDeath")) {
                env.invoke("onPlayerDeath", ctx);
            }
        }

        @Override
        public void onRenderOverlay(PluginGraphics g) {
            if (env.hasFunction("onRenderOverlay")) {
                env.invoke("onRenderOverlay", ctx, g);
            }
        }

        @Override
        public void onRenderMinimap(PluginGraphics g) {
            if (env.hasFunction("onRenderMinimap")) {
                env.invoke("onRenderMinimap", ctx, g);
            }
        }

        @Override
        public boolean onMinimapClick(int localX, int localY) {
            if (env.hasFunction("onMinimapClick")) {
                Object res = env.invoke("onMinimapClick", ctx, localX, localY);
                return Boolean.TRUE.equals(res);
            }
            return false;
        }

        @Override
        public void onRenderMinimapBezel(PluginGraphics g) {
            if (env.hasFunction("onRenderMinimapBezel")) {
                env.invoke("onRenderMinimapBezel", ctx, g);
            }
        }

        @Override
        public boolean onMinimapBezelClick(int bezelX, int bezelY) {
            if (env.hasFunction("onMinimapBezelClick")) {
                Object res = env.invoke("onMinimapBezelClick", ctx, bezelX, bezelY);
                return Boolean.TRUE.equals(res);
            }
            return false;
        }

        @Override
        public void onRenderChatArea(PluginGraphics g) {
            if (env.hasFunction("onRenderChatArea")) {
                env.invoke("onRenderChatArea", ctx, g);
            }
        }

        @Override
        public void onRenderTabArea(PluginGraphics g, int tabId) {
            if (env.hasFunction("onRenderTabArea")) {
                env.invoke("onRenderTabArea", ctx, g, tabId);
            }
        }

        @Override
        public boolean onCommand(String command, String[] args) {
            if (env.hasFunction("onCommand")) {
                FunctionDef fn = env.functions.get("onCommand");
                Object res;
                if (fn != null && fn.params.size() >= 3) {
                    res = fn.execute(env, new Object[] { ctx, command, args != null ? args : new String[0] });
                } else {
                    String joined = (args != null && args.length > 0) ? String.join(" ", args) : "";
                    res = env.invoke("onCommand", command, joined);
                }
                return Boolean.TRUE.equals(res);
            }
            return false;
        }
    }

    public static class InterpretedScript extends ClientScript {
        private final ScriptMetadata metadata;
        private final Environment env;

        public InterpretedScript(ScriptMetadata metadata, Environment env) {
            this.metadata = metadata;
            this.env = env;
        }

        @Override
        public String getName() {
            return metadata.name;
        }

        @Override
        public String getDescription() {
            return metadata.description;
        }

        @Override
        public String getAuthor() {
            return metadata.author;
        }

        @Override
        public String getVersion() {
            return metadata.version;
        }

        @Override
        public String getMinApiVersion() {
            return metadata.minApiVersion;
        }

        @Override
        public List<String> getCommandNames() {
            return metadata.commands;
        }

        @Override
        public List<PluginConfigItem> getConfigItems() {
            return metadata.configItems;
        }

        @Override
        public void onConfigChanged(String key, Object value) {
            env.setVariable(key, value);
            if (env.hasFunction("onConfigChanged")) {
                env.invoke("onConfigChanged", key, value);
            }
        }

        @Override
        public void onStart(PluginContext ctx) {
            super.onStart(ctx);
            env.setVariable("ctx", ctx);
            env.setVariable("script", this);
            if (env.hasFunction("onStart")) {
                env.invoke("onStart", ctx);
            }
        }

        @Override
        public int loop() {
            if (env.hasFunction("loop")) {
                Object res = env.invoke("loop", ctx);
                if (res instanceof Number) {
                    return ((Number) res).intValue();
                }
                return 600;
            }
            return -1;
        }

        @Override
        public void onStop() {
            if (env.hasFunction("onStop")) {
                env.invoke("onStop", ctx);
            }
        }

        @Override
        public void onChatMessage(int type, String sender, String message) {
            if (env.hasFunction("onChatMessage")) {
                env.invoke("onChatMessage", ctx, type, sender, message);
            }
        }

        @Override
        public void onXpGained(int skillId, int deltaXp) {
            if (env.hasFunction("onXpGained")) {
                env.invoke("onXpGained", ctx, skillId, deltaXp);
            }
        }

        @Override
        public void onSkillUpdate(int skillId, int experience, int level) {
            if (env.hasFunction("onSkillUpdate")) {
                env.invoke("onSkillUpdate", ctx, skillId, experience, level);
            }
        }

        @Override
        public void onVarpChanged(int varpId, int oldValue, int newValue) {
            if (env.hasFunction("onVarpChanged")) {
                env.invoke("onVarpChanged", ctx, varpId, oldValue, newValue);
            }
        }

        @Override
        public void onServerTick() {
            if (env.hasFunction("onServerTick")) {
                env.invoke("onServerTick", ctx);
            }
        }

        @Override
        public void onInventoryChanged(int slot, int oldId, int oldAmount, int newId, int newAmount) {
            if (env.hasFunction("onInventoryChanged")) {
                env.invoke("onInventoryChanged", ctx, slot, oldId, oldAmount, newId, newAmount);
            }
        }

        @Override
        public void onInterfaceOpened(int interfaceId) {
            if (env.hasFunction("onInterfaceOpened")) {
                env.invoke("onInterfaceOpened", ctx, interfaceId);
            }
        }

        @Override
        public void onInterfaceClosed(int interfaceId) {
            if (env.hasFunction("onInterfaceClosed")) {
                env.invoke("onInterfaceClosed", ctx, interfaceId);
            }
        }

        @Override
        public void onCustomEvent(String topic, Object payload) {
            if (env.hasFunction("onCustomEvent")) {
                env.invoke("onCustomEvent", ctx, topic, payload);
            }
        }

        @Override
        public void onNpcSpawned(PluginContext.NpcWrapper npc) {
            if (env.hasFunction("onNpcSpawned")) {
                env.invoke("onNpcSpawned", ctx, npc);
            }
        }

        @Override
        public void onNpcDespawned(int npcIndex, int npcId) {
            if (env.hasFunction("onNpcDespawned")) {
                env.invoke("onNpcDespawned", ctx, npcIndex, npcId);
            }
        }

        @Override
        public void onObjectSpawned(int objectId, int worldX, int worldY, int plane, int type) {
            if (env.hasFunction("onObjectSpawned")) {
                env.invoke("onObjectSpawned", ctx, objectId, worldX, worldY, plane, type);
            }
        }

        @Override
        public void onHitsplat(boolean isNpc, int entityIndex, int damage, int hitType, int currentHp, int maxHp) {
            if (env.hasFunction("onHitsplat")) {
                env.invoke("onHitsplat", ctx, isNpc, entityIndex, damage, hitType, currentHp, maxHp);
            }
        }

        @Override
        public void onProjectileMoved(int projectileId, int startWorldX, int startWorldY, int targetWorldX, int targetWorldY, int targetIndex) {
            if (env.hasFunction("onProjectileMoved")) {
                env.invoke("onProjectileMoved", ctx, projectileId, startWorldX, startWorldY, targetWorldX, targetWorldY, targetIndex);
            }
        }

        @Override
        public void onPlayerSpawned(PluginContext.PlayerWrapper player) {
            if (env.hasFunction("onPlayerSpawned")) {
                env.invoke("onPlayerSpawned", ctx, player);
            }
        }

        @Override
        public boolean onOverlayButtonClicked(String buttonId) {
            if (env.hasFunction("onOverlayButtonClicked")) {
                return isTruthy(env.invoke("onOverlayButtonClicked", ctx, buttonId));
            }
            return false;
        }

        @Override
        public void onObjectDespawned(int worldX, int worldY, int plane, int type) {
            if (env.hasFunction("onObjectDespawned")) {
                env.invoke("onObjectDespawned", ctx, worldX, worldY, plane, type);
            }
        }

        @Override
        public void onGroundItemDespawned(int itemId, int worldX, int worldY, int plane) {
            if (env.hasFunction("onGroundItemDespawned")) {
                env.invoke("onGroundItemDespawned", ctx, itemId, worldX, worldY, plane);
            }
        }

        @Override
        public void onPlayerDespawned(int playerIndex) {
            if (env.hasFunction("onPlayerDespawned")) {
                env.invoke("onPlayerDespawned", ctx, playerIndex);
            }
        }

        @Override
        public void onTabChanged(int oldTab, int newTab) {
            if (env.hasFunction("onTabChanged")) {
                env.invoke("onTabChanged", ctx, oldTab, newTab);
            }
        }

        @Override
        public void onOverheadText(boolean isNpc, int entityIndex, String text) {
            if (env.hasFunction("onOverheadText")) {
                env.invoke("onOverheadText", ctx, isNpc, entityIndex, text);
            }
        }

        @Override
        public void onEquipmentChanged(int slot, int oldId, int oldAmount, int newId, int newAmount) {
            if (env.hasFunction("onEquipmentChanged")) {
                env.invoke("onEquipmentChanged", ctx, slot, oldId, oldAmount, newId, newAmount);
            }
        }

        @Override
        public void onSoundEffect(int soundId, int type, int delay) {
            if (env.hasFunction("onSoundEffect")) {
                env.invoke("onSoundEffect", ctx, soundId, type, delay);
            }
        }

        @Override
        public void onKeyPressed(int keyCode) {
            if (env.hasFunction("onKeyPressed")) {
                env.invoke("onKeyPressed", ctx, keyCode);
            }
        }

        @Override
        public void onKeyReleased(int keyCode) {
            if (env.hasFunction("onKeyReleased")) {
                env.invoke("onKeyReleased", ctx, keyCode);
            }
        }

        @Override
        public void onRegionChanged(int regionX, int regionY) {
            if (env.hasFunction("onRegionChanged")) {
                env.invoke("onRegionChanged", ctx, regionX, regionY);
            }
        }

        @Override
        public void onAnimationChanged(int animId) {
            if (env.hasFunction("onAnimationChanged")) {
                env.invoke("onAnimationChanged", ctx, animId);
            }
        }

        @Override
        public void onGroundItemSpawned(PluginContext.GroundItemWrapper item) {
            if (env.hasFunction("onGroundItemSpawned")) {
                env.invokeWithOptionalCtx("onGroundItemSpawned", ctx, item);
            }
        }

        @Override
        public void onLogin() {
            if (env.hasFunction("onLogin")) {
                env.invoke("onLogin", ctx);
            }
        }

        @Override
        public void onDisconnect() {
            if (env.hasFunction("onDisconnect")) {
                env.invoke("onDisconnect", ctx);
            }
        }

        @Override
        public void onPlayerDeath() {
            if (env.hasFunction("onPlayerDeath")) {
                env.invoke("onPlayerDeath", ctx);
            }
        }

        @Override
        public void onRenderOverlay(PluginGraphics g) {
            if (env.hasFunction("onRenderOverlay")) {
                env.invoke("onRenderOverlay", ctx, g);
            }
        }
    }

    /**
     * Lightweight static validator for script/plugin source files.
     * Checks calls on {@code ctx.} and {@code g.} against known {@link PluginContext}
     * and {@link PluginGraphics} methods, returning line-numbered warnings.
     */
    public static List<String> validateApiCalls(String source) {
        List<String> warnings = new ArrayList<>();
        if (source == null || source.isEmpty()) return warnings;
        Set<String> ctxMethods = collectMethodNames(PluginContext.class);
        Set<String> gfxMethods = collectMethodNames(PluginGraphics.class);
        String[] lines = source.split("\\r?\\n");
        boolean inBlockComment = false;
        for (int li = 0; li < lines.length; li++) {
            String line = lines[li];
            int len = line.length();
            boolean inStr = false;
            for (int i = 0; i < len; i++) {
                char c = line.charAt(i);
                if (inBlockComment) {
                    if (c == '*' && i + 1 < len && line.charAt(i + 1) == '/') {
                        inBlockComment = false;
                        i++;
                    }
                    continue;
                }
                if (inStr) {
                    if (c == '\\') { i++; continue; }
                    if (c == '"') inStr = false;
                    continue;
                }
                if (c == '"') { inStr = true; continue; }
                if (c == '/' && i + 1 < len && line.charAt(i + 1) == '/') break;
                if (c == '/' && i + 1 < len && line.charAt(i + 1) == '*') { inBlockComment = true; i++; continue; }
                if (c == '.' && i >= 1) {
                    String receiver = null;
                    if (i >= 3 && line.startsWith("ctx", i - 3) && (i == 3 || !isIdentChar(line.charAt(i - 4)))) {
                        receiver = "ctx";
                    } else if (i >= 1 && line.charAt(i - 1) == 'g' && (i == 1 || !isIdentChar(line.charAt(i - 2)))) {
                        receiver = "g";
                    }
                    if (receiver != null) {
                        int j = i + 1;
                        while (j < len && isIdentChar(line.charAt(j))) j++;
                        if (j > i + 1) {
                            String name = line.substring(i + 1, j);
                            int k = j;
                            while (k < len && Character.isWhitespace(line.charAt(k))) k++;
                            if (k < len && line.charAt(k) == '(') {
                                Set<String> known = "ctx".equals(receiver) ? ctxMethods : gfxMethods;
                                if (!known.isEmpty() && !known.contains(name)) {
                                    warnings.add("Line " + (li + 1) + ": unknown method " + receiver + "." + name + "(...)");
                                }
                            }
                        }
                    }
                }
            }
        }
        return warnings;
    }

    private static boolean isIdentChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    private static Set<String> collectMethodNames(Class<?> clazz) {
        Set<String> names = new HashSet<>();
        try {
            for (Method m : clazz.getMethods()) {
                names.add(m.getName());
            }
        } catch (Throwable ignored) {}
        return names;
    }
}
