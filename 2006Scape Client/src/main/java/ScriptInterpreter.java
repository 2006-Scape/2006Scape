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

    public static class ScriptMetadata {
        public String name = "Unnamed Script";
        public String author = "Anonymous";
        public String description = "";
        public String version = "1.0.0";
        public String minApiVersion = "1.0.0";
        public String type = "script"; // "plugin" or "script"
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
                } else if (comment.startsWith("@config")) {
                    // format: @config key|label|type|defaultValue
                    String[] parts = comment.substring(7).trim().split("\\|");
                    if (parts.length >= 4) {
                        String key = parts[0].trim();
                        String label = parts[1].trim();
                        String typeStr = parts[2].trim().toLowerCase();
                        String defStr = parts[3].trim();
                        if ("bool".equals(typeStr) || "boolean".equals(typeStr)) {
                            meta.configItems.add(new PluginConfigItem(key, label, "", Boolean.parseBoolean(defStr)));
                        } else if ("int".equals(typeStr) || "integer".equals(typeStr)) {
                            meta.configItems.add(new PluginConfigItem(key, label, "", Integer.parseInt(defStr), 0, 100));
                        } else {
                            meta.configItems.add(new PluginConfigItem(key, label, "", defStr));
                        }
                    }
                }
            } else if (!trimmed.isEmpty()) {
                // First non-comment line, stop header parsing
                break;
            }
        }
        return meta;
    }

    /**
     * Runtime execution environment holding functions, global variables, and evaluator.
     */
    public static class Environment {
        private final Map<String, Object> globals = new HashMap<>();
        private final Map<String, FunctionDef> functions = new HashMap<>();

        public Environment() {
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
    }

    public static class FunctionDef {
        final String name;
        final List<String> params;
        final String body;

        FunctionDef(String name, List<String> params, String body) {
            this.name = name;
            this.params = params;
            this.body = body;
        }

        public Object execute(Environment parentEnv, Object[] argValues) {
            Scope scope = new Scope(parentEnv.globals);
            for (int i = 0; i < params.size() && i < argValues.length; i++) {
                scope.setLocal(params.get(i), argValues[i]);
            }
            try {
                return executeBlock(body, scope, parentEnv);
            } catch (ReturnSignal r) {
                return r.value;
            } catch (Throwable t) {
                System.err.println("Script runtime error in function " + name + ": " + t.getMessage());
                t.printStackTrace();
                return null;
            }
        }
    }

    public static class Scope {
        private final Map<String, Object> globals;
        private final Map<String, Object> locals = new HashMap<>();
        private final boolean isGlobal;

        public Scope(Map<String, Object> globals) {
            this(globals, false);
        }

        public Scope(Map<String, Object> globals, boolean isGlobal) {
            this.globals = globals;
            this.isGlobal = isGlobal;
        }

        public void set(String name, Object value) {
            if (isGlobal) {
                globals.put(name, value);
            } else if (globals.containsKey(name) && !locals.containsKey(name)) {
                globals.put(name, value);
            } else {
                locals.put(name, value);
            }
        }

        public void setLocal(String name, Object value) {
            locals.put(name, value);
        }

        public Object get(String name) {
            if (locals.containsKey(name)) return locals.get(name);
            return globals.get(name);
        }

        public boolean contains(String name) {
            return locals.containsKey(name) || globals.containsKey(name);
        }
    }

    private static class ReturnSignal extends RuntimeException {
        final Object value;
        ReturnSignal(Object value) {
            this.value = value;
        }
    }

    /**
     * Parses source code into functions and initial statements, returning an Environment.
     */
    public static Environment compile(String source) {
        Environment env = new Environment();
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

    private static Object executeBlock(String block, Scope scope, Environment env) {
        int pos = 0;
        int len = block.length();

        while (pos < len) {
            // Skip whitespace
            while (pos < len && Character.isWhitespace(block.charAt(pos))) pos++;
            if (pos >= len) break;

            // Check control statements
            if (block.startsWith("if", pos) && !Character.isJavaIdentifierPart(block.charAt(pos + 2))) {
                int openParen = block.indexOf('(', pos);
                int closeParen = findMatchingParen(block, openParen);
                String condStr = block.substring(openParen + 1, closeParen);
                boolean cond = isTruthy(evalExpression(condStr, scope, env));

                int openBrace = block.indexOf('{', closeParen);
                int closeBrace = findMatchingBrace(block, openBrace);
                String thenBlock = block.substring(openBrace + 1, closeBrace);

                int nextPos = closeBrace + 1;
                while (nextPos < len && Character.isWhitespace(block.charAt(nextPos))) nextPos++;

                String elseBlock = null;
                if (nextPos + 4 <= len && block.startsWith("else", nextPos) && (nextPos + 4 == len || !Character.isJavaIdentifierPart(block.charAt(nextPos + 4)))) {
                    int elseBrace = block.indexOf('{', nextPos);
                    int elseClose = findMatchingBrace(block, elseBrace);
                    elseBlock = block.substring(elseBrace + 1, elseClose);
                    nextPos = elseClose + 1;
                }

                if (cond) {
                    executeBlock(thenBlock, scope, env);
                } else if (elseBlock != null) {
                    executeBlock(elseBlock, scope, env);
                }
                pos = nextPos;
                continue;
            }

            if (block.startsWith("return", pos) && (pos + 6 == len || !Character.isJavaIdentifierPart(block.charAt(pos + 6)))) {
                int semi = block.indexOf(';', pos);
                String retExpr = semi != -1 ? block.substring(pos + 6, semi).trim() : block.substring(pos + 6).trim();
                Object val = retExpr.isEmpty() ? null : evalExpression(retExpr, scope, env);
                throw new ReturnSignal(val);
            }

            // Normal statement ending with semicolon
            int semi = block.indexOf(';', pos);
            if (semi == -1) {
                semi = len;
            }
            String stmt = block.substring(pos, semi).trim();
            executeStatement(stmt, scope, env);
            pos = semi + 1;
        }

        return null;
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

    private static void executeStatement(String stmt, Scope scope, Environment env) {
        if (stmt == null || stmt.isEmpty()) return;

        // Check for variable declaration: var x = ..., int x = ..., String s = ...
        int eqIndex = stmt.indexOf('=');
        if (eqIndex != -1 && !stmt.startsWith("==") && (eqIndex == 0 || stmt.charAt(eqIndex - 1) != '!' && stmt.charAt(eqIndex - 1) != '<' && stmt.charAt(eqIndex - 1) != '>')) {
            String left = stmt.substring(0, eqIndex).trim();
            String right = stmt.substring(eqIndex + 1).trim();

            String varName = left;
            String[] parts = left.split("\\s+");
            if (parts.length > 1) {
                varName = parts[parts.length - 1];
            }

            Object val = evalExpression(right, scope, env);
            scope.set(varName, val);
            return;
        }

        // Increment / decrement: i++ or i--
        if (stmt.endsWith("++") || stmt.endsWith("--")) {
            boolean isInc = stmt.endsWith("++");
            String varName = stmt.substring(0, stmt.length() - 2).trim();
            Object cur = scope.get(varName);
            int num = (cur instanceof Number) ? ((Number) cur).intValue() : 0;
            scope.set(varName, isInc ? num + 1 : num - 1);
            return;
        }

        // Expression statement (e.g. method call)
        evalExpression(stmt, scope, env);
    }

    public static Object evalExpression(String expr, Scope scope, Environment env) {
        if (expr == null) return null;
        expr = expr.trim();
        if (expr.isEmpty()) return null;

        // Parentheses
        if (expr.startsWith("(") && expr.endsWith(")")) {
            int closeParen = findMatchingParen(expr, 0);
            if (closeParen == expr.length() - 1) {
                return evalExpression(expr.substring(1, expr.length() - 1), scope, env);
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
            return Objects.equals(a, b);
        }
        int neIdx = findTopLevelOp(expr, "!=");
        if (neIdx != -1) {
            Object a = evalExpression(expr.substring(0, neIdx), scope, env);
            Object b = evalExpression(expr.substring(neIdx + 2), scope, env);
            return !Objects.equals(a, b);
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
                return String.valueOf(a) + String.valueOf(b);
            }
            return toDouble(a) + toDouble(b);
        }
        int subIdx = findTopLevelOp(expr, "-");
        if (subIdx != -1 && subIdx > 0 && !isOperator(expr.charAt(subIdx - 1))) {
            double a = toDouble(evalExpression(expr.substring(0, subIdx), scope, env));
            double b = toDouble(evalExpression(expr.substring(subIdx + 1), scope, env));
            return a - b;
        }

        // Multiplication & Division: * and /
        int mulIdx = findTopLevelOp(expr, "*");
        if (mulIdx != -1) {
            double a = toDouble(evalExpression(expr.substring(0, mulIdx), scope, env));
            double b = toDouble(evalExpression(expr.substring(mulIdx + 1), scope, env));
            return a * b;
        }
        int divIdx = findTopLevelOp(expr, "/");
        if (divIdx != -1) {
            double a = toDouble(evalExpression(expr.substring(0, divIdx), scope, env));
            double b = toDouble(evalExpression(expr.substring(divIdx + 1), scope, env));
            return b != 0 ? a / b : 0;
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
                else if (depthParen == 0 && depthBrace == 0) {
                    if (s.startsWith(op, i)) {
                        return i;
                    }
                }
            }
        }
        return -1;
    }

    private static boolean isOperator(char c) {
        return c == '+' || c == '-' || c == '*' || c == '/' || c == '=' || c == '<' || c == '>' || c == '!' || c == '&' || c == '|';
    }

    private static int findMethodOpenParen(String s) {
        int depth = 0;
        for (int i = s.length() - 1; i >= 0; i--) {
            char c = s.charAt(i);
            if (c == ')') depth++;
            else if (c == '(') {
                depth--;
                if (depth == 0) return i;
            }
        }
        return -1;
    }

    private static List<Object> parseArguments(String argsStr, Scope scope, Environment env) {
        if (argsStr == null || argsStr.trim().isEmpty()) return Collections.emptyList();
        List<Object> list = new ArrayList<>();
        int depthParen = 0;
        int depthBrace = 0;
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
                else if (c == ',' && depthParen == 0 && depthBrace == 0) {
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
        if (target == null) return null;
        Class<?> clazz = target.getClass();

        // 1. Exact fixed-arity match
        for (Method m : clazz.getMethods()) {
            if (!m.isVarArgs() && m.getName().equalsIgnoreCase(methodName) && m.getParameterTypes().length == args.size()) {
                try {
                    Class<?>[] pTypes = m.getParameterTypes();
                    Object[] convertedArgs = new Object[args.size()];
                    for (int i = 0; i < args.size(); i++) {
                        convertedArgs[i] = convertArg(args.get(i), pTypes[i]);
                    }
                    m.setAccessible(true);
                    return m.invoke(target, convertedArgs);
                } catch (Throwable ignored) {
                }
            }
        }

        // 2. Varargs match (e.g., depositAllExcept("Coins", "Bread"), named("Cow", "Calf"))
        for (Method m : clazz.getMethods()) {
            if (m.isVarArgs() && m.getName().equalsIgnoreCase(methodName)) {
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
                    Object varArray = java.lang.reflect.Array.newInstance(varCompType, varCount);
                    for (int i = 0; i < varCount; i++) {
                        java.lang.reflect.Array.set(varArray, i, convertArg(args.get(fixedCount + i), varCompType));
                    }
                    convertedArgs[fixedCount] = varArray;
                    m.setAccessible(true);
                    return m.invoke(target, convertedArgs);
                } catch (Throwable ignored) {
                }
            }
        }

        System.err.println("Method not found or error invoking: " + clazz.getSimpleName() + "." + methodName + " with " + args.size() + " args");
        return null;
    }

    private static Object convertArg(Object arg, Class<?> targetType) {
        if (arg == null) return null;
        if (targetType.isInstance(arg)) return arg;

        if (targetType.isEnum()) {
            String needle = arg.toString().trim();
            for (Object constant : targetType.getEnumConstants()) {
                if (((Enum<?>) constant).name().equalsIgnoreCase(needle)) {
                    return constant;
                }
            }
        }

        if (targetType == int.class || targetType == Integer.class) {
            return (arg instanceof Number) ? ((Number) arg).intValue() : Integer.parseInt(arg.toString());
        }
        if (targetType == boolean.class || targetType == Boolean.class) {
            return (arg instanceof Boolean) ? arg : Boolean.parseBoolean(arg.toString());
        }
        if (targetType == double.class || targetType == Double.class) {
            return (arg instanceof Number) ? ((Number) arg).doubleValue() : Double.parseDouble(arg.toString());
        }
        if (targetType == float.class || targetType == Float.class) {
            return (arg instanceof Number) ? ((Number) arg).floatValue() : Float.parseFloat(arg.toString());
        }
        if (targetType == long.class || targetType == Long.class) {
            return (arg instanceof Number) ? ((Number) arg).longValue() : Long.parseLong(arg.toString());
        }
        if (targetType == String.class) {
            return arg.toString();
        }
        return arg;
    }

    private static Object getProperty(Object target, String propertyName) {
        if (target == null) return null;
        try {
            // First check public field
            java.lang.reflect.Field f = target.getClass().getField(propertyName);
            f.setAccessible(true);
            return f.get(target);
        } catch (Throwable ignored) {
        }
        // Try getter method getX() or isX()
        String cap = Character.toUpperCase(propertyName.charAt(0)) + propertyName.substring(1);
        try {
            Method m = target.getClass().getMethod("get" + cap);
            return m.invoke(target);
        } catch (Throwable ignored) {
        }
        try {
            Method m = target.getClass().getMethod("is" + cap);
            return m.invoke(target);
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static boolean isTruthy(Object o) {
        if (o == null) return false;
        if (o instanceof Boolean) return (Boolean) o;
        if (o instanceof Number) return ((Number) o).doubleValue() != 0;
        if (o instanceof String) return !((String) o).isEmpty();
        return true;
    }

    private static double toDouble(Object o) {
        if (o instanceof Number) return ((Number) o).doubleValue();
        if (o instanceof Boolean) return ((Boolean) o) ? 1 : 0;
        if (o != null) {
            try {
                return Double.parseDouble(o.toString());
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
        public List<PluginConfigItem> getConfigItems() {
            return metadata.configItems;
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
                env.invoke("onPreMenuRender", ctx, entries);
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
        public void onAnimationChanged(int animId) {
            if (env.hasFunction("onAnimationChanged")) {
                env.invoke("onAnimationChanged", ctx, animId);
            }
        }

        @Override
        public void onGroundItemSpawned(PluginContext.GroundItemWrapper item) {
            if (env.hasFunction("onGroundItemSpawned")) {
                env.invoke("onGroundItemSpawned", ctx, item);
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
        public List<PluginConfigItem> getConfigItems() {
            return metadata.configItems;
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
        public void onAnimationChanged(int animId) {
            if (env.hasFunction("onAnimationChanged")) {
                env.invoke("onAnimationChanged", ctx, animId);
            }
        }

        @Override
        public void onGroundItemSpawned(PluginContext.GroundItemWrapper item) {
            if (env.hasFunction("onGroundItemSpawned")) {
                env.invoke("onGroundItemSpawned", ctx, item);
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
}
