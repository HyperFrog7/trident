package dev.trident.webgl2;

import com.mojang.blaze3d.pipeline.GlslCompiler;
import com.mojang.blaze3d.pipeline.ShaderSource;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.GpuFence;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.PolygonMode;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.api.pipeline.SpvModule;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.resources.Identifier;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

public final class WebGl2Diagnostics {
    private static final String DYNAMIC_TRANSFORMS_INCLUDE = """
        #ifndef MINECRAFT_DYNAMIC_TRANSFORMS_GLSL
        #define MINECRAFT_DYNAMIC_TRANSFORMS_GLSL

        layout(std140) uniform DynamicTransforms {
            mat4 ModelViewMat;
            mat4 TextureMat;
            vec4 ColorModulator;
            vec3 ModelOffset;
        };

        #endif
        """;
    private static final String VERTEX_SOURCE = """
        #version 330
        #extension GL_ARB_separate_shader_objects : require
        #include <minecraft:dynamictransforms.glsl>

        layout(location = 0) out vec4 vColor;

        void main() {
            vec2 p = vec2(gl_VertexIndex == 1 ? 3.0 : -1.0, gl_VertexIndex == 2 ? 3.0 : -1.0);
            gl_Position = vec4(p, 0.0, 1.0);
            vColor = ColorModulator;
        }
        """;
    private static final String FRAGMENT_SOURCE = """
        #version 330
        #extension GL_ARB_separate_shader_objects : require
        #include <minecraft:dynamictransforms.glsl>

        layout(location = 0) in vec4 vColor;
        layout(location = 0) out vec4 fragColor;

        void main() {
            fragColor = vColor * ColorModulator;
        }
        """;

    private WebGl2Diagnostics() {
    }

    private static ByteBuffer little(final ByteBuffer buffer) {
        return buffer.order(ByteOrder.LITTLE_ENDIAN);
    }

    private static ShaderSource testShaderSource() {
        Map<String, String> includes = new HashMap<>();
        includes.put("minecraft:dynamictransforms.glsl", DYNAMIC_TRANSFORMS_INCLUDE);
        return new ShaderSource() {
            @Override
            public @Nullable String getShader(final Identifier id, final ShaderType type) {
                return null;
            }

            @Override
            public @Nullable CachedIncludeSource getInclude(final Identifier id) {
                String source = includes.get(id.toString());
                if (source == null) {
                    return null;
                }
                return CachedIncludeSource.create(id, source);
            }

            @Override
            public void close() {
            }
        };
    }

    public static String drawToTexture(final GpuDevice device) {
        StringBuilder report = new StringBuilder();
        try {
            ShaderSource shaderSource = testShaderSource();
            GlslCompiler compiler = new GlslCompiler();
            ByteBuffer vertexSpv;
            ByteBuffer fragmentSpv;
            try {
                vertexSpv = compiler.compileToSpv("diag/vertex", VERTEX_SOURCE, ShaderType.VERTEX, ShaderDefines.EMPTY,
                    shaderSource, device.getDeviceInfo());
                fragmentSpv = compiler.compileToSpv("diag/fragment", FRAGMENT_SOURCE, ShaderType.FRAGMENT, ShaderDefines.EMPTY,
                    shaderSource, device.getDeviceInfo());
            } finally {
                compiler.close();
                shaderSource.close();
            }
            SpvModule vertex = device.createSpvModule("diag/vertex", vertexSpv, ShaderType.VERTEX, "main");
            SpvModule fragment = device.createSpvModule("diag/fragment", fragmentSpv, ShaderType.FRAGMENT, "main");
            List<SpvModule.Reflection.Descriptor> descriptors = new java.util.ArrayList<>();
            descriptors.addAll(vertex.reflect().descriptors());
            descriptors.addAll(fragment.reflect().descriptors());
            report.append(" descriptors=").append(descriptors.size());
            RenderPassLayout layout = RenderPassLayout.simple("diag", GpuFormat.RGBA8_UNORM, 1);
            CompiledRenderPipeline.CreateInfo info = new CompiledRenderPipeline.CreateInfo(
                "diag/pipeline",
                List.of(vertex, fragment),
                List.of(),
                List.of(),
                List.of(new CompiledRenderPipeline.CreateInfo.Uniform("DynamicTransforms", 0, 0, UniformType.UNIFORM_BUFFER, null)),
                0,
                null,
                PolygonMode.FILL,
                false,
                List.of(ColorTargetState.DEFAULT),
                PrimitiveTopology.TRIANGLES,
                layout.subpass(0));
            CompiledRenderPipeline.Pending pending = device.compilePipeline(info);
            CompiledRenderPipeline pipeline = pending.finishCompile();
            if (pipeline == null) {
                return report.append(" pipeline-compile-failed").toString();
            }
            GpuTexture color = device.createTexture("diag-target", GpuTexture.USAGE_RENDER_ATTACHMENT | GpuTexture.USAGE_COPY_SRC,
                GpuFormat.RGBA8_UNORM, 16, 16, 1, 1);
            GpuTextureView view = device.createTextureView(color);
            GpuBuffer readback = device.createBuffer(() -> "diag-readback", GpuBuffer.USAGE_MAP_READ | GpuBuffer.USAGE_COPY_DST, 16 * 16 * 4);
            ByteBuffer transformBytes = little(ByteBuffer.allocate(160));
            transformBytes.position(128);
            transformBytes.putFloat(0.0F).putFloat(1.0F).putFloat(0.0F).putFloat(1.0F);
            transformBytes.position(0);
            GpuBuffer transforms = device.createBuffer(() -> "diag-transforms", GpuBuffer.USAGE_UNIFORM, transformBytes);
            GpuBufferSlice transformSlice = transforms.slice();
            CommandEncoder encoder = device.createCommandEncoder();
            encoder.clearColorTexture(color, new Vector4f(0.0F, 0.0F, 1.0F, 1.0F));
            try (RenderPass pass = encoder.createRenderPass(() -> "diag-pass", layout, view, java.util.Optional.empty())) {
                pass.setPipeline(pipeline);
                pass.setUniform("DynamicTransforms", transformSlice);
                pass.draw(3, 1, 0, 0);
            }
            encoder.copyTextureToBuffer(color, readback, 0L, 0);
            encoder.submit();
            GpuFence fence = encoder.createFence();
            boolean complete = fence.awaitCompletion(100_000_000L);
            fence.close();
            try (var mapped = readback.map(0L, 16 * 16 * 4, true, false)) {
                ByteBuffer pixels = mapped.data();
                int x = 8;
                int y = 8;
                int offset = (y * 16 + x) * 4;
                int r = pixels.get(offset) & 0xFF;
                int g = pixels.get(offset + 1) & 0xFF;
                int b = pixels.get(offset + 2) & 0xFF;
                int a = pixels.get(offset + 3) & 0xFF;
                report.append(complete ? " fence-ok" : " fence-timeout");
                report.append(" pixel=").append(r).append(',').append(g).append(',').append(b).append(',').append(a);
                report.append(" renderer=").append(device.getDeviceInfo().name());
                boolean green = g > 200 && r < 40 && b < 40;
                report.append(" result=").append(green ? "ok" : "bad");
            }
            view.close();
            readback.close();
            transforms.close();
            color.close();
            pipeline.close();
        } catch (Throwable throwable) {
            report.append(" exception=").append(throwable.getClass().getName()).append(": ").append(throwable.getMessage());
        }
        return report.toString();
    }
}
