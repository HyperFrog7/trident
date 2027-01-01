package dev.trident.webgl2;

import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.util.ShaderCompileException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Rewrites preprocessed GLSL 330 shader text into the GLSL ES 3.00 dialect
 * WebGL2 accepts. The main dialect gap is implicit int-to-float promotion,
 * which desktop GLSL allows and ES 3.00 rejects, so expressions are typed and
 * casts are inserted where an integer meets a float. Buffer samplers and
 * subpass inputs are mapped to 2D textures because WebGL2 has neither.
 */
final class GlslEsRewriter {
    static final int BUFFER_SAMPLER_WIDTH = 1024;
    private static final String BUFFER_SAMPLER_MASK = Integer.toString(BUFFER_SAMPLER_WIDTH - 1);
    private static final String BUFFER_SAMPLER_SHIFT = Integer.toString(Integer.numberOfTrailingZeros(BUFFER_SAMPLER_WIDTH));

    private static final Set<String> QUALIFIERS = Set.of(
        "in", "out", "inout", "uniform", "buffer", "shared", "const", "flat", "smooth", "noperspective",
        "centroid", "sample", "invariant", "precise", "highp", "mediump", "lowp", "coherent", "volatile",
        "restrict", "readonly", "writeonly", "patch", "subroutine", "attribute", "varying");

    private static final Set<String> ASSIGN_OPS = Set.of(
        "=", "+=", "-=", "*=", "/=", "%=", "<<=", ">>=", "&=", "^=", "|=");

    private static final Map<String, GlslType> TYPE_NAMES = buildTypeNames();

    private static Map<String, GlslType> buildTypeNames() {
        Map<String, GlslType> types = new HashMap<>();
        types.put("void", GlslType.VOID);
        types.put("bool", GlslType.BOOL);
        types.put("int", GlslType.INT);
        types.put("uint", GlslType.UINT);
        types.put("float", GlslType.FLOAT);
        for (int i = 2; i <= 4; i++) {
            types.put("vec" + i, GlslType.vector(GlslType.Base.FLOAT, i));
            types.put("ivec" + i, GlslType.vector(GlslType.Base.INT, i));
            types.put("uvec" + i, GlslType.vector(GlslType.Base.UINT, i));
            types.put("bvec" + i, GlslType.vector(GlslType.Base.BOOL, i));
            types.put("mat" + i, GlslType.matrix(i, i));
        }
        for (int cols = 2; cols <= 4; cols++) {
            for (int rows = 2; rows <= 4; rows++) {
                if (cols != rows) {
                    types.put("mat" + cols + "x" + rows, GlslType.matrix(cols, rows));
                }
            }
        }
        String[] samplers = {
            "sampler2D", "sampler3D", "samplerCube", "sampler2DShadow", "samplerCubeShadow", "sampler2DArray",
            "sampler2DArrayShadow", "isampler2D", "isampler3D", "isamplerCube", "isampler2DArray", "usampler2D",
            "usampler3D", "usamplerCube", "usampler2DArray", "samplerBuffer", "isamplerBuffer", "usamplerBuffer",
            "subpassInput", "isubpassInput", "usubpassInput", "sampler2DMS", "isampler2DMS", "usampler2DMS"
        };
        for (String sampler : samplers) {
            types.put(sampler, samplerType(sampler));
        }
        return types;
    }

    private static GlslType samplerType(final String original) {
        boolean subpass = original.endsWith("subpassInput");
        boolean buffer = original.endsWith("samplerBuffer");
        String rewritten = original;
        if (original.equals("subpassInput")) {
            rewritten = "sampler2D";
        } else if (original.equals("isubpassInput")) {
            rewritten = "isampler2D";
        } else if (original.equals("usubpassInput")) {
            rewritten = "usampler2D";
        } else if (original.equals("samplerBuffer")) {
            rewritten = "sampler2D";
        } else if (original.equals("isamplerBuffer")) {
            rewritten = "isampler2D";
        } else if (original.equals("usamplerBuffer")) {
            rewritten = "usampler2D";
        }
        GlslType.Base base = original.startsWith("i") ? GlslType.Base.INT
            : original.startsWith("u") ? GlslType.Base.UINT : GlslType.Base.FLOAT;
        boolean shadow = original.contains("Shadow");
        return GlslType.sampler(base, rewritten, buffer, subpass, shadow);
    }

    private static final class ArraySuffix {
        final String text;
        final boolean array;

        ArraySuffix(final String text, final boolean array) {
            this.text = text;
            this.array = array;
        }
    }

    private static final class Expr {
        final GlslType type;
        final String text;

        Expr(final GlslType type, final String text) {
            this.type = type;
            this.text = text;
        }
    }

    private static final class Param {
        final String name;
        final GlslType type;

        Param(final String name, final GlslType type) {
            this.name = name;
            this.type = type;
        }
    }

    private static final class FuncSig {
        final String name;
        final GlslType returnType;
        final List<GlslType> params;

        FuncSig(final String name, final GlslType returnType, final List<GlslType> params) {
            this.name = name;
            this.returnType = returnType;
            this.params = params;
        }
    }

    private static final class OutputArray {
        final String name;
        final int location;
        final int count;

        OutputArray(final String name, final int location, final int count) {
            this.name = name;
            this.location = location;
            this.count = count;
        }
    }

    private final List<GlslToken> tokens;
    private final ShaderType shaderType;
    private final StringBuilder out = new StringBuilder();
    private final Map<String, GlslType> globals = new HashMap<>();
    private final Map<String, GlslType> structs = new HashMap<>();
    private final Map<String, List<FuncSig>> functions = new HashMap<>();
    private final Deque<Map<String, GlslType>> scopes = new ArrayDeque<>();
    private final List<OutputArray> outputArrays = new ArrayList<>();
    private int pos;
    private GlslType currentReturnType = GlslType.VOID;
    private String currentFunctionName = "";

    private GlslEsRewriter(final List<GlslToken> tokens, final ShaderType shaderType) {
        this.tokens = tokens;
        this.shaderType = shaderType;
        globals.put("gl_VertexID", GlslType.INT);
        globals.put("gl_InstanceID", GlslType.INT);
        globals.put("gl_Position", GlslType.vector(GlslType.Base.FLOAT, 4));
        globals.put("gl_PointSize", GlslType.FLOAT);
        globals.put("gl_FragCoord", GlslType.vector(GlslType.Base.FLOAT, 4));
        globals.put("gl_FrontFacing", GlslType.BOOL);
        globals.put("gl_FragDepth", GlslType.FLOAT);
        globals.put("gl_PointCoord", GlslType.vector(GlslType.Base.FLOAT, 2));
        globals.put("gl_FragColor", GlslType.vector(GlslType.Base.FLOAT, 4));
        globals.put("gl_FragData", GlslType.arrayOf(GlslType.vector(GlslType.Base.FLOAT, 4)));
    }

    static String rewrite(final String source, final ShaderType shaderType) throws ShaderCompileException {
        GlslEsRewriter rewriter = new GlslEsRewriter(GlslToken.tokenize(source), shaderType);
        rewriter.run();
        return rewriter.out.toString().trim();
    }

    private void run() throws ShaderCompileException {
        while (!peek().is("<eof>")) {
            if (peek().is(";")) {
                pos++;
                emit(";");
                continue;
            }
            if (peek().is("precision")) {
                skipUntilSemicolon();
                continue;
            }
            parseTopLevelDeclaration();
        }
    }

    // ------------------------------------------------------------------ tokens

    private GlslToken peek() {
        return tokens.get(pos);
    }

    private GlslToken peek(final int offset) {
        int index = Math.min(tokens.size() - 1, pos + offset);
        return tokens.get(index);
    }

    private GlslToken next() {
        return tokens.get(pos++);
    }

    private boolean accept(final String text) {
        if (peek().is(text)) {
            pos++;
            return true;
        }
        return false;
    }

    private GlslToken expect(final String text) throws ShaderCompileException {
        if (!peek().is(text)) {
            StringBuilder context = new StringBuilder();
            for (int i = Math.max(0, pos - 4); i < Math.min(tokens.size(), pos + 5); i++) {
                if (i > Math.max(0, pos - 4)) {
                    context.append(' ');
                }
                context.append(tokens.get(i).text);
            }
            throw new ShaderCompileException("GLSL ES rewriter expected '" + text + "' but found '"
                + peek().text + "' at token " + pos + " [" + context + "] in " + shaderType.getName() + " shader");
        }
        return next();
    }

    private String expectIdentifier() throws ShaderCompileException {
        GlslToken token = next();
        if (token.kind != GlslToken.Kind.IDENT) {
            throw new ShaderCompileException("GLSL ES rewriter expected identifier but found '" + token.text
                + "' in " + shaderType.getName() + " shader");
        }
        return token.text;
    }

    private void skipUntilSemicolon() {
        while (!peek().is(";") && !peek().is("<eof>")) {
            pos++;
        }
        if (peek().is(";")) {
            pos++;
        }
    }

    private void emit(final String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        if (out.length() > 0 && out.charAt(out.length() - 1) != '\n') {
            out.append(' ');
        }
        out.append(text);
        if (text.equals(";") || text.equals("{") || text.equals("}")) {
            out.append('\n');
        }
    }

    private void emitQualifiers(final List<String> qualifiers) {
        for (String qualifier : qualifiers) {
            emit(qualifier);
        }
    }

    private boolean isTypeName(final String name) {
        return TYPE_NAMES.containsKey(name) || structs.containsKey(name);
    }

    private GlslType resolveType(final String name) {
        GlslType type = TYPE_NAMES.get(name);
        if (type != null) {
            return type;
        }
        type = structs.get(name);
        if (type != null) {
            return type;
        }
        return null;
    }

    private String rewrittenTypeName(final String original) {
        GlslType type = TYPE_NAMES.get(original);
        if (type != null && type.base == GlslType.Base.SAMPLER) {
            return type.name;
        }
        return original;
    }

    // -------------------------------------------------------------- top level

    private List<String> parseQualifiers() throws ShaderCompileException {
        List<String> result = new ArrayList<>();
        while (true) {
            String text = peek().text;
            if (text.equals("layout")) {
                pos++;
                List<String> inner = new ArrayList<>();
                expect("(");
                int depth = 1;
                boolean drop = false;
                while (depth > 0) {
                    GlslToken token = next();
                    if (token.is("(")) {
                        depth++;
                    } else if (token.is(")")) {
                        depth--;
                    }
                    if (token.is("input_attachment_index")) {
                        drop = true;
                    }
                    inner.add(token.text);
                }
                if (!drop) {
                    result.add("layout");
                    result.add("(");
                    for (int i = 0; i < inner.size() - 1; i++) {
                        result.add(inner.get(i));
                    }
                    result.add(")");
                }
            } else if (QUALIFIERS.contains(text)) {
                result.add(text);
                pos++;
            } else {
                break;
            }
        }
        return result;
    }

    private ArraySuffix parseArraySuffixes() throws ShaderCompileException {
        StringBuilder raw = new StringBuilder();
        boolean any = false;
        while (peek().is("[")) {
            any = true;
            pos++;
            raw.append('[');
            int depth = 1;
            boolean first = true;
            while (depth > 0) {
                GlslToken token = next();
                if (token.is("[")) {
                    depth++;
                } else if (token.is("]")) {
                    depth--;
                    if (depth == 0) {
                        break;
                    }
                }
                if (!first) {
                    raw.append(' ');
                }
                raw.append(token.text);
                first = false;
            }
            raw.append(']');
        }
        return new ArraySuffix(raw.toString(), any);
    }

    private void parseTopLevelDeclaration() throws ShaderCompileException {
        List<String> qualifiers = parseQualifiers();
        if (peek().is("precision")) {
            skipUntilSemicolon();
            return;
        }
        if (peek().is("struct")) {
            emitQualifiers(qualifiers);
            parseStructDeclaration();
            return;
        }
        if (peek().kind == GlslToken.Kind.IDENT && peek(1).is("{")
            && (qualifiers.contains("uniform") || qualifiers.contains("buffer") || qualifiers.contains("in")
                || qualifiers.contains("out"))) {
            emitQualifiers(qualifiers);
            parseInterfaceBlock();
            return;
        }
        String typeToken = expectIdentifier();
        GlslType elementType = resolveType(typeToken);
        if (elementType == null) {
            throw new ShaderCompileException("Unknown GLSL type '" + typeToken + "' in " + shaderType.getName() + " shader");
        }
        ArraySuffix typeSuffix = parseArraySuffixes();
        GlslType baseType = typeSuffix.array ? GlslType.arrayOf(elementType) : elementType;
        String name = expectIdentifier();
        if (peek().is("(")) {
            emitQualifiers(qualifiers);
            emit(rewrittenTypeName(typeToken));
            emit(typeSuffix.text);
            emit(name);
            pos++;
            emit("(");
            parseFunctionRest(baseType, name);
            return;
        }
        ArraySuffix nameSuffix = parseArraySuffixes();
        if (shaderType == ShaderType.FRAGMENT && qualifiers.contains("out")) {
            ArraySuffix arraySuffix = nameSuffix.array ? nameSuffix : typeSuffix;
            if (arraySuffix.array && outputArray(qualifiers, typeToken, elementType, name, arraySuffix)) {
                return;
            }
        }
        emitQualifiers(qualifiers);
        emit(rewrittenTypeName(typeToken));
        emit(typeSuffix.text);
        emit(name);
        emit(nameSuffix.text);
        parseDeclaratorRest(baseType, name, nameSuffix, true);
    }

    private boolean outputArray(final List<String> qualifiers, final String typeToken, final GlslType elementType,
        final String name, final ArraySuffix suffix) throws ShaderCompileException {
        String raw = suffix.text.replace("[", "").replace("]", "").trim();
        if (raw.isEmpty() || raw.contains(" ")) {
            return false;
        }
        int count;
        try {
            count = Integer.parseInt(raw);
        } catch (NumberFormatException ignored) {
            return false;
        }
        if (count <= 0 || count > 16) {
            return false;
        }
        int location = 0;
        for (int i = 0; i < qualifiers.size(); i++) {
            if (qualifiers.get(i).equals("location")) {
                for (int j = i + 1; j < Math.min(qualifiers.size(), i + 4); j++) {
                    if (qualifiers.get(j).equals("=") && j + 1 < qualifiers.size()) {
                        try {
                            location = Integer.parseInt(qualifiers.get(j + 1));
                        } catch (NumberFormatException ignored) {
                            location = 0;
                        }
                        break;
                    }
                }
                break;
            }
        }
        String mappedType = rewrittenTypeName(typeToken);
        for (int i = 0; i < count; i++) {
            emit("layout");
            emit("(");
            emit("location");
            emit("=");
            emit(Integer.toString(location + i));
            emit(")");
            emit("out");
            emit(mappedType);
            emit(name + "_" + i);
            emit(";");
        }
        emit(mappedType);
        emit(name);
        emit(suffix.text);
        emit(";");
        expect(";");
        globals.put(name, GlslType.arrayOf(elementType));
        outputArrays.add(new OutputArray(name, location, count));
        return true;
    }

    private void emitOutputArrayCopies() {
        for (OutputArray output : outputArrays) {
            for (int i = 0; i < output.count; i++) {
                emit(output.name + "_" + i);
                emit("=");
                emit(output.name);
                emit("[");
                emit(Integer.toString(i));
                emit("]");
                emit(";");
            }
        }
    }

    private void parseStructDeclaration() throws ShaderCompileException {
        expect("struct");
        emit("struct");
        String name = expectIdentifier();
        emit(name);
        expect("{");
        emit("{");
        Map<String, GlslType> fields = parseFieldList();
        expect("}");
        emit("}");
        GlslType structType = GlslType.struct(name, fields);
        structs.put(name, structType);
        if (peek().is(";")) {
            pos++;
            emit(";");
            return;
        }
        String varName = expectIdentifier();
        emit(varName);
        parseDeclaratorRest(structType, varName, true);
    }

    private Map<String, GlslType> parseFieldList() throws ShaderCompileException {
        Map<String, GlslType> fields = new HashMap<>();
        while (!peek().is("}") && !peek().is("<eof>")) {
            List<String> quals = parseQualifiers();
            emitQualifiers(quals);
            String typeToken = expectIdentifier();
            emit(rewrittenTypeName(typeToken));
            GlslType baseType = resolveType(typeToken);
            if (baseType == null) {
                throw new ShaderCompileException("Unknown field type '" + typeToken + "' in GLSL shader");
            }
            ArraySuffix typeSuffix = parseArraySuffixes();
            emit(typeSuffix.text);
            if (typeSuffix.array) {
                baseType = GlslType.arrayOf(baseType);
            }
            while (true) {
                String fieldName = expectIdentifier();
                emit(fieldName);
                ArraySuffix suffix = parseArraySuffixes();
                emit(suffix.text);
                fields.put(fieldName, suffix.array ? GlslType.arrayOf(baseType) : baseType);
                if (accept(",")) {
                    emit(",");
                    continue;
                }
                expect(";");
                emit(";");
                break;
            }
        }
        return fields;
    }

    private void parseInterfaceBlock() throws ShaderCompileException {
        String blockName = expectIdentifier();
        emit(blockName);
        expect("{");
        emit("{");
        Map<String, GlslType> fields = parseFieldList();
        expect("}");
        emit("}");
        if (peek().kind == GlslToken.Kind.IDENT) {
            String instanceName = expectIdentifier();
            emit(instanceName);
            ArraySuffix suffix = parseArraySuffixes();
            emit(suffix.text);
            GlslType type = GlslType.struct(blockName, fields);
            globals.put(instanceName, suffix.array ? GlslType.arrayOf(type) : type);
        } else {
            globals.putAll(fields);
        }
        expect(";");
        emit(";");
    }

    private void parseFunctionRest(final GlslType returnType, final String name) throws ShaderCompileException {
        List<Param> params = new ArrayList<>();
        List<GlslType> paramTypes = new ArrayList<>();
        if (!peek().is(")")) {
            while (true) {
                List<String> qualifiers = parseQualifiers();
                emitQualifiers(qualifiers);
                String typeToken = expectIdentifier();
                if (typeToken.equals("void") && peek().is(")")) {
                    break;
                }
                emit(rewrittenTypeName(typeToken));
                GlslType type = resolveType(typeToken);
                if (type == null) {
                    throw new ShaderCompileException("Unknown parameter type '" + typeToken + "' in GLSL shader");
                }
                ArraySuffix typeSuffix = parseArraySuffixes();
                emit(typeSuffix.text);
                if (typeSuffix.array) {
                    type = GlslType.arrayOf(type);
                }
                String paramName = null;
                if (peek().kind == GlslToken.Kind.IDENT) {
                    paramName = expectIdentifier();
                    emit(paramName);
                    ArraySuffix nameSuffix = parseArraySuffixes();
                    emit(nameSuffix.text);
                    if (nameSuffix.array) {
                        type = GlslType.arrayOf(type);
                    }
                }
                params.add(new Param(paramName, type));
                paramTypes.add(type);
                if (accept(",")) {
                    emit(",");
                    continue;
                }
                break;
            }
        }
        expect(")");
        emit(")");

        FuncSig sig = new FuncSig(name, returnType, paramTypes);
        List<FuncSig> overloads = functions.computeIfAbsent(name, key -> new ArrayList<>());
        boolean duplicate = false;
        for (FuncSig existing : overloads) {
            if (existing.params.size() == paramTypes.size()) {
                boolean same = true;
                for (int i = 0; i < paramTypes.size(); i++) {
                    if (!sameType(existing.params.get(i), paramTypes.get(i))) {
                        same = false;
                        break;
                    }
                }
                if (same) {
                    duplicate = true;
                    break;
                }
            }
        }
        if (!duplicate) {
            overloads.add(sig);
        }

        if (accept(";")) {
            emit(";");
            return;
        }
        expect("{");
        emit("{");
        pushScope();
        for (Param param : params) {
            if (param.name != null && !param.name.isEmpty()) {
                declare(param.name, param.type);
            }
        }
        GlslType previousReturn = currentReturnType;
        String previousFunction = currentFunctionName;
        currentReturnType = returnType;
        currentFunctionName = name;
        parseCompoundBodyContents();
        if (name.equals("main") && shaderType == ShaderType.FRAGMENT && !outputArrays.isEmpty()) {
            emitOutputArrayCopies();
        }
        currentReturnType = previousReturn;
        currentFunctionName = previousFunction;
        popScope();
        expect("}");
        emit("}");
    }

    private void parseDeclaratorRest(final GlslType baseType, final String firstAlreadyEmitted, final boolean global)
        throws ShaderCompileException {
        parseDeclaratorRest(baseType, firstAlreadyEmitted, null, global);
    }

    private void parseDeclaratorRest(final GlslType baseType, final String firstAlreadyEmitted,
        final ArraySuffix preParsedSuffix, final boolean global) throws ShaderCompileException {
        String name = firstAlreadyEmitted;
        boolean first = true;
        while (true) {
            ArraySuffix suffix;
            if (first && preParsedSuffix != null) {
                suffix = preParsedSuffix;
            } else {
                suffix = parseArraySuffixes();
                emit(suffix.text);
            }
            first = false;
            GlslType varType = suffix.array ? GlslType.arrayOf(baseType) : baseType;
            if (accept("=")) {
                emit("=");
                Expr init = parseAssignment();
                if (!varType.array) {
                    init = castTo(init, varType);
                }
                emit(init.text);
            }
            if (global) {
                globals.put(name, varType);
            } else {
                declare(name, varType);
            }
            if (accept(",")) {
                emit(",");
                name = expectIdentifier();
                emit(name);
                continue;
            }
            expect(";");
            emit(";");
            return;
        }
    }

    // --------------------------------------------------------------- scopes

    private void pushScope() {
        scopes.push(new HashMap<>());
    }

    private void popScope() {
        scopes.pop();
    }

    private void declare(final String name, final GlslType type) {
        if (scopes.isEmpty()) {
            globals.put(name, type);
        } else {
            scopes.peek().put(name, type);
        }
    }

    private GlslType lookup(final String name) {
        for (Map<String, GlslType> scope : scopes) {
            GlslType type = scope.get(name);
            if (type != null) {
                return type;
            }
        }
        return globals.get(name);
    }

    // ----------------------------------------------------------- statements

    private void parseCompoundBodyContents() throws ShaderCompileException {
        while (!peek().is("}") && !peek().is("<eof>")) {
            parseStatement();
        }
    }

    private void parseCompoundStatement() throws ShaderCompileException {
        expect("{");
        emit("{");
        pushScope();
        parseCompoundBodyContents();
        popScope();
        expect("}");
        emit("}");
    }

    private boolean isDeclarationAhead() {
        int offset = 0;
        while (true) {
            String text = peek(offset).text;
            if (text.equals("[")) {
                return false;
            }
            if (text.equals("layout")) {
                offset++;
                while (!peek(offset).is("(") && !peek(offset).is("<eof>")) {
                    offset++;
                }
                if (!peek(offset).is("(")) {
                    return false;
                }
                int depth = 0;
                do {
                    if (peek(offset).is("(")) {
                        depth++;
                    } else if (peek(offset).is(")")) {
                        depth--;
                    }
                    offset++;
                } while (depth > 0 && !peek(offset).is("<eof>"));
                continue;
            }
            if (QUALIFIERS.contains(text)) {
                offset++;
                continue;
            }
            break;
        }
        GlslToken candidate = peek(offset);
        if (candidate.kind != GlslToken.Kind.IDENT) {
            return false;
        }
        if (candidate.is("struct")) {
            return true;
        }
        if (!isTypeName(candidate.text)) {
            return false;
        }
        int next = offset + 1;
        if (peek(next).is("[")) {
            return true;
        }
        return peek(next).kind == GlslToken.Kind.IDENT;
    }

    private void parseStatement() throws ShaderCompileException {
        String text = peek().text;
        switch (text) {
            case "{" -> parseCompoundStatement();
            case ";" -> {
                pos++;
                emit(";");
            }
            case "if" -> {
                pos++;
                emit("if");
                expect("(");
                emit("(");
                Expr condition = parseExpressionComma();
                emit(condition.text);
                expect(")");
                emit(")");
                parseStatement();
                if (peek().is("else")) {
                    pos++;
                    emit("else");
                    parseStatement();
                }
            }
            case "for" -> {
                pos++;
                emit("for");
                expect("(");
                emit("(");
                pushScope();
                if (peek().is(";")) {
                    pos++;
                    emit(";");
                } else if (isDeclarationAhead()) {
                    parseLocalDeclaration();
                } else {
                    Expr init = parseExpressionComma();
                    emit(init.text);
                    expect(";");
                    emit(";");
                }
                if (!peek().is(";")) {
                    Expr condition = parseExpressionComma();
                    emit(condition.text);
                }
                expect(";");
                emit(";");
                if (!peek().is(")")) {
                    Expr update = parseExpressionComma();
                    emit(update.text);
                }
                expect(")");
                emit(")");
                parseStatement();
                popScope();
            }
            case "while" -> {
                pos++;
                emit("while");
                expect("(");
                emit("(");
                Expr condition = parseExpressionComma();
                emit(condition.text);
                expect(")");
                emit(")");
                parseStatement();
            }
            case "do" -> {
                pos++;
                emit("do");
                parseStatement();
                expect("while");
                emit("while");
                expect("(");
                emit("(");
                Expr condition = parseExpressionComma();
                emit(condition.text);
                expect(")");
                emit(")");
                expect(";");
                emit(";");
            }
            case "switch" -> parseSwitch();
            case "return" -> {
                pos++;
                emit("return");
                if (peek().is(";")) {
                    pos++;
                    emit(";");
                } else {
                    Expr value = parseExpressionComma();
                    value = castTo(value, currentReturnType);
                    emit(value.text);
                    expect(";");
                    emit(";");
                }
            }
            case "break", "continue", "discard" -> {
                pos++;
                emit(text);
                expect(";");
                emit(";");
            }
            default -> {
                if (peek().is("struct")) {
                    parseStructDeclaration();
                } else if (isDeclarationAhead()) {
                    parseLocalDeclaration();
                } else {
                    Expr expression = parseExpressionComma();
                    emit(expression.text);
                    expect(";");
                    emit(";");
                }
            }
        }
    }

    private void parseSwitch() throws ShaderCompileException {
        expect("switch");
        emit("switch");
        expect("(");
        emit("(");
        Expr value = parseExpressionComma();
        emit(value.text);
        expect(")");
        emit(")");
        expect("{");
        emit("{");
        pushScope();
        while (!peek().is("}") && !peek().is("<eof>")) {
            if (peek().is("case")) {
                pos++;
                emit("case");
                Expr label = parseExpressionComma();
                emit(label.text);
                expect(":");
                emit(":");
            } else if (peek().is("default")) {
                pos++;
                emit("default");
                expect(":");
                emit(":");
            } else {
                parseStatement();
            }
        }
        popScope();
        expect("}");
        emit("}");
    }

    private void parseLocalDeclaration() throws ShaderCompileException {
        List<String> qualifiers = parseQualifiers();
        emitQualifiers(qualifiers);
        if (peek().is("struct")) {
            parseStructDeclaration();
            return;
        }
        String typeToken = expectIdentifier();
        emit(rewrittenTypeName(typeToken));
        GlslType baseType = resolveType(typeToken);
        if (baseType == null) {
            throw new ShaderCompileException("Unknown local GLSL type '" + typeToken + "' in " + shaderType.getName() + " shader");
        }
        ArraySuffix typeSuffix = parseArraySuffixes();
        emit(typeSuffix.text);
        if (typeSuffix.array) {
            baseType = GlslType.arrayOf(baseType);
        }
        String name = expectIdentifier();
        emit(name);
        parseDeclaratorRest(baseType, name, false);
    }

    // ---------------------------------------------------------- expressions

    private Expr parseExpressionComma() throws ShaderCompileException {
        Expr value = parseAssignment();
        while (accept(",")) {
            Expr right = parseAssignment();
            value = new Expr(right.type, value.text + " , " + right.text);
        }
        return value;
    }

    private Expr parseAssignment() throws ShaderCompileException {
        Expr left = parseTernary();
        String op = peek().text;
        if (ASSIGN_OPS.contains(op)) {
            pos++;
            Expr right = parseAssignment();
            if (op.equals("=")) {
                right = castTo(right, left.type);
            } else if (op.equals("+=") || op.equals("-=") || op.equals("*=") || op.equals("/=")) {
                Expr[] promoted = promotePair(left, right);
                left = promoted[0];
                right = promoted[1];
            }
            return new Expr(left.type, "(" + left.text + " " + op + " " + right.text + ")");
        }
        return left;
    }

    private Expr parseTernary() throws ShaderCompileException {
        Expr condition = parseLogicalOr();
        if (accept("?")) {
            Expr whenTrue = parseAssignment();
            expect(":");
            Expr whenFalse = parseAssignment();
            Expr[] promoted = promotePair(whenTrue, whenFalse);
            whenTrue = promoted[0];
            whenFalse = promoted[1];
            GlslType type = whenTrue.type.isUnknown() ? whenFalse.type : whenTrue.type;
            return new Expr(type, "(" + condition.text + " ? " + whenTrue.text + " : " + whenFalse.text + ")");
        }
        return condition;
    }

    private Expr parseLogicalOr() throws ShaderCompileException {
        Expr value = parseLogicalXor();
        while (peek().is("||")) {
            pos++;
            Expr right = parseLogicalXor();
            value = new Expr(GlslType.BOOL, "(" + value.text + " || " + right.text + ")");
        }
        return value;
    }

    private Expr parseLogicalXor() throws ShaderCompileException {
        Expr value = parseLogicalAnd();
        while (peek().is("^^")) {
            pos++;
            Expr right = parseLogicalAnd();
            value = new Expr(GlslType.BOOL, "(" + value.text + " ^^ " + right.text + ")");
        }
        return value;
    }

    private Expr parseLogicalAnd() throws ShaderCompileException {
        Expr value = parseBitwiseOr();
        while (peek().is("&&")) {
            pos++;
            Expr right = parseBitwiseOr();
            value = new Expr(GlslType.BOOL, "(" + value.text + " && " + right.text + ")");
        }
        return value;
    }

    private Expr parseBitwiseOr() throws ShaderCompileException {
        Expr value = parseBitwiseXor();
        while (peek().is("|")) {
            pos++;
            Expr right = parseBitwiseXor();
            value = new Expr(value.type, "(" + value.text + " | " + right.text + ")");
        }
        return value;
    }

    private Expr parseBitwiseXor() throws ShaderCompileException {
        Expr value = parseBitwiseAnd();
        while (peek().is("^")) {
            pos++;
            Expr right = parseBitwiseAnd();
            value = new Expr(value.type, "(" + value.text + " ^ " + right.text + ")");
        }
        return value;
    }

    private Expr parseBitwiseAnd() throws ShaderCompileException {
        Expr value = parseEquality();
        while (peek().is("&")) {
            pos++;
            Expr right = parseEquality();
            value = new Expr(value.type, "(" + value.text + " & " + right.text + ")");
        }
        return value;
    }

    private Expr parseEquality() throws ShaderCompileException {
        Expr value = parseRelational();
        while (peek().is("==") || peek().is("!=")) {
            String op = next().text;
            Expr right = parseRelational();
            Expr[] promoted = promotePair(value, right);
            value = new Expr(GlslType.BOOL, "(" + promoted[0].text + " " + op + " " + promoted[1].text + ")");
        }
        return value;
    }

    private Expr parseRelational() throws ShaderCompileException {
        Expr value = parseShift();
        while (peek().is("<") || peek().is(">") || peek().is("<=") || peek().is(">=")) {
            String op = next().text;
            Expr right = parseShift();
            Expr[] promoted = promotePair(value, right);
            value = new Expr(GlslType.BOOL, "(" + promoted[0].text + " " + op + " " + promoted[1].text + ")");
        }
        return value;
    }

    private Expr parseShift() throws ShaderCompileException {
        Expr value = parseAdditive();
        while (peek().is("<<") || peek().is(">>")) {
            String op = next().text;
            Expr right = parseAdditive();
            value = new Expr(value.type, "(" + value.text + " " + op + " " + right.text + ")");
        }
        return value;
    }

    private Expr parseAdditive() throws ShaderCompileException {
        Expr value = parseMultiplicative();
        while (peek().is("+") || peek().is("-")) {
            String op = next().text;
            Expr right = parseMultiplicative();
            value = arithmetic(op, value, right);
        }
        return value;
    }

    private Expr parseMultiplicative() throws ShaderCompileException {
        Expr value = parseUnary();
        while (peek().is("*") || peek().is("/") || peek().is("%")) {
            String op = next().text;
            Expr right = parseUnary();
            value = arithmetic(op, value, right);
        }
        return value;
    }

    private Expr parseUnary() throws ShaderCompileException {
        String text = peek().text;
        if (text.equals("+") || text.equals("-")) {
            pos++;
            Expr value = parseUnary();
            return new Expr(value.type, "(" + text + value.text + ")");
        }
        if (text.equals("!")) {
            pos++;
            Expr value = parseUnary();
            return new Expr(GlslType.BOOL, "(!" + value.text + ")");
        }
        if (text.equals("~")) {
            pos++;
            Expr value = parseUnary();
            return new Expr(value.type, "(~" + value.text + ")");
        }
        if (text.equals("++") || text.equals("--")) {
            pos++;
            Expr value = parseUnary();
            return new Expr(value.type, text + value.text);
        }
        return parsePostfix();
    }

    private Expr parsePostfix() throws ShaderCompileException {
        Expr value = parsePrimary();
        while (true) {
            if (peek().is("[")) {
                pos++;
                Expr index = parseAssignment();
                expect("]");
                value = new Expr(indexType(value.type), value.text + "[" + index.text + "]");
            } else if (peek().is(".")) {
                pos++;
                String member = expectIdentifier();
                if (accept("(")) {
                    List<Expr> args = parseCallArguments();
                    expect(")");
                    value = memberCall(value, member, args);
                } else {
                    value = new Expr(memberType(value.type, member), value.text + "." + member);
                }
            } else if (peek().is("++") || peek().is("--")) {
                String op = next().text;
                value = new Expr(value.type, value.text + op);
            } else {
                break;
            }
        }
        return value;
    }

    private List<Expr> parseCallArguments() throws ShaderCompileException {
        List<Expr> args = new ArrayList<>();
        if (!peek().is(")")) {
            while (true) {
                args.add(parseAssignment());
                if (accept(",")) {
                    continue;
                }
                break;
            }
        }
        return args;
    }

    private Expr parsePrimary() throws ShaderCompileException {
        GlslToken token = peek();
        if (token.kind == GlslToken.Kind.NUMBER) {
            pos++;
            return new Expr(numericLiteralType(token.text), token.text);
        }
        if (token.is("(")) {
            pos++;
            Expr inner = parseExpressionComma();
            expect(")");
            return new Expr(inner.type, "(" + inner.text + ")");
        }
        if (token.kind != GlslToken.Kind.IDENT) {
            throw new ShaderCompileException("Unexpected token '" + token.text + "' in GLSL expression");
        }
        pos++;
        String name = token.text;
        if (name.equals("true") || name.equals("false")) {
            return new Expr(GlslType.BOOL, name);
        }
        if (isTypeName(name)) {
            if (peek().is("[")) {
                int save = pos;
                String suffix = consumeEmptyBrackets();
                if (suffix != null && peek().is("(")) {
                    pos++;
                    return parseConstructor(name, suffix, resolveType(name));
                }
                pos = save;
            }
            if (accept("(")) {
                return parseConstructor(name, "", resolveType(name));
            }
            GlslType variable = lookup(name);
            return new Expr(variable != null ? variable : GlslType.UNKNOWN, name);
        }
        if (accept("(")) {
            return parseCall(name, false);
        }
        GlslType type = lookup(name);
        return new Expr(type != null ? type : GlslType.UNKNOWN, name);
    }

    private String consumeEmptyBrackets() {
        if (!peek().is("[")) {
            return null;
        }
        StringBuilder raw = new StringBuilder();
        int start = pos;
        while (peek().is("[")) {
            pos++;
            raw.append('[');
            if (!peek().is("]")) {
                pos = start;
                return null;
            }
            pos++;
            raw.append(']');
        }
        return raw.toString();
    }

    private Expr parseConstructor(final String name, final String arraySuffix, final GlslType elementType)
        throws ShaderCompileException {
        List<Expr> args = parseCallArguments();
        expect(")");
        GlslType resultType = arraySuffix.isEmpty() ? elementType : GlslType.arrayOf(elementType);
        if (elementType.base == GlslType.Base.STRUCT && elementType.fields != null) {
            List<GlslType> fieldTypes = new ArrayList<>();
            for (GlslType fieldType : elementType.fields.values()) {
                fieldTypes.add(fieldType);
            }
            int count = Math.min(args.size(), fieldTypes.size());
            for (int i = 0; i < count; i++) {
                args.set(i, castTo(args.get(i), fieldTypes.get(i)));
            }
        }
        StringBuilder text = new StringBuilder(name);
        text.append(arraySuffix).append("(");
        for (int i = 0; i < args.size(); i++) {
            if (i > 0) {
                text.append(", ");
            }
            text.append(args.get(i).text);
        }
        text.append(")");
        return new Expr(resultType, text.toString());
    }

    private Expr parseCall(final String name, final boolean hasParen) throws ShaderCompileException {
        List<Expr> args = parseCallArguments();
        expect(")");
        if (name.equals("subpassLoad") && args.size() == 1) {
            GlslType sampler = args.get(0).type;
            GlslType result = samplerResultType(sampler);
            return new Expr(result, "texelFetch(" + args.get(0).text + ", ivec2(gl_FragCoord.xy), 0)");
        }
        if (name.equals("texelFetch") && args.size() == 2 && args.get(0).type.bufferSampler) {
            GlslType result = samplerResultType(args.get(0).type);
            String index = args.get(1).text;
            String coord = "ivec2((" + index + ") & " + BUFFER_SAMPLER_MASK + ", (" + index + ") >> "
                + BUFFER_SAMPLER_SHIFT + ")";
            return new Expr(result, "texelFetch(" + args.get(0).text + ", " + coord + ", 0)");
        }
        Expr result = resolveCall(name, args);
        StringBuilder text = new StringBuilder(name).append("(");
        for (int i = 0; i < args.size(); i++) {
            if (i > 0) {
                text.append(", ");
            }
            text.append(args.get(i).text);
        }
        text.append(")");
        return new Expr(result.type, text.toString());
    }

    private Expr resolveCall(final String name, final List<Expr> args) throws ShaderCompileException {
        List<FuncSig> overloads = functions.get(name);
        if (overloads != null) {
            FuncSig best = null;
            int bestCost = Integer.MAX_VALUE;
            for (FuncSig sig : overloads) {
                if (sig.params.size() != args.size()) {
                    continue;
                }
                int cost = 0;
                for (int i = 0; i < args.size(); i++) {
                    cost += conversionCost(args.get(i).type, sig.params.get(i));
                    if (cost >= bestCost || cost >= 100) {
                        break;
                    }
                }
                if (cost < bestCost) {
                    bestCost = cost;
                    best = sig;
                }
            }
            if (best != null && bestCost < 100) {
                for (int i = 0; i < args.size(); i++) {
                    args.set(i, castTo(args.get(i), best.params.get(i)));
                }
                return new Expr(best.returnType, name);
            }
        }
        return resolveBuiltin(name, args);
    }

    private Expr resolveBuiltin(final String name, final List<Expr> args) {
        switch (name) {
            case "radians", "degrees", "sin", "cos", "tan", "asin", "acos", "sinh", "cosh", "tanh",
                "asinh", "acosh", "atanh", "exp", "log", "exp2", "log2", "sqrt", "inversesqrt", "floor",
                "trunc", "round", "roundEven", "ceil", "fract", "normalize", "dFdx", "dFdy", "fwidth" -> {
                if (!args.isEmpty()) {
                    args.set(0, toFloat(args.get(0)));
                    return args.get(0);
                }
                return unknown();
            }
            case "atan" -> {
                if (args.size() == 2) {
                    args.set(0, toFloat(args.get(0)));
                    args.set(1, toFloat(args.get(1)));
                    return args.get(0);
                }
                if (args.size() == 1) {
                    args.set(0, toFloat(args.get(0)));
                    return args.get(0);
                }
                return unknown();
            }
            case "abs", "sign" -> {
                if (args.size() == 1) {
                    if (args.get(0).type.isFloatScalarOrVector()) {
                        return args.get(0);
                    }
                    if (args.get(0).type.isIntegerScalarOrVector()) {
                        return args.get(0);
                    }
                    args.set(0, toFloat(args.get(0)));
                    return args.get(0);
                }
                return unknown();
            }
            case "pow" -> {
                if (args.size() == 2) {
                    castAllFloat(args);
                    return args.get(0);
                }
                return unknown();
            }
            case "mod" -> {
                if (args.size() == 2) {
                    castAllFloat(args);
                    return args.get(0);
                }
                return unknown();
            }
            case "min", "max" -> {
                if (args.size() == 2) {
                    boolean integers = args.get(0).type.isIntegerScalarOrVector()
                        && args.get(1).type.isIntegerScalarOrVector();
                    if (!integers) {
                        castAllFloat(args);
                    }
                    return new Expr(vectorDominant(args.get(0), args.get(1)), name);
                }
                return unknown();
            }
            case "clamp" -> {
                if (args.size() == 3) {
                    boolean integers = args.get(0).type.isIntegerScalarOrVector()
                        && args.get(1).type.isIntegerScalarOrVector()
                        && args.get(2).type.isIntegerScalarOrVector();
                    if (!integers) {
                        castAllFloat(args);
                    }
                    return args.get(0);
                }
                return unknown();
            }
            case "step" -> {
                if (args.size() == 2) {
                    castAllFloat(args);
                    return args.get(1);
                }
                return unknown();
            }
            case "smoothstep" -> {
                if (args.size() == 3) {
                    castAllFloat(args);
                    return args.get(2);
                }
                return unknown();
            }
            case "mix" -> {
                if (args.size() == 3) {
                    castAllFloat(args);
                    return args.get(0);
                }
                return unknown();
            }
            case "length", "dot", "distance", "determinant" -> {
                castAllFloat(args);
                return new Expr(GlslType.FLOAT, name);
            }
            case "cross", "reflect", "refract", "faceforward" -> {
                castAllFloat(args);
                return args.isEmpty() ? unknown() : args.get(0);
            }
            case "transpose" -> {
                if (args.size() == 1 && args.get(0).type.isMatrix()) {
                    GlslType matrix = args.get(0).type;
                    return new Expr(GlslType.matrix(matrix.rows, matrix.cols), args.get(0).text);
                }
                return unknown();
            }
            case "inverse", "matrixCompMult" -> {
                if (!args.isEmpty()) {
                    return args.get(0);
                }
                return unknown();
            }
            case "outerProduct" -> {
                if (args.size() == 2) {
                    castAllFloat(args);
                    int cols = Math.max(1, args.get(0).type.rows);
                    int rows = Math.max(1, args.get(1).type.rows);
                    return new Expr(GlslType.matrix(cols, rows), name);
                }
                return unknown();
            }
            case "any", "all" -> {
                return new Expr(GlslType.BOOL, name);
            }
            case "not" -> {
                return args.isEmpty() ? unknown() : args.get(0);
            }
            case "lessThan", "lessThanEqual", "greaterThan", "greaterThanEqual", "equal", "notEqual" -> {
                if (args.size() == 2) {
                    Expr[] promoted = promotePair(args.get(0), args.get(1));
                    args.set(0, promoted[0]);
                    args.set(1, promoted[1]);
                    int size = Math.max(promoted[0].type.rows, promoted[1].type.rows);
                    return new Expr(size > 1 ? GlslType.vector(GlslType.Base.BOOL, size) : GlslType.BOOL, name);
                }
                return unknown();
            }
            case "floatBitsToInt" -> {
                return args.isEmpty() ? unknown() : new Expr(intLike(args.get(0).type, GlslType.Base.INT), name);
            }
            case "floatBitsToUint" -> {
                return args.isEmpty() ? unknown() : new Expr(intLike(args.get(0).type, GlslType.Base.UINT), name);
            }
            case "intBitsToFloat", "uintBitsToFloat" -> {
                return args.isEmpty() ? unknown() : new Expr(floatLike(args.get(0).type), name);
            }
            case "packSnorm2x16", "packUnorm2x16", "packHalf2x16" -> {
                return new Expr(GlslType.UINT, name);
            }
            case "unpackSnorm2x16", "unpackUnorm2x16", "unpackHalf2x16" -> {
                return new Expr(GlslType.vector(GlslType.Base.FLOAT, 2), name);
            }
            case "packUnorm4x8", "packSnorm4x8" -> {
                return new Expr(GlslType.UINT, name);
            }
            case "unpackUnorm4x8", "unpackSnorm4x8" -> {
                return new Expr(GlslType.vector(GlslType.Base.FLOAT, 4), name);
            }
            case "bitfieldExtract", "bitfieldInsert", "bitfieldReverse", "bitCount", "findLSB", "findMSB" -> {
                if (!args.isEmpty()) {
                    return args.get(0);
                }
                return new Expr(GlslType.INT, name);
            }
            case "texture", "textureProj", "textureLod", "textureGrad", "textureOffset", "textureLodOffset",
                "textureProjOffset", "textureProjLod", "textureProjLodOffset", "textureGradOffset" -> {
                return textureCall(name, args);
            }
            case "texelFetch", "texelFetchOffset" -> {
                if (!args.isEmpty()) {
                    if (name.equals("texelFetch") && args.size() >= 2) {
                        // Coordinate arguments stay integer; sample index is an int.
                    }
                    return new Expr(samplerResultType(args.get(0).type), name);
                }
                return unknown();
            }
            case "textureSize" -> {
                if (!args.isEmpty()) {
                    GlslType sampler = args.get(0).type;
                    if (sampler.bufferSampler) {
                        return new Expr(GlslType.INT, name);
                    }
                    String samplerName = sampler.name;
                    boolean threeDimensional = samplerName.contains("3D") || samplerName.contains("2DArray");
                    return new Expr(GlslType.vector(GlslType.Base.INT, threeDimensional ? 3 : 2), name);
                }
                return unknown();
            }
            case "textureQueryLod" -> {
                return new Expr(GlslType.vector(GlslType.Base.FLOAT, 2), name);
            }
            case "interpolateAtCentroid", "interpolateAtSample", "interpolateAtOffset" -> {
                if (!args.isEmpty()) {
                    return args.get(0);
                }
                return unknown();
            }
            case "isnan", "isinf" -> {
                if (!args.isEmpty()) {
                    return new Expr(boolLike(args.get(0).type), name);
                }
                return unknown();
            }
            case "fma" -> {
                castAllFloat(args);
                return args.isEmpty() ? unknown() : args.get(0);
            }
            default -> {
                return trueType(name);
            }
        }
    }

    private Expr textureCall(final String name, final List<Expr> args) {
        if (args.isEmpty()) {
            return unknown();
        }
        GlslType sampler = args.get(0).type;
        if (args.size() > 1) {
            args.set(1, toFloat(args.get(1)));
        }
        if (name.equals("texture") || name.equals("textureOffset") || name.equals("textureProj")
            || name.equals("textureProjOffset")) {
            if (args.size() >= 3 && name.equals("texture")) {
                args.set(2, toFloat(args.get(2)));
            }
        }
        if (name.equals("textureLod") || name.equals("textureProjLod")) {
            if (args.size() >= 3) {
                args.set(2, toFloat(args.get(2)));
            }
        }
        if (name.equals("textureGrad") || name.equals("textureGradOffset")) {
            for (int i = 2; i <= 3 && i < args.size(); i++) {
                args.set(i, toFloat(args.get(i)));
            }
        }
        if (name.equals("textureLodOffset") && args.size() >= 3) {
            args.set(2, toFloat(args.get(2)));
        }
        if (name.equals("textureProjLod") && args.size() >= 3) {
            args.set(2, toFloat(args.get(2)));
        }
        return new Expr(samplerResultType(sampler), name);
    }

    private Expr trueType(final String name) {
        return new Expr(GlslType.UNKNOWN, name);
    }

    private Expr unknown() {
        return new Expr(GlslType.UNKNOWN, "");
    }

    private GlslType samplerResultType(final GlslType sampler) {
        if (sampler == null || sampler.base != GlslType.Base.SAMPLER) {
            return GlslType.UNKNOWN;
        }
        if (sampler.shadowSampler) {
            return GlslType.FLOAT;
        }
        String name = sampler.name;
        if (name.startsWith("isampler")) {
            return GlslType.vector(GlslType.Base.INT, 4);
        }
        if (name.startsWith("usampler")) {
            return GlslType.vector(GlslType.Base.UINT, 4);
        }
        return GlslType.vector(GlslType.Base.FLOAT, 4);
    }

    private static GlslType intLike(final GlslType type, final GlslType.Base base) {
        if (type.isScalar()) {
            return base == GlslType.Base.INT ? GlslType.INT : GlslType.UINT;
        }
        if (type.isVector()) {
            return GlslType.vector(base, type.rows);
        }
        return base == GlslType.Base.INT ? GlslType.INT : GlslType.UINT;
    }

    private static GlslType floatLike(final GlslType type) {
        if (type.isScalar()) {
            return GlslType.FLOAT;
        }
        if (type.isVector()) {
            return GlslType.vector(GlslType.Base.FLOAT, type.rows);
        }
        return GlslType.vector(GlslType.Base.FLOAT, 4);
    }

    private static GlslType boolLike(final GlslType type) {
        if (type.isScalar()) {
            return GlslType.BOOL;
        }
        if (type.isVector()) {
            return GlslType.vector(GlslType.Base.BOOL, type.rows);
        }
        return GlslType.BOOL;
    }

    private static GlslType vectorDominant(final Expr first, final Expr second) {
        if (first.type.isVector()) {
            return first.type;
        }
        if (second.type.isVector()) {
            return second.type;
        }
        return first.type;
    }

    private void castAllFloat(final List<Expr> args) {
        for (int i = 0; i < args.size(); i++) {
            args.set(i, toFloat(args.get(i)));
        }
    }

    private GlslType numericLiteralType(final String text) {
        if (text.startsWith("0x") || text.startsWith("0X")) {
            return text.endsWith("u") || text.endsWith("U") ? GlslType.UINT : GlslType.INT;
        }
        char last = text.charAt(text.length() - 1);
        if (last == 'u' || last == 'U') {
            return GlslType.UINT;
        }
        if (text.indexOf('.') >= 0 || text.indexOf('e') >= 0 || text.indexOf('E') >= 0
            || last == 'f' || last == 'F') {
            return GlslType.FLOAT;
        }
        return GlslType.INT;
    }

    private int conversionCost(final GlslType actual, final GlslType target) {
        if (actual == null || target == null) {
            return 0;
        }
        if (actual.isUnknown() || target.isUnknown()) {
            return 1;
        }
        if (sameType(actual, target)) {
            return 0;
        }
        if (target.isFloatScalarOrVector() && actual.isIntegerScalarOrVector()) {
            if (actual.isScalar() && target.isScalar()) {
                return 1;
            }
            if (actual.isVector() && target.isVector() && actual.rows == target.rows) {
                return 1;
            }
        }
        return 100;
    }

    private static boolean sameType(final GlslType a, final GlslType b) {
        if (a == b) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }
        if (a.array != b.array) {
            return false;
        }
        if (a.array) {
            return sameType(a.element, b.element);
        }
        if (a.base == GlslType.Base.STRUCT || b.base == GlslType.Base.STRUCT) {
            return a.name.equals(b.name);
        }
        return a.base == b.base && a.matrix == b.matrix && a.cols == b.cols && a.rows == b.rows;
    }

    private Expr[] promotePair(final Expr left, final Expr right) {
        GlslType a = left.type;
        GlslType b = right.type;
        if (a == null || b == null || a.array || b.array) {
            return new Expr[] { left, right };
        }
        boolean aFloat = a.base == GlslType.Base.FLOAT;
        boolean bFloat = b.base == GlslType.Base.FLOAT;
        boolean aInt = a.base == GlslType.Base.INT || a.base == GlslType.Base.UINT;
        boolean bInt = b.base == GlslType.Base.INT || b.base == GlslType.Base.UINT;
        if (aFloat && bInt) {
            return new Expr[] { left, toFloat(right) };
        }
        if (bFloat && aInt) {
            return new Expr[] { toFloat(left), right };
        }
        return new Expr[] { left, right };
    }

    private Expr toFloat(final Expr expr) {
        GlslType type = expr.type;
        if (type == null || type.base == GlslType.Base.FLOAT || type.array || type.matrix) {
            return expr;
        }
        if (type.base == GlslType.Base.INT || type.base == GlslType.Base.UINT) {
            if (type.isScalar()) {
                return new Expr(GlslType.FLOAT, "float(" + expr.text + ")");
            }
            if (type.isVector()) {
                return new Expr(GlslType.vector(GlslType.Base.FLOAT, type.rows),
                    "vec" + type.rows + "(" + expr.text + ")");
            }
        }
        return expr;
    }

    private Expr castTo(final Expr expr, final GlslType target) {
        if (target == null || expr == null || target.array || expr.type == null || expr.type.array) {
            return expr;
        }
        if (target.base == GlslType.Base.UNKNOWN || expr.type.base == GlslType.Base.UNKNOWN) {
            return expr;
        }
        if (target.isFloatScalarOrVector() && expr.type.isIntegerScalarOrVector()) {
            if (target.isScalar() && expr.type.isScalar()) {
                return new Expr(GlslType.FLOAT, "float(" + expr.text + ")");
            }
            if (target.isVector() && expr.type.isVector() && target.rows == expr.type.rows) {
                return new Expr(GlslType.vector(GlslType.Base.FLOAT, target.rows),
                    "vec" + target.rows + "(" + expr.text + ")");
            }
        }
        return expr;
    }

    private Expr arithmetic(final String op, final Expr left, final Expr right) {
        Expr[] promoted = promotePair(left, right);
        Expr a = promoted[0];
        Expr b = promoted[1];
        GlslType resultType = arithmeticType(op, a.type, b.type);
        return new Expr(resultType, "(" + a.text + " " + op + " " + b.text + ")");
    }

    private GlslType arithmeticType(final String op, final GlslType a, final GlslType b) {
        if (a == null || b == null || a.isUnknown() || b.isUnknown()) {
            return GlslType.UNKNOWN;
        }
        if (op.equals("%")) {
            return a;
        }
        if (op.equals("+") || op.equals("-")) {
            if (sameType(a, b)) {
                return a;
            }
            if (a.isScalar() && b.isScalar() && a.base == b.base) {
                return a;
            }
            if (a.isVector() && b.isVector() && a.rows == b.rows && a.base == b.base) {
                return a;
            }
            if (a.isMatrix() && b.isMatrix() && a.cols == b.cols && a.rows == b.rows) {
                return a;
            }
            return a;
        }
        if (op.equals("/")) {
            if (b.isScalar() && (a.isVector() || a.isMatrix())) {
                return a;
            }
            if (a.isScalar() && b.isScalar()) {
                return a;
            }
            if (a.isVector() && b.isVector() && a.rows == b.rows && a.base == b.base) {
                return a;
            }
            if (a.isMatrix() && b.isMatrix()) {
                return a;
            }
            return a;
        }
        // multiplication
        if (a.isScalar() && b.isScalar()) {
            return a;
        }
        if (a.isScalar() && !b.isScalar()) {
            return b;
        }
        if (b.isScalar() && !a.isScalar()) {
            return a;
        }
        if (a.isMatrix() && b.isVector()) {
            return GlslType.vector(GlslType.Base.FLOAT, a.rows);
        }
        if (a.isVector() && b.isMatrix()) {
            return GlslType.vector(GlslType.Base.FLOAT, b.cols);
        }
        if (a.isMatrix() && b.isMatrix()) {
            return GlslType.matrix(b.cols, a.rows);
        }
        if (a.isVector() && b.isVector() && a.rows == b.rows && a.base == b.base) {
            return a;
        }
        return a;
    }

    private GlslType indexType(final GlslType type) {
        if (type == null || type.isUnknown()) {
            return GlslType.UNKNOWN;
        }
        if (type.array) {
            return type.element != null ? type.element : GlslType.UNKNOWN;
        }
        if (type.isVector()) {
            return switch (type.base) {
                case FLOAT -> GlslType.FLOAT;
                case INT -> GlslType.INT;
                case UINT -> GlslType.UINT;
                case BOOL -> GlslType.BOOL;
                default -> GlslType.UNKNOWN;
            };
        }
        if (type.isMatrix()) {
            return GlslType.vector(GlslType.Base.FLOAT, type.rows);
        }
        return GlslType.UNKNOWN;
    }

    private GlslType memberType(final GlslType type, final String member) {
        if (type == null || type.isUnknown() || type.array) {
            return GlslType.UNKNOWN;
        }
        if (type.fields != null) {
            GlslType field = type.fields.get(member);
            if (field != null) {
                return field;
            }
        }
        if (type.isVector()) {
            int size = swizzleSize(type, member);
            if (size <= 0) {
                return GlslType.UNKNOWN;
            }
            if (size == 1) {
                return switch (type.base) {
                    case FLOAT -> GlslType.FLOAT;
                    case INT -> GlslType.INT;
                    case UINT -> GlslType.UINT;
                    case BOOL -> GlslType.BOOL;
                    default -> GlslType.UNKNOWN;
                };
            }
            return GlslType.vector(type.base, size);
        }
        return GlslType.UNKNOWN;
    }

    private Expr memberCall(final Expr base, final String member, final List<Expr> args) {
        StringBuilder text = new StringBuilder(base.text).append('.').append(member).append('(');
        for (int i = 0; i < args.size(); i++) {
            if (i > 0) {
                text.append(", ");
            }
            text.append(args.get(i).text);
        }
        text.append(')');
        if (member.equals("length") && args.isEmpty()) {
            return new Expr(GlslType.INT, text.toString());
        }
        return new Expr(GlslType.UNKNOWN, text.toString());
    }

    private static int swizzleSize(final GlslType vector, final String swizzle) {
        if (swizzle.isEmpty() || swizzle.length() > 4) {
            return -1;
        }
        int family = -1;
        for (int i = 0; i < swizzle.length(); i++) {
            int index = swizzleIndex(swizzle.charAt(i));
            if (index < 0 || index >= vector.rows) {
                return -1;
            }
            int thisFamily = swizzleFamily(swizzle.charAt(i));
            if (family == -1) {
                family = thisFamily;
            } else if (family != thisFamily) {
                return -1;
            }
        }
        return swizzle.length();
    }

    private static int swizzleIndex(final char c) {
        return switch (c) {
            case 'x', 'r', 's' -> 0;
            case 'y', 'g', 't' -> 1;
            case 'z', 'b', 'p' -> 2;
            case 'w', 'a', 'q' -> 3;
            default -> -1;
        };
    }

    private static int swizzleFamily(final char c) {
        return switch (c) {
            case 'x', 'y', 'z', 'w' -> 0;
            case 'r', 'g', 'b', 'a' -> 1;
            case 's', 't', 'p', 'q' -> 2;
            default -> -1;
        };
    }
}
