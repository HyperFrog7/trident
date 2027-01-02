package dev.trident.webgl2;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.api.pipeline.SpvModule;
import com.mojang.renderpearl.api.pipeline.StencilTest;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.util.ShaderCompileException;
import dev.trident.browser.Js;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.teavm.jso.webgl.WebGLProgram;
import org.teavm.jso.webgl.WebGLShader;
import org.teavm.jso.webgl.WebGLUniformLocation;
import org.teavm.jso.webgl.WebGLVertexArrayObject;

final class WebGlPipeline implements CompiledRenderPipeline {
    enum UniformKind { UBO, SAMPLER, INPUT_ATTACHMENT, TEXEL_BUFFER }

    static final class UniformBinding {
        final String name;
        final UniformKind kind;
        final int binding;
        final int blockIndex;
        final int blockDataSize;
        final int unit;
        final @Nullable GpuFormat format;

        UniformBinding(final String name, final UniformKind kind, final int binding, final int blockIndex,
            final int blockDataSize, final int unit, final @Nullable GpuFormat format) {
            this.name = name;
            this.kind = kind;
            this.binding = binding;
            this.blockIndex = blockIndex;
            this.blockDataSize = blockDataSize;
            this.unit = unit;
            this.format = format;
        }
    }

    static final class VertexAttribute {
        final int location;
        final int bufferSlot;
        final int offset;
        final GpuFormat format;

        VertexAttribute(final int location, final int bufferSlot, final int offset, final GpuFormat format) {
            this.location = location;
            this.bufferSlot = bufferSlot;
            this.offset = offset;
            this.format = format;
        }
    }

    final WebGlDevice device;
    final String name;
    final WebGLProgram program;
    final WebGLVertexArrayObject vertexArray;
    final Map<Integer, UniformBinding> uniformBindings = new HashMap<>();
    final Map<String, Integer> uniformIndexByName = new HashMap<>();
    final List<UniformBinding> uniformsByBinding = new ArrayList<>();
    final int maxUniformBinding;
    final int[] bufferStrides = new int[CompiledRenderPipeline.CreateInfo.MAX_VERTEX_BUFFERS];
    final int[] bufferDivisors = new int[CompiledRenderPipeline.CreateInfo.MAX_VERTEX_BUFFERS];
    final boolean[] usedBufferSlots = new boolean[CompiledRenderPipeline.CreateInfo.MAX_VERTEX_BUFFERS];
    final List<VertexAttribute> attributes = new ArrayList<>();
    final PrimitiveTopology topology;
    final boolean cull;
    final boolean depthEnabled;
    final int depthFunc;
    final boolean writeDepth;
    final float depthBiasScaleFactor;
    final float depthBiasConstant;
    final @Nullable StencilTest stencilTest;
    final int colorWriteMask;
    final boolean blendEnabled;
    final int srcColorFactor;
    final int dstColorFactor;
    final int colorOp;
    final int srcAlphaFactor;
    final int dstAlphaFactor;
    final int alphaOp;
    final int pushConstantSize;
    final RenderPassLayout.Subpass subpass;
    int pushConstantBinding = -1;
    int pushConstantBlockSize = 0;
    private boolean closed;

    private WebGlPipeline(final WebGlDevice device, final CompiledRenderPipeline.CreateInfo info, final WebGLProgram program,
        final WebGLVertexArrayObject vertexArray, final Map<Integer, UniformBinding> uniformBindings,
        final Map<String, Integer> uniformIndexByName, final List<UniformBinding> uniformsByBinding, final int maxUniformBinding) {
        this.device = device;
        this.name = info.name();
        this.program = program;
        this.vertexArray = vertexArray;
        this.uniformBindings.putAll(uniformBindings);
        this.uniformIndexByName.putAll(uniformIndexByName);
        this.uniformsByBinding.addAll(uniformsByBinding);
        this.maxUniformBinding = maxUniformBinding;
        this.topology = info.primitiveTopology();
        this.cull = info.cull();
        DepthStencilState depth = info.depthStencilState();
        if (depth != null) {
            this.depthEnabled = true;
            this.depthFunc = GlConst.toGl(depth.depthTest());
            this.writeDepth = depth.writeDepth();
            this.depthBiasScaleFactor = depth.depthBiasScaleFactor();
            this.depthBiasConstant = depth.depthBiasConstant();
            this.stencilTest = depth.stencilTest();
        } else {
            this.depthEnabled = false;
            this.depthFunc = 519;
            this.writeDepth = false;
            this.depthBiasScaleFactor = 0.0F;
            this.depthBiasConstant = 0.0F;
            this.stencilTest = null;
        }
        int mask = 15;
        boolean blend = false;
        BlendFunction blendFunction = null;
        for (ColorTargetState state : info.colorTargetStates()) {
            if (state != null) {
                mask = state.writeMask() & 15;
                if (state.blendFunction().isPresent()) {
                    blend = true;
                    if (blendFunction == null) {
                        blendFunction = state.blendFunction().get();
                    }
                }
            }
        }
        this.colorWriteMask = mask;
        this.blendEnabled = blend;
        if (blendFunction != null) {
            this.srcColorFactor = GlConst.toGl(blendFunction.color().sourceFactor());
            this.dstColorFactor = GlConst.toGl(blendFunction.color().destFactor());
            this.colorOp = GlConst.toGl(blendFunction.color().op());
            this.srcAlphaFactor = GlConst.toGl(blendFunction.alpha().sourceFactor());
            this.dstAlphaFactor = GlConst.toGl(blendFunction.alpha().destFactor());
            this.alphaOp = GlConst.toGl(blendFunction.alpha().op());
        } else {
            this.srcColorFactor = 1;
            this.dstColorFactor = 0;
            this.colorOp = 32774;
            this.srcAlphaFactor = 1;
            this.dstAlphaFactor = 0;
            this.alphaOp = 32774;
        }
        this.pushConstantSize = info.pushConstantsSize();
        this.subpass = info.subpass();

        for (CompiledRenderPipeline.CreateInfo.VertexBuffer vertexBuffer : info.vertexBuffers()) {
            int slot = vertexBuffer.bufferSlot();
            if (slot < 0 || slot >= bufferStrides.length) {
                continue;
            }
            bufferStrides[slot] = vertexBuffer.stride();
            bufferDivisors[slot] = vertexBuffer.stepRate();
            usedBufferSlots[slot] = vertexBuffer.stride() != 0;
        }
        for (CompiledRenderPipeline.CreateInfo.AttribBinding attrib : info.attribBindings()) {
            attributes.add(new VertexAttribute(attrib.location(), attrib.bufferSlot(), attrib.offset(), attrib.format()));
        }
    }

    static @Nullable WebGlPipeline compile(final WebGlDevice device, final CompiledRenderPipeline.CreateInfo info) {
        WebGLProgram program = null;
        WebGLVertexArrayObject vao = null;
        List<WebGLShader> shaders = new ArrayList<>();
        try {
            program = device.gl.createProgram();
            for (SpvModule module : info.shaders()) {
                if (!(module instanceof GlslModule glslModule)) {
                    throw new ShaderCompileException("WebGL2 backend requires GLSL shader modules for pipeline " + info.name());
                }
                String source = glslModule.source();
                if (!source.contains("#version")) {
                    source = "#version 300 es\nprecision highp float;\nprecision highp int;\n" + source;
                }
                int type = module.type() == ShaderType.VERTEX ? GlConst.VERTEX_SHADER : GlConst.FRAGMENT_SHADER;
                WebGLShader shader = device.gl.createShader(type);
                shaders.add(shader);
                device.gl.shaderSource(shader, source);
                device.gl.compileShader(shader);
                if (!device.gl.getShaderParameterb(shader, GlConst.COMPILE_STATUS)) {
                    String log = device.gl.getShaderInfoLog(shader);
                    throw new ShaderCompileException("Failed to compile " + module.type().getName() + " shader '"
                        + module.name() + "' in pipeline " + info.name() + ": " + log);
                }
                device.gl.attachShader(program, shader);
            }
            device.gl.linkProgram(program);
            if (!device.gl.getProgramParameterb(program, GlConst.LINK_STATUS)) {
                String log = device.gl.getProgramInfoLog(program);
                throw new ShaderCompileException("Failed to link pipeline " + info.name() + ": " + log);
            }
            for (WebGLShader shader : shaders) {
                device.gl.detachShader(program, shader);
                device.gl.deleteShader(shader);
            }
            shaders.clear();

            Map<Integer, UniformBinding> bindingByIndex = new HashMap<>();
            Map<String, Integer> indexByName = new HashMap<>();
            List<UniformBinding> bindingList = new ArrayList<>();
            int nextSamplerUnit = 0;
            int maxBinding = 0;
            device.gl.useProgram(program);
            for (CompiledRenderPipeline.CreateInfo.Uniform uniform : info.uniforms()) {
                int index = uniform.binding();
                maxBinding = Math.max(maxBinding, index);
                UniformBinding binding;
                switch (uniform.type()) {
                    case UNIFORM_BUFFER -> {
                        int blockIndex = device.gl.getUniformBlockIndex(program, uniform.name());
                        if (blockIndex == -1 || blockIndex == 0xFFFFFFFF) {
                            binding = new UniformBinding(uniform.name(), UniformKind.UBO, index, -1, 0, -1, uniform.gpuFormat());
                        } else {
                            if (index >= device.maxUniformBufferBindings) {
                                throw new ShaderCompileException("Uniform buffer binding " + index + " exceeds device limit "
                                    + device.maxUniformBufferBindings);
                            }
                            device.gl.uniformBlockBinding(program, blockIndex, index);
                            int blockDataSize = GlExt.uniformBlockDataSize(device.gl, program, blockIndex);
                            binding = new UniformBinding(uniform.name(), UniformKind.UBO, index, blockIndex, blockDataSize, -1,
                                uniform.gpuFormat());
                        }
                    }
                    case COMBINED_IMAGE_SAMPLER, INPUT_ATTACHMENT, TEXEL_BUFFER -> {
                        WebGLUniformLocation location = device.gl.getUniformLocation(program, uniform.name());
                        if (Js.isNull(location)) {
                            binding = new UniformBinding(uniform.name(),
                                uniform.type() == UniformType.INPUT_ATTACHMENT ? UniformKind.INPUT_ATTACHMENT
                                    : uniform.type() == UniformType.TEXEL_BUFFER ? UniformKind.TEXEL_BUFFER : UniformKind.SAMPLER,
                                index, -1, 0, -1, uniform.gpuFormat());
                        } else {
                            int unit = nextSamplerUnit++;
                            if (unit >= device.maxCombinedTextureUnits) {
                                throw new ShaderCompileException("Pipeline " + info.name() + " needs more texture units than "
                                    + device.maxCombinedTextureUnits);
                            }
                            device.gl.uniform1i(location, unit);
                            binding = new UniformBinding(uniform.name(),
                                uniform.type() == UniformType.INPUT_ATTACHMENT ? UniformKind.INPUT_ATTACHMENT
                                    : uniform.type() == UniformType.TEXEL_BUFFER ? UniformKind.TEXEL_BUFFER : UniformKind.SAMPLER,
                                index, -1, 0, unit, uniform.gpuFormat());
                        }
                    }
                    default -> throw new ShaderCompileException("Unhandled uniform type " + uniform.type());
                }
                bindingByIndex.put(index, binding);
                indexByName.put(uniform.name(), index);
                bindingList.add(binding);
            }
            int pushBinding = -1;
            int pushBlockDataSize = 0;
            int pushBlock = device.gl.getUniformBlockIndex(program, "_push_constants");
            if (pushBlock != -1 && pushBlock != 0xFFFFFFFF) {
                pushBinding = maxBinding + 1;
                if (pushBinding >= device.maxUniformBufferBindings) {
                    throw new ShaderCompileException("Pipeline " + info.name() + " needs a push constant UBO binding beyond "
                        + device.maxUniformBufferBindings);
                }
                device.gl.uniformBlockBinding(program, pushBlock, pushBinding);
                pushBlockDataSize = GlExt.uniformBlockDataSize(device.gl, program, pushBlock);
            }
            device.gl.useProgram(null);

            vao = device.gl.createVertexArray();
            device.gl.bindVertexArray(vao);
            Set<Integer> enabledLocations = new HashSet<>();
            for (CompiledRenderPipeline.CreateInfo.AttribBinding attrib : info.attribBindings()) {
                if (attrib.location() < 0 || attrib.location() >= 16) {
                    continue;
                }
                if (enabledLocations.add(attrib.location())) {
                    device.gl.enableVertexAttribArray(attrib.location());
                }
            }
            device.gl.bindVertexArray(null);

            WebGlPipeline pipeline = new WebGlPipeline(device, info, program, vao, bindingByIndex, indexByName, bindingList, maxBinding);
            pipeline.pushConstantBinding = pushBinding;
            pipeline.pushConstantBlockSize = pushBlockDataSize;
            program = null;
            vao = null;
            return pipeline;
        } catch (Throwable throwable) {
            Js.error("Pipeline compile failed (" + info.name() + "): " + throwable);
            device.debug("Pipeline compile failed (" + info.name() + "): " + throwable);
            if (program != null) {
                device.gl.deleteProgram(program);
            }
            if (vao != null) {
                device.gl.deleteVertexArray(vao);
            }
            for (WebGLShader shader : shaders) {
                device.gl.deleteShader(shader);
            }
            return null;
        }
    }

    int indexOfUniform(final String name) {
        Integer index = uniformIndexByName.get(name);
        return index != null ? index : -1;
    }

    @Override
    public boolean isClosed() {
        return closed;
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            device.gl.deleteProgram(program);
            device.gl.deleteVertexArray(vertexArray);
        }
    }

    int primitiveMode() {
        return GlConst.toGl(topology);
    }
}
