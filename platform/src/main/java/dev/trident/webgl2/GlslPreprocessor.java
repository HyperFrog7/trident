package dev.trident.webgl2;

import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.util.ShaderCompileException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.ShaderDefines;

public final class GlslPreprocessor {
    @FunctionalInterface
    public interface IncludeResolver {
        String resolve(String includeName) throws ShaderCompileException;
    }

    private static final int MAX_INCLUDE_DEPTH = 48;
    private static final String PRES = """
        #version 300 es
        precision highp float;
        precision highp int;
        precision highp sampler2D;
        precision highp sampler3D;
        precision highp samplerCube;
        precision highp sampler2DShadow;
        precision highp samplerCubeShadow;
        precision highp sampler2DArray;
        precision highp sampler2DArrayShadow;
        precision highp isampler2D;
        precision highp isampler3D;
        precision highp isamplerCube;
        precision highp isampler2DArray;
        precision highp usampler2D;
        precision highp usampler3D;
        precision highp usamplerCube;
        precision highp usampler2DArray;
        """;

    private final Map<String, String> macros = new HashMap<>();
    private final IncludeResolver includeResolver;
    private final StringBuilder body = new StringBuilder();
    private final ShaderType type;
    private int includeDepth;

    private GlslPreprocessor(final ShaderType type, final Map<String, String> defines, final IncludeResolver includeResolver) {
        this.type = type;
        this.includeResolver = includeResolver;
        macros.put("gl_BaseInstance", "0");
        macros.put("gl_BaseVertex", "0");
        if (defines != null) {
            macros.putAll(defines);
        }
    }

    public static String process(final String source, final ShaderType type, final ShaderDefines defines,
        final IncludeResolver includeResolver) throws ShaderCompileException {
        Map<String, String> values = new HashMap<>();
        if (defines != null) {
            values.putAll(defines.values());
            for (String flag : defines.flags()) {
                values.put(flag, "");
            }
        }
        return process(source, type, values, includeResolver);
    }

    public static String process(final String source, final ShaderType type, final Map<String, String> defines,
        final IncludeResolver includeResolver) throws ShaderCompileException {
        GlslPreprocessor processor = new GlslPreprocessor(type, defines, includeResolver);
        processor.processSource(source, null);
        String rewritten = GlslEsRewriter.rewrite(processor.body.toString(), type);
        return PRES + rewritten;
    }

    private void processSource(final String source, final String includeName) throws ShaderCompileException {
        if (includeDepth++ > MAX_INCLUDE_DEPTH) {
            throw new ShaderCompileException("GLSL include depth exceeded at " + includeName);
        }
        String stripped = stripComments(source);
        List<Frame> stack = new ArrayList<>();
        int pos = 0;
        while (pos <= stripped.length()) {
            int end = stripped.indexOf('\n', pos);
            if (end < 0) {
                end = stripped.length();
            }
            String line = stripped.substring(pos, end);
            pos = end + 1;
            String trimmed = line.trim();
            boolean active = isActive(stack);
            if (trimmed.startsWith("#")) {
                String directive = trimmed.substring(1).trim();
                if (directive.startsWith("#")) {
                    continue;
                }
                int split = 0;
                while (split < directive.length() && !Character.isWhitespace(directive.charAt(split))) {
                    split++;
                }
                String keyword = directive.substring(0, split);
                String rest = directive.substring(split).trim();
                switch (keyword) {
                    case "if" -> {
                        boolean condition = active && evaluate(rest) != 0.0;
                        stack.add(new Frame(active, condition, condition));
                    }
                    case "ifdef" -> {
                        boolean condition = active && macros.containsKey(firstWord(rest));
                        stack.add(new Frame(active, condition, condition));
                    }
                    case "ifndef" -> {
                        boolean condition = active && !macros.containsKey(firstWord(rest));
                        stack.add(new Frame(active, condition, condition));
                    }
                    case "elif" -> {
                        if (stack.isEmpty()) {
                            throw new ShaderCompileException("Unexpected #elif in " + describe());
                        }
                        Frame frame = stack.get(stack.size() - 1);
                        if (frame.parentActive && !frame.taken) {
                            boolean condition = evaluate(rest) != 0.0;
                            frame.active = condition;
                            frame.taken = condition;
                        } else {
                            frame.active = false;
                        }
                    }
                    case "else" -> {
                        if (stack.isEmpty()) {
                            throw new ShaderCompileException("Unexpected #else in " + describe());
                        }
                        Frame frame = stack.get(stack.size() - 1);
                        frame.active = frame.parentActive && !frame.taken;
                        frame.taken = true;
                    }
                    case "endif" -> {
                        if (stack.isEmpty()) {
                            throw new ShaderCompileException("Unexpected #endif in " + describe());
                        }
                        stack.remove(stack.size() - 1);
                    }
                    case "define" -> {
                        if (active) {
                            String name = firstWord(rest);
                            if (!name.isEmpty()) {
                                String value = rest.substring(name.length()).trim();
                                if (!name.contains("(")) {
                                    macros.put(name, value);
                                }
                            }
                        }
                    }
                    case "undef" -> {
                        if (active) {
                            macros.remove(firstWord(rest));
                        }
                    }
                    case "include" -> {
                        if (active) {
                            String target = includeTarget(rest);
                            String included = includeResolver.resolve(target);
                            if (included == null) {
                                throw new ShaderCompileException("Missing GLSL include '" + target + "' in " + describe());
                            }
                            processSource(included, target);
                        }
                    }
                    case "version", "extension", "pragma", "line" -> {
                    }
                    default -> {
                        if (active) {
                            throw new ShaderCompileException("Unsupported GLSL directive '#" + keyword + "' in " + describe());
                        }
                    }
                }
            } else if (active) {
                body.append(rewriteLine(line)).append('\n');
            }
            if (end == stripped.length()) {
                break;
            }
        }
        if (!stack.isEmpty()) {
            throw new ShaderCompileException("Unterminated preprocessor conditional in " + describe());
        }
        includeDepth--;
    }

    private String describe() {
        return type.getName() + " shader";
    }

    private static boolean isActive(final List<Frame> stack) {
        if (stack.isEmpty()) {
            return true;
        }
        return stack.get(stack.size() - 1).active;
    }

    private static String firstWord(final String text) {
        int i = 0;
        while (i < text.length() && !Character.isWhitespace(text.charAt(i))) {
            i++;
        }
        return text.substring(0, i);
    }

    private static String includeTarget(final String rest) {
        String value = rest.trim();
        if (value.length() >= 2) {
            char first = value.charAt(0);
            char last = value.charAt(value.length() - 1);
            if ((first == '<' && last == '>') || (first == '"' && last == '"')) {
                return value.substring(1, value.length() - 1);
            }
        }
        return value;
    }

    private static final java.util.regex.Pattern LOCATION_LAYOUT = java.util.regex.Pattern.compile(
        "^\\s*layout\\s*\\(\\s*location\\s*=\\s*\\d+\\s*\\)\\s*");
    private static final java.util.regex.Pattern INTERFACE_DIRECTION = java.util.regex.Pattern.compile(
        "^(?:(?:flat|smooth|noperspective|centroid|sample|invariant|precise)\\s+)*(in|out)\\b.*");

    private String expandMacros(final String line) {
        if (macros.isEmpty()) {
            return line;
        }
        StringBuilder expanded = new StringBuilder(line.length());
        int i = 0;
        while (i < line.length()) {
            char c = line.charAt(i);
            if (Character.isLetter(c) || c == '_') {
                int start = i++;
                while (i < line.length()) {
                    char next = line.charAt(i);
                    if (!Character.isLetterOrDigit(next) && next != '_') {
                        break;
                    }
                    i++;
                }
                String name = line.substring(start, i);
                String value = macros.get(name);
                if (value != null) {
                    expanded.append(expandMacroValue(name, value, new java.util.HashSet<>()));
                } else {
                    expanded.append(name);
                }
            } else {
                expanded.append(c);
                i++;
            }
        }
        return expanded.toString();
    }

    private String expandMacroValue(final String name, final String value, final java.util.Set<String> active) {
        if (!active.add(name)) {
            return "";
        }
        StringBuilder result = new StringBuilder(value.length());
        int i = 0;
        while (i < value.length()) {
            char c = value.charAt(i);
            if (Character.isLetter(c) || c == '_') {
                int start = i++;
                while (i < value.length()) {
                    char next = value.charAt(i);
                    if (!Character.isLetterOrDigit(next) && next != '_') {
                        break;
                    }
                    i++;
                }
                String token = value.substring(start, i);
                String nested = macros.get(token);
                if (nested != null) {
                    result.append(expandMacroValue(token, nested, active));
                } else {
                    result.append(token);
                }
            } else {
                result.append(c);
                i++;
            }
        }
        active.remove(name);
        return result.toString();
    }

    private String rewriteLine(final String line) {
        String rewritten = expandMacros(line);
        if (rewritten.indexOf("gl_VertexIndex") >= 0) {
            rewritten = rewritten.replace("gl_VertexIndex", "gl_VertexID");
        }
        if (rewritten.indexOf("gl_InstanceIndex") >= 0) {
            rewritten = rewritten.replace("gl_InstanceIndex", "gl_InstanceID");
        }
        java.util.regex.Matcher layout = LOCATION_LAYOUT.matcher(rewritten);
        if (layout.find()) {
            String remainder = rewritten.substring(layout.end());
            java.util.regex.Matcher direction = INTERFACE_DIRECTION.matcher(remainder);
            if (direction.matches()) {
                String dir = direction.group(1);
                boolean strip = (type == ShaderType.VERTEX && "out".equals(dir))
                    || (type == ShaderType.FRAGMENT && "in".equals(dir));
                if (strip) {
                    rewritten = remainder;
                }
            }
        }
        return rewritten;
    }

    private static String stripComments(final String source) {
        StringBuilder result = new StringBuilder(source.length());
        boolean block = false;
        boolean lineComment = false;
        char quote = 0;
        for (int i = 0; i < source.length(); i++) {
            char c = source.charAt(i);
            char next = i + 1 < source.length() ? source.charAt(i + 1) : 0;
            if (lineComment) {
                if (c == '\n') {
                    lineComment = false;
                    result.append('\n');
                } else {
                    result.append(' ');
                }
                continue;
            }
            if (block) {
                if (c == '*' && next == '/') {
                    result.append("  ");
                    i++;
                    block = false;
                } else if (c == '\n') {
                    result.append('\n');
                } else {
                    result.append(' ');
                }
                continue;
            }
            if (quote != 0) {
                result.append(c);
                if (c == quote) {
                    quote = 0;
                }
                continue;
            }
            if (c == '"' || c == '\'') {
                quote = c;
                result.append(c);
            } else if (c == '/' && next == '/') {
                lineComment = true;
                result.append("  ");
                i++;
            } else if (c == '/' && next == '*') {
                block = true;
                result.append("  ");
                i++;
            } else {
                result.append(c);
            }
        }
        return result.toString();
    }

    private static final class Frame {
        final boolean parentActive;
        boolean active;
        boolean taken;

        Frame(final boolean parentActive, final boolean active, final boolean taken) {
            this.parentActive = parentActive;
            this.active = active;
            this.taken = taken;
        }
    }

    private double evaluate(final String expression) throws ShaderCompileException {
        ExprParser parser = new ExprParser(expression, macros);
        double value = parser.parseOr();
        parser.skipSpace();
        if (!parser.atEnd()) {
            throw new ShaderCompileException("Unexpected token in GLSL preprocessor expression: " + expression);
        }
        return value;
    }

    private static final class ExprParser {
        private final String text;
        private final Map<String, String> macros;
        private int pos;

        ExprParser(final String text, final Map<String, String> macros) {
            this.text = text;
            this.macros = macros;
        }

        boolean atEnd() {
            return pos >= text.length();
        }

        void skipSpace() {
            while (pos < text.length() && Character.isWhitespace(text.charAt(pos))) {
                pos++;
            }
        }

        private boolean consume(final String token) {
            skipSpace();
            if (text.startsWith(token, pos)) {
                pos += token.length();
                return true;
            }
            return false;
        }

        double parseOr() throws ShaderCompileException {
            double value = parseAnd();
            while (consume("||")) {
                double right = parseAnd();
                value = (value != 0.0 || right != 0.0) ? 1.0 : 0.0;
            }
            return value;
        }

        double parseAnd() throws ShaderCompileException {
            double value = parseEquality();
            while (consume("&&")) {
                double right = parseEquality();
                value = (value != 0.0 && right != 0.0) ? 1.0 : 0.0;
            }
            return value;
        }

        double parseEquality() throws ShaderCompileException {
            double value = parseRelational();
            while (true) {
                if (consume("==")) {
                    value = value == parseRelational() ? 1.0 : 0.0;
                } else if (consume("!=")) {
                    value = value != parseRelational() ? 1.0 : 0.0;
                } else {
                    return value;
                }
            }
        }

        double parseRelational() throws ShaderCompileException {
            double value = parseAdditive();
            while (true) {
                if (consume("<=")) {
                    value = value <= parseAdditive() ? 1.0 : 0.0;
                } else if (consume(">=")) {
                    value = value >= parseAdditive() ? 1.0 : 0.0;
                } else if (consume("<")) {
                    value = value < parseAdditive() ? 1.0 : 0.0;
                } else if (consume(">")) {
                    value = value > parseAdditive() ? 1.0 : 0.0;
                } else {
                    return value;
                }
            }
        }

        double parseAdditive() throws ShaderCompileException {
            double value = parseMultiplicative();
            while (true) {
                if (consume("+")) {
                    value += parseMultiplicative();
                } else if (consume("-")) {
                    value -= parseMultiplicative();
                } else {
                    return value;
                }
            }
        }

        double parseMultiplicative() throws ShaderCompileException {
            double value = parseUnary();
            while (true) {
                if (consume("*")) {
                    value *= parseUnary();
                } else if (consume("/")) {
                    double divisor = parseUnary();
                    value = divisor == 0.0 ? 0.0 : value / divisor;
                } else {
                    return value;
                }
            }
        }

        double parseUnary() throws ShaderCompileException {
            if (consume("!")) {
                return parseUnary() == 0.0 ? 1.0 : 0.0;
            }
            if (consume("-")) {
                return -parseUnary();
            }
            if (consume("+")) {
                return parseUnary();
            }
            if (consume("(")) {
                double value = parseOr();
                if (!consume(")")) {
                    throw new ShaderCompileException("Expected ')' in GLSL preprocessor expression: " + text);
                }
                return value;
            }
            skipSpace();
            if (pos >= text.length()) {
                throw new ShaderCompileException("Unexpected end of GLSL preprocessor expression: " + text);
            }
            char c = text.charAt(pos);
            if (Character.isDigit(c) || c == '.') {
                int start = pos;
                while (pos < text.length() && (Character.isDigit(text.charAt(pos)) || text.charAt(pos) == '.'
                    || text.charAt(pos) == 'x' || text.charAt(pos) == 'X'
                    || (text.charAt(pos) >= 'a' && text.charAt(pos) <= 'f')
                    || (text.charAt(pos) >= 'A' && text.charAt(pos) <= 'F'))) {
                    pos++;
                }
                String token = text.substring(start, pos);
                try {
                    if (token.startsWith("0x") || token.startsWith("0X")) {
                        return Long.parseLong(token.substring(2), 16);
                    }
                    return Double.parseDouble(token);
                } catch (NumberFormatException ignored) {
                    return 0.0;
                }
            }
            if (Character.isLetter(c) || c == '_') {
                int start = pos;
                while (pos < text.length() && (Character.isLetterOrDigit(text.charAt(pos)) || text.charAt(pos) == '_')) {
                    pos++;
                }
                String name = text.substring(start, pos);
                if ("defined".equals(name)) {
                    boolean paren = consume("(");
                    skipSpace();
                    int nameStart = pos;
                    while (pos < text.length() && (Character.isLetterOrDigit(text.charAt(pos)) || text.charAt(pos) == '_')) {
                        pos++;
                    }
                    String target = text.substring(nameStart, pos);
                    if (paren && !consume(")")) {
                        throw new ShaderCompileException("Expected ')' after defined() in GLSL preprocessor expression: " + text);
                    }
                    return macros.containsKey(target) ? 1.0 : 0.0;
                }
                if (!macros.containsKey(name)) {
                    return 0.0;
                }
                String value = macros.get(name).trim();
                if (value.isEmpty()) {
                    return 1.0;
                }
                try {
                    if (value.startsWith("(") && value.endsWith(")")) {
                        value = value.substring(1, value.length() - 1).trim();
                    }
                    return Double.parseDouble(value);
                } catch (NumberFormatException ignored) {
                    return 1.0;
                }
            }
            throw new ShaderCompileException("Unexpected character '" + c + "' in GLSL preprocessor expression: " + text);
        }
    }
}
