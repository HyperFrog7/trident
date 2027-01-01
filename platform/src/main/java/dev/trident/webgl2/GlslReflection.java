package dev.trident.webgl2;

import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.api.pipeline.SpvModule;
import com.mojang.renderpearl.util.ShaderCompileException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class GlslReflection {
    private static final Pattern UNIFORM_BLOCK = Pattern.compile("\\buniform\\s+([A-Za-z_][A-Za-z0-9_]*)\\s*\\{");
    private static final Pattern SAMPLER = Pattern.compile(
        "\\buniform\\s+(?:(?:highp|mediump|lowp)\\s+)?([A-Za-z_][A-Za-z0-9_]*)\\s+([A-Za-z_][A-Za-z0-9_]*)\\s*(?:\\[\\s*(\\d+)\\s*\\])?\\s*;");
    private static final Pattern INTERFACE = Pattern.compile(
        "layout\\s*\\(\\s*location\\s*=\\s*(\\d+)\\s*\\)\\s*(?:(?:flat|smooth|noperspective|centroid|sample|invariant|precise)\\s+)*(in|out)\\s+(?:(?:highp|mediump|lowp)\\s+)?([A-Za-z_][A-Za-z0-9_]*)\\s+([A-Za-z_][A-Za-z0-9_]*)");

    private GlslReflection() {
    }

    static GlslModule.Reflection parse(final String source, final ShaderType shaderType) throws ShaderCompileException {
        StringBuilder code = new StringBuilder(source.length());
        int lineStart = 0;
        while (lineStart < source.length()) {
            int lineEnd = source.indexOf('\n', lineStart);
            if (lineEnd < 0) {
                lineEnd = source.length();
            }
            int first = lineStart;
            while (first < lineEnd && Character.isWhitespace(source.charAt(first))) {
                first++;
            }
            if (first >= lineEnd || source.charAt(first) != '#') {
                code.append(source, lineStart, lineEnd).append('\n');
            } else {
                code.append('\n');
            }
            lineStart = lineEnd + 1;
        }
        String text = code.toString();
        List<SpvModule.Reflection.InterfaceVariable> inputs = new ArrayList<>();
        List<SpvModule.Reflection.InterfaceVariable> outputs = new ArrayList<>();
        List<SpvModule.Reflection.Descriptor> descriptors = new ArrayList<>();

        Matcher interfaceMatcher = INTERFACE.matcher(text);
        while (interfaceMatcher.find()) {
            int location = Integer.parseInt(interfaceMatcher.group(1));
            boolean input = "in".equals(interfaceMatcher.group(2));
            String glslType = interfaceMatcher.group(3);
            String name = interfaceMatcher.group(4);
            GlslModule.Reflection.InterfaceVariable variable = new GlslModule.Reflection.InterfaceVariable(
                name, location, typeOf(glslType, false));
            if (input) {
                inputs.add(variable);
            } else {
                outputs.add(variable);
            }
        }

        Matcher blockMatcher = UNIFORM_BLOCK.matcher(text);
        while (blockMatcher.find()) {
            String name = blockMatcher.group(1);
            if (isTypeKeyword(name)) {
                continue;
            }
            descriptors.add(new GlslModule.Reflection.Descriptor(name, 1,
                new GlslModule.Reflection.Type(0, 0, 0, 0), 0));
        }

        Matcher samplerMatcher = SAMPLER.matcher(text);
        while (samplerMatcher.find()) {
            String glslType = samplerMatcher.group(1);
            String name = samplerMatcher.group(2);
            if (!glslType.contains("sampler") && !glslType.contains("subpassInput")) {
                continue;
            }
            boolean subpass = glslType.contains("subpassInput");
            int resourceType = subpass ? 5 : 7;
            int dimensions = subpass ? 1 : dimensionsOf(glslType);
            GlslModule.Reflection.Type type = new GlslModule.Reflection.Type(
                17, dimensions, 4, samplerMatcher.group(3) != null ? 1 : 0);
            descriptors.add(new GlslModule.Reflection.Descriptor(name, resourceType, type, 0));
        }

        return new GlslModule.Reflection(inputs, outputs, descriptors, List.of());
    }

    private static boolean isTypeKeyword(final String name) {
        return switch (name) {
            case "float", "int", "uint", "bool", "vec2", "vec3", "vec4", "ivec2", "ivec3", "ivec4",
                 "uvec2", "uvec3", "uvec4", "mat2", "mat3", "mat4", "sampler2D", "samplerCube" -> true;
            default -> false;
        };
    }

    private static int dimensionsOf(final String glslType) {
        if (glslType.contains("Buffer")) {
            return 5;
        }
        if (glslType.contains("Cube")) {
            return 3;
        }
        if (glslType.contains("2DArray")) {
            return 4;
        }
        if (glslType.contains("3D")) {
            return 2;
        }
        return 1;
    }

    private static GlslModule.Reflection.Type typeOf(final String glslType, final boolean integer) {
        int vectorSize = 1;
        int baseType = integer ? 1 : 0;
        String type = glslType;
        if (type.startsWith("u")) {
            baseType = 2;
            type = type.substring(1);
        } else if (type.startsWith("i")) {
            baseType = 1;
            type = type.substring(1);
        }
        if (type.startsWith("vec")) {
            vectorSize = Integer.parseInt(type.substring(3));
        }
        return new GlslModule.Reflection.Type(baseType, -1, vectorSize, 0);
    }
}
