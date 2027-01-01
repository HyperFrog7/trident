package org.lwjgl.util.shaderc;

import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.util.ShaderCompileException;
import dev.trident.webgl2.GlslPreprocessor;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.lwjgl.system.MemoryUtil;

public final class Shaderc {
    private static final byte[] MAGIC = "TRGLSL01".getBytes(StandardCharsets.US_ASCII);
    private static final Map<Long, CompileOptions> OPTIONS = new HashMap<>();
    private static final Map<Long, CompileResult> RESULTS = new HashMap<>();
    private static long nextHandle = 100L;

    private static final class CompileOptions {
        final Map<String, String> macros = new HashMap<>();
        ShadercIncludeResolveI resolver;
        ShadercIncludeResultReleaseI release;
        long userData;
    }

    private static final class CompileResult {
        final int status;
        final String error;
        final ByteBuffer bytes;

        CompileResult(final int status, final String error, final ByteBuffer bytes) {
            this.status = status;
            this.error = error;
            this.bytes = bytes;
        }
    }

    private Shaderc() {
    }

    private static synchronized long allocateHandle() {
        return nextHandle++;
    }

    public static long shaderc_compiler_initialize() {
        return allocateHandle();
    }

    public static void shaderc_compiler_release(final long compiler) {
    }

    public static long shaderc_compile_options_initialize() {
        long handle = allocateHandle();
        OPTIONS.put(handle, new CompileOptions());
        return handle;
    }

    public static long shaderc_compile_options_clone(final long options) {
        CompileOptions source = OPTIONS.get(options);
        long handle = allocateHandle();
        CompileOptions copy = new CompileOptions();
        if (source != null) {
            copy.macros.putAll(source.macros);
            copy.resolver = source.resolver;
            copy.release = source.release;
            copy.userData = source.userData;
        }
        OPTIONS.put(handle, copy);
        return handle;
    }

    public static void shaderc_compile_options_release(final long options) {
        OPTIONS.remove(options);
    }

    public static void shaderc_compile_options_add_macro_definition(final long options, final CharSequence name,
        final CharSequence value) {
        CompileOptions state = OPTIONS.get(options);
        if (state != null) {
            state.macros.put(name.toString(), value == null ? "" : value.toString());
        }
    }

    public static void shaderc_compile_options_set_target_env(final long options, final int env, final int version) {
    }

    public static void shaderc_compile_options_set_auto_bind_uniforms(final long options, final boolean autoBind) {
    }

    public static void shaderc_compile_options_set_preserve_bindings(final long options, final boolean preserve) {
    }

    public static void shaderc_compile_options_set_generate_debug_info(final long options) {
    }

    public static void shaderc_compile_options_set_optimization_level(final long options, final int level) {
    }

    public static void shaderc_compile_options_set_include_callbacks(final long options,
        final ShadercIncludeResolveI resolver, final ShadercIncludeResultReleaseI release, final long userData) {
        CompileOptions state = OPTIONS.get(options);
        if (state != null) {
            state.resolver = resolver;
            state.release = release;
            state.userData = userData;
        }
    }

    public static long shaderc_compile_into_spv(final long compiler, final ByteBuffer sourceText, final int shaderKind,
        final ByteBuffer inputFileName, final ByteBuffer entryPointName, final long options) {
        long resultHandle = allocateHandle();
        CompileOptions state = OPTIONS.get(options);
        String source = decode(sourceText);
        ShaderType type = shaderKind == 1 ? ShaderType.FRAGMENT : ShaderType.VERTEX;
        try {
            Map<String, String> macros = state != null ? state.macros : Map.of();
            final ShadercIncludeResolveI resolver = state != null ? state.resolver : null;
            final ShadercIncludeResultReleaseI release = state != null ? state.release : null;
            final long userData = state != null ? state.userData : 0L;
            GlslPreprocessor.IncludeResolver includes = includeName -> {
                if (resolver == null) {
                    return null;
                }
                ByteBuffer nameBuffer = MemoryUtil.memUTF8(includeName, true);
                long includeResult;
                try {
                    includeResult = resolver.invoke(userData, MemoryUtil.memAddress(nameBuffer), 0, 0L, 0L);
                } finally {
                    MemoryUtil.memFree(nameBuffer);
                }
                if (includeResult == 0L) {
                    return null;
                }
                try {
                    long contentPointer = MemoryUtil.memGetAddress(includeResult + ShadercIncludeResult.CONTENT);
                    return contentPointer == 0L ? null : MemoryUtil.readUtf8(contentPointer);
                } finally {
                    if (release != null) {
                        release.invoke(userData, includeResult);
                    }
                }
            };
            String translated = GlslPreprocessor.process(source, type, macros, includes);
            byte[] text = translated.getBytes(StandardCharsets.UTF_8);
            ByteBuffer bytes = ByteBuffer.allocate(MAGIC.length + text.length);
            bytes.put(MAGIC);
            bytes.put(text);
            bytes.flip();
            RESULTS.put(resultHandle, new CompileResult(0, "", bytes));
        } catch (ShaderCompileException exception) {
            RESULTS.put(resultHandle, new CompileResult(1, exception.getMessage(), ByteBuffer.allocate(0)));
        } catch (RuntimeException exception) {
            RESULTS.put(resultHandle, new CompileResult(1, String.valueOf(exception), ByteBuffer.allocate(0)));
        }
        return resultHandle;
    }

    private static String decode(final ByteBuffer buffer) {
        ByteBuffer duplicate = buffer.duplicate();
        int start = duplicate.position();
        int end = duplicate.limit();
        while (end > start && duplicate.get(end - 1) == 0) {
            end--;
        }
        byte[] bytes = new byte[end - start];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = duplicate.get(start + i);
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    public static int shaderc_result_get_compilation_status(final long result) {
        CompileResult state = RESULTS.get(result);
        return state == null ? 1 : state.status;
    }

    public static String shaderc_result_get_error_message(final long result) {
        CompileResult state = RESULTS.get(result);
        return state == null ? "unknown shaderc result" : state.error;
    }

    public static ByteBuffer shaderc_result_get_bytes(final long result) {
        CompileResult state = RESULTS.get(result);
        return state == null ? ByteBuffer.allocate(0) : state.bytes.duplicate();
    }

    public static long shaderc_result_get_length(final long result) {
        CompileResult state = RESULTS.get(result);
        return state == null ? 0L : state.bytes.remaining();
    }

    public static long shaderc_result_get_num_warnings(final long result) {
        return 0L;
    }

    public static long shaderc_result_get_num_errors(final long result) {
        CompileResult state = RESULTS.get(result);
        return state != null && state.status != 0 ? 1L : 0L;
    }

    public static void shaderc_result_release(final long result) {
        RESULTS.remove(result);
    }
}
