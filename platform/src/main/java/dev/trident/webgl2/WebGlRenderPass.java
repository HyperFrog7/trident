package dev.trident.webgl2;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.GpuQueryPool;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.IndexType;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.pipeline.StencilTest;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.util.ScissorState;
import com.mojang.renderpearl.util.TextureViewAndSampler;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import org.joml.Vector4fc;
import org.jspecify.annotations.Nullable;
import org.lwjgl.PointerBuffer;
import org.teavm.jso.webgl.WebGLFramebuffer;

final class WebGlRenderPass implements RenderPass {
    private static final int FRONT = 1028;

    private final WebGlCommandEncoder encoder;
    private final WebGlDevice device;
    private final RenderPassLayout layout;
    private final RenderPass.RenderArea renderArea;
    private final List<RenderPassDescriptor.Attachment> attachments;
    private final WebGlTextureView[] attachmentViews;
    private final int width;
    private final int height;
    private final ScissorState scissorState = new ScissorState();
    private @Nullable WebGlPipeline pipeline;
    private final Map<String, Object> uniforms = new HashMap<>();
    private final GpuBufferSlice[] vertexBuffers = new GpuBufferSlice[CompiledRenderPipeline.CreateInfo.MAX_VERTEX_BUFFERS];
    private @Nullable WebGlBuffer indexBuffer;
    private IndexType indexType = IndexType.INT;
    private @Nullable GpuBufferSlice pushConstants;
    private byte @Nullable [] pendingPushConstants;
    private int subpassIndex;
    private boolean closed;
    private boolean pipelineBound;
    private boolean vertexArraysDirty = true;
    private boolean indexBufferDirty = true;
    private boolean uniformDirty = true;
    private boolean pushConstantsDirty = true;
    private int currentVertexOffset;

    WebGlRenderPass(final WebGlCommandEncoder encoder, final WebGlDevice device, final RenderPassDescriptor descriptor) {
        this.encoder = encoder;
        this.device = device;
        this.layout = descriptor.layout();
        this.renderArea = descriptor.renderArea();
        this.attachments = descriptor.attachments();
        this.attachmentViews = new WebGlTextureView[attachments.size()];
        for (int i = 0; i < attachments.size(); i++) {
            attachmentViews[i] = (WebGlTextureView) attachments.get(i).textureView();
        }
        GpuTextureView first = attachments.get(0).textureView();
        this.width = first.getWidth(0);
        this.height = first.getHeight(0);
        begin();
    }

    void begin() {
        device.gl.bindFramebuffer(GlConst.FRAMEBUFFER, null);
        device.gl.disable(GlConst.SCISSOR_TEST);
        device.gl.colorMask(true, true, true, true);
        device.gl.depthMask(true);
        device.gl.stencilMask(-1);

        for (int i = 0; i < attachments.size(); i++) {
            RenderPassDescriptor.Attachment attachment = attachments.get(i);
            RenderPassDescriptor.Attachment.ClearValue clear = attachment.clearValue();
            if (clear == null) {
                continue;
            }
            WebGlTextureView view = attachmentViews[i];
            WebGlTexture texture = view.webGlTexture();
            GpuFormat format = texture.getFormat();
            boolean color = format.hasColorAspect();
            boolean depth = format.hasDepthAspect();
            boolean stencil = format.hasStencilAspect();
            WebGLFramebuffer clearFbo = device.rawTextureFramebuffer(texture, view.baseMipLevel(), color, depth, stencil);
            device.gl.bindFramebuffer(GlConst.FRAMEBUFFER, clearFbo);
            device.gl.drawBuffers(new int[] { color ? GlConst.COLOR_ATTACHMENT0 : GlConst.NONE });
            if (color) {
                Vector4fc c = clear.color();
                device.gl.clearColor(c.x(), c.y(), c.z(), c.w());
                device.gl.clear(GlConst.COLOR_BUFFER_BIT);
            }
            if (depth) {
                device.gl.clearDepth(clear.depth());
                device.gl.clear(GlConst.DEPTH_BUFFER_BIT);
            }
            if (stencil) {
                device.gl.clearStencil(clear.stencil() & 0xFF);
                device.gl.clear(GlConst.STENCIL_BUFFER_BIT);
            }
        }

        bindSubpass(0);
        device.gl.viewport(0, 0, width, height);
        scissorState.enable(renderArea.x(), renderArea.y(), renderArea.width(), renderArea.height());
        device.gl.enable(GlConst.SCISSOR_TEST);
        device.gl.scissor(renderArea.x(), renderArea.y(), renderArea.width(), renderArea.height());
    }

    private void bindSubpass(final int index) {
        RenderPassLayout.Subpass subpass = layout.subpass(index);
        List<WebGlTextureView> colors = new ArrayList<>();
        for (int i = 0; i < subpass.colorAttachments().size(); i++) {
            int attachment = subpass.colorAttachments().getByte(i);
            colors.add(attachment == -1 ? null : attachmentViews[attachment]);
        }
        WebGlTextureView depth = null;
        int depthIndex = subpass.depthStencilAttachment();
        if (depthIndex != -1) {
            depth = attachmentViews[depthIndex];
        }
        WebGLFramebuffer framebuffer = device.framebufferFor(colors, depth, 0);
        device.gl.bindFramebuffer(GlConst.FRAMEBUFFER, framebuffer);
        int[] drawBuffers = new int[Math.max(1, colors.size())];
        if (colors.isEmpty()) {
            drawBuffers[0] = GlConst.NONE;
        } else {
            for (int i = 0; i < colors.size(); i++) {
                drawBuffers[i] = colors.get(i) == null ? GlConst.NONE : GlConst.COLOR_ATTACHMENT0 + i;
            }
        }
        device.gl.drawBuffers(drawBuffers);
    }

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("Render pass is already closed");
        }
    }

    @Override
    public RenderPassLayout layout() {
        return layout;
    }

    @Override
    public RenderPassLayout.Subpass activeSubpass() {
        return layout.subpass(subpassIndex);
    }

    @Override
    public void nextSubpass() {
        ensureOpen();
        subpassIndex++;
        if (subpassIndex >= layout.subpasses().size()) {
            throw new IllegalStateException("No more subpasses in layout " + layout.name());
        }
        bindSubpass(subpassIndex);
        pipelineBound = false;
    }

    @Override
    public void pushDebugGroup(final Supplier<String> label) {
        ensureOpen();
    }

    @Override
    public void popDebugGroup() {
        ensureOpen();
    }

    @Override
    public void writeTimestamp(final GpuQueryPool pool, final int index) {
        ensureOpen();
        if (pool instanceof WebGlQueryPool webGlPool) {
            webGlPool.writeTimestamp(index);
        }
    }

    @Override
    public void setPipeline(final CompiledRenderPipeline pipeline) {
        ensureOpen();
        if (!(pipeline instanceof WebGlPipeline webGlPipeline)) {
            throw new IllegalArgumentException("Pipeline was not compiled by the WebGL2 device");
        }
        if (!webGlPipeline.subpass.equals(activeSubpass())) {
            if (webGlPipeline.subpass.index() != activeSubpass().index()) {
                throw new IllegalStateException("Pipeline subpass index " + webGlPipeline.subpass.index()
                    + " does not match active subpass " + activeSubpass().index());
            }
            if (!webGlPipeline.subpass.equals(activeSubpass())) {
                throw new IllegalArgumentException("Pipeline was compiled for a different render pass layout");
            }
        }
        this.pipeline = webGlPipeline;
        this.pipelineBound = false;
        this.uniformDirty = true;
        this.pushConstantsDirty = true;
        applyPipelineState(webGlPipeline);
        device.gl.useProgram(webGlPipeline.program);
        device.gl.bindVertexArray(webGlPipeline.vertexArray);
        pipelineBound = true;
        vertexArraysDirty = true;
        indexBufferDirty = true;
    }

    private void applyPipelineState(final WebGlPipeline p) {
        if (p.depthEnabled) {
            device.gl.enable(GlConst.DEPTH_TEST);
            device.gl.depthFunc(p.depthFunc);
            device.gl.depthMask(p.writeDepth);
            if (p.depthBiasConstant == 0.0F && p.depthBiasScaleFactor == 0.0F) {
                device.gl.disable(GlConst.POLYGON_OFFSET_FILL);
            } else {
                device.gl.enable(GlConst.POLYGON_OFFSET_FILL);
                device.gl.polygonOffset(p.depthBiasScaleFactor, p.depthBiasConstant);
            }
            if (p.stencilTest != null) {
                device.gl.enable(GlConst.STENCIL_TEST);
                applyStencilFace(FRONT, p.stencilTest.front());
                applyStencilFace(GlConst.BACK, p.stencilTest.back());
            } else {
                device.gl.disable(GlConst.STENCIL_TEST);
            }
        } else {
            device.gl.disable(GlConst.DEPTH_TEST);
            device.gl.depthMask(false);
            device.gl.disable(GlConst.POLYGON_OFFSET_FILL);
            device.gl.disable(GlConst.STENCIL_TEST);
        }
        if (p.cull) {
            device.gl.enable(GlConst.CULL_FACE);
            device.gl.cullFace(GlConst.BACK);
        } else {
            device.gl.disable(GlConst.CULL_FACE);
        }
        int mask = p.colorWriteMask;
        device.gl.colorMask((mask & 1) != 0, (mask & 2) != 0, (mask & 4) != 0, (mask & 8) != 0);
        if (p.blendEnabled) {
            device.gl.enable(GlConst.BLEND);
            device.gl.blendFuncSeparate(p.srcColorFactor, p.dstColorFactor, p.srcAlphaFactor, p.dstAlphaFactor);
            device.gl.blendEquationSeparate(p.colorOp, p.alphaOp);
        } else {
            device.gl.disable(GlConst.BLEND);
        }
    }

    private void applyStencilFace(final int face, final StencilTest.PerFace values) {
        device.gl.stencilFuncSeparate(face, GlConst.toGl(values.compare()), values.reference() & 0xFF, values.compareMask() & 0xFF);
        device.gl.stencilOpSeparate(face, GlConst.toGl(values.fail()), GlConst.toGl(values.depthFail()), GlConst.toGl(values.pass()));
        device.gl.stencilMaskSeparate(face, values.writeMask() & 0xFF);
    }

    @Override
    public void setUniform(final String name, @Nullable final GpuTextureView textureView) {
        ensureOpen();
        updateUniform(name, textureView);
    }

    @Override
    public void setUniform(final String name, @Nullable final GpuTextureView textureView, @Nullable final GpuSampler sampler) {
        ensureOpen();
        if (textureView != null && sampler != null) {
            updateUniform(name, new TextureViewAndSampler(textureView, sampler));
        } else {
            if (textureView != null || sampler != null) {
                throw new IllegalArgumentException("textureView and sampler must both or neither be null");
            }
            updateUniform(name, null);
        }
    }

    @Override
    public void setUniform(final String name, final GpuBuffer value) {
        ensureOpen();
        updateUniform(name, value.slice());
    }

    @Override
    public void setUniform(final String name, final GpuBufferSlice value) {
        ensureOpen();
        updateUniform(name, value);
    }

    private void updateUniform(final String name, @Nullable final Object value) {
        if (value == null) {
            uniforms.remove(name);
        } else {
            uniforms.put(name, value);
        }
        uniformDirty = true;
    }

    @Override
    public void pushConstants(final ByteBuffer value) {
        ensureOpen();
        byte[] bytes = new byte[value.remaining()];
        ByteBuffer copy = value.duplicate();
        copy.get(bytes);
        if (pipeline == null) {
            pendingPushConstants = bytes;
        } else if (pipeline.pushConstantSize > 0) {
            int size = pipeline.pushConstantSize;
            if (bytes.length < size) {
                throw new IllegalArgumentException("Push constant buffer has " + bytes.length + " bytes, need " + size);
            }
            byte[] sized = bytes.length == size ? bytes : java.util.Arrays.copyOf(bytes, size);
            pushConstants = encoder.transientMemory().uploadGpu(ByteBuffer.wrap(sized),
                device.info.limits().minUniformOffsetAlignment(), 128);
            pendingPushConstants = null;
        }
        pushConstantsDirty = true;
    }

    @Override
    public void setViewport(final int x, final int y, final int width, final int height) {
        ensureOpen();
        device.gl.viewport(x, y, width, height);
    }

    @Override
    public void enableScissor(final int x, final int y, final int width, final int height) {
        ensureOpen();
        scissorState.enable(x, y, width, height);
        device.gl.enable(GlConst.SCISSOR_TEST);
        device.gl.scissor(x, y, width, height);
    }

    @Override
    public void disableScissor() {
        ensureOpen();
        scissorState.setFrom(new ScissorState());
        scissorState.enable(renderArea.x(), renderArea.y(), renderArea.width(), renderArea.height());
        device.gl.enable(GlConst.SCISSOR_TEST);
        device.gl.scissor(renderArea.x(), renderArea.y(), renderArea.width(), renderArea.height());
    }

    @Override
    public void setVertexBuffer(final int slot, @Nullable final GpuBufferSlice vertexBuffer) {
        ensureOpen();
        if (slot < 0 || slot >= vertexBuffers.length) {
            throw new IllegalArgumentException("Vertex buffer slot out of range: " + slot);
        }
        vertexBuffers[slot] = vertexBuffer;
        vertexArraysDirty = true;
    }

    @Override
    public void setIndexBuffer(final GpuBuffer indexBuffer, final IndexType indexType) {
        ensureOpen();
        if (!(indexBuffer instanceof WebGlBuffer webGlBuffer)) {
            throw new IllegalArgumentException("Index buffer was not created by the WebGL2 device");
        }
        this.indexBuffer = webGlBuffer;
        this.indexType = indexType;
        this.indexBufferDirty = true;
    }

    @Override
    public void drawIndexed(final int indexCount, final int instanceCount, final int firstIndex, final int vertexOffset,
        final int firstInstance) {
        ensureOpen();
        WebGlPipeline p = requirePipeline();
        if (firstInstance != 0) {
            throw new UnsupportedOperationException("WebGL2 backend does not support non-zero firstInstance");
        }
        if (indexCount <= 0 || instanceCount <= 0) {
            return;
        }
        prepareDraw(p, vertexOffset);
        if (indexBuffer == null) {
            throw new IllegalStateException("No index buffer bound for indexed draw");
        }
        indexBuffer.checkUsable();
        device.gl.bindBuffer(GlConst.ELEMENT_ARRAY_BUFFER, indexBuffer.handle);
        long offset = (long) firstIndex * indexType.bytes;
        if (offset < 0 || offset > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Index offset out of range: " + offset);
        }
        device.gl.drawElementsInstanced(p.primitiveMode(), indexCount, GlConst.toGl(indexType), (int) offset, instanceCount);
    }

    @Override
    public void multiDrawIndexed(final IntBuffer drawParameters, final int instanceCount, final int firstInstance,
        final int drawCount) {
        throw new UnsupportedOperationException("WebGL2 backend does not support multiDrawDirectInterleaved");
    }

    @Override
    public void multiDrawIndexed(final PointerBuffer firstIndexOffsets, final IntBuffer indexCounts,
        final IntBuffer vertexOffsets, final int drawCount) {
        throw new UnsupportedOperationException("WebGL2 backend does not support multiDrawDirectSeparate");
    }

    @Override
    public void drawIndexedIndirect(final GpuBufferSlice commands, final int drawCount) {
        throw new UnsupportedOperationException("WebGL2 backend does not support drawIndirect");
    }

    @Override
    public <T> void drawMultipleIndexed(final Collection<Draw<T>> draws, final Collection<String> dynamicUniforms,
        final T uniformArgument) {
        ensureOpen();
        for (Draw<T> draw : draws) {
            BiConsumer<T, UniformUploader> consumer = draw.uniformUploaderConsumer();
            if (consumer != null) {
                consumer.accept(uniformArgument, uploader());
            }
            drawIndexed(draw.indexCount(), 1, draw.firstIndex(), draw.baseVertex(), 0);
        }
    }

    private UniformUploader uploader() {
        return new UniformUploader() {
            @Override
            public void setUniform(final String name, final GpuBufferSlice buffer) {
                WebGlRenderPass.this.setUniform(name, buffer);
            }

            @Override
            public void pushConstants(final ByteBuffer buffer) {
                WebGlRenderPass.this.pushConstants(buffer);
            }
        };
    }

    @Override
    public void draw(final int vertexCount, final int instanceCount, final int firstVertex, final int firstInstance) {
        ensureOpen();
        WebGlPipeline p = requirePipeline();
        if (firstInstance != 0) {
            throw new UnsupportedOperationException("WebGL2 backend does not support non-zero firstInstance");
        }
        if (vertexCount <= 0 || instanceCount <= 0) {
            return;
        }
        prepareDraw(p, 0);
        device.gl.drawArraysInstanced(p.primitiveMode(), firstVertex, vertexCount, instanceCount);
    }

    @Override
    public void multiDraw(final IntBuffer drawParameters, final int instanceCount, final int firstInstance,
        final int drawCount) {
        throw new UnsupportedOperationException("WebGL2 backend does not support multiDrawDirectInterleaved");
    }

    @Override
    public void multiDraw(final IntBuffer firstVertices, final IntBuffer vertexCounts, final int drawCount) {
        throw new UnsupportedOperationException("WebGL2 backend does not support multiDrawDirectSeparate");
    }

    @Override
    public void drawIndirect(final GpuBufferSlice commands, final int drawCount) {
        throw new UnsupportedOperationException("WebGL2 backend does not support drawIndirect");
    }

    private WebGlPipeline requirePipeline() {
        if (pipeline == null) {
            throw new IllegalStateException("No pipeline bound to render pass");
        }
        return pipeline;
    }

    private void prepareDraw(final WebGlPipeline p, final int vertexOffset) {
        if (!pipelineBound) {
            applyPipelineState(p);
            device.gl.useProgram(p.program);
            device.gl.bindVertexArray(p.vertexArray);
            pipelineBound = true;
            vertexArraysDirty = true;
            indexBufferDirty = true;
        }
        if (vertexArraysDirty || currentVertexOffset != vertexOffset) {
            currentVertexOffset = vertexOffset;
            bindVertexAttributes(p, vertexOffset);
            vertexArraysDirty = false;
        }
        if (pushConstantsDirty || uniformDirty) {
            bindUniforms(p);
            uniformDirty = false;
            pushConstantsDirty = false;
        }
    }

    private void bindVertexAttributes(final WebGlPipeline p, final int vertexOffset) {
        for (WebGlPipeline.VertexAttribute attrib : p.attributes) {
            int slot = attrib.bufferSlot;
            if (slot < 0 || slot >= vertexBuffers.length) {
                continue;
            }
            GpuBufferSlice slice = vertexBuffers[slot];
            if (slice == null) {
                throw new IllegalStateException("Vertex buffer slot " + slot + " is required by pipeline " + p.name + " but not set");
            }
            WebGlBuffer buffer = (WebGlBuffer) slice.buffer();
            buffer.checkUsable();
            int stride = p.bufferStrides[slot];
            long offset = slice.offset() + attrib.offset + (long) vertexOffset * stride;
            if (offset < 0 || offset > Integer.MAX_VALUE) {
                throw new IllegalArgumentException("Vertex attribute offset out of range: " + offset);
            }
            device.gl.bindBuffer(GlConst.ARRAY_BUFFER, buffer.handle);
            int count = GlConst.attributeCount(attrib.format);
            int type = GlConst.attributeType(attrib.format);
            if (GlConst.attributeInteger(attrib.format)) {
                device.gl.vertexAttribIPointer(attrib.location, count, type, stride, (int) offset);
            } else {
                device.gl.vertexAttribPointer(attrib.location, count, type, GlConst.attributeNormalized(attrib.format), stride,
                    (int) offset);
            }
            device.gl.vertexAttribDivisor(attrib.location, p.bufferDivisors[slot]);
        }
    }

    private void resolvePendingPushConstants(final WebGlPipeline p) {
        if (pendingPushConstants == null || p.pushConstantSize <= 0) {
            return;
        }
        int size = p.pushConstantSize;
        if (pendingPushConstants.length < size) {
            throw new IllegalArgumentException("Push constant buffer has " + pendingPushConstants.length
                + " bytes, need " + size);
        }
        byte[] sized = pendingPushConstants.length == size ? pendingPushConstants
            : java.util.Arrays.copyOf(pendingPushConstants, size);
        pushConstants = encoder.transientMemory().uploadGpu(ByteBuffer.wrap(sized),
            device.info.limits().minUniformOffsetAlignment(), 128);
        pendingPushConstants = null;
    }

    private void bindUniforms(final WebGlPipeline p) {
        resolvePendingPushConstants(p);
        if (p.pushConstantBinding >= 0 && pushConstants != null) {
            WebGlBuffer buffer = (WebGlBuffer) pushConstants.buffer();
            buffer.checkUsable();
            bindUboRange(p, p.pushConstantBinding, buffer, pushConstants.offset(), pushConstants.length(),
                p.pushConstantBlockSize);
        }
        for (WebGlPipeline.UniformBinding binding : p.uniformBindings.values()) {
            Object value = uniforms.get(binding.name);
            if (value == null) {
                continue;
            }
            switch (binding.kind) {
                case UBO -> bindUbo(binding, value);
                case SAMPLER, INPUT_ATTACHMENT -> bindTexture(binding, value);
                case TEXEL_BUFFER -> bindTexelBuffer(binding, value);
            }
        }
    }

    private void bindUbo(final WebGlPipeline.UniformBinding binding, final Object value) {
        if (!(value instanceof GpuBufferSlice slice)) {
            throw new IllegalArgumentException("Uniform buffer binding " + binding.binding + " requires a GpuBufferSlice, got " + value);
        }
        WebGlBuffer buffer = (WebGlBuffer) slice.buffer();
        buffer.checkUsable();
        bindUboRange(pipeline, binding.binding, buffer, slice.offset(), slice.length(), binding.blockDataSize);
    }

    private void bindUboRange(final WebGlPipeline p, final int binding, final WebGlBuffer buffer, final long offset,
        final long length, final int requiredSize) {
        long bindSize = Math.max(length, requiredSize);
        if (offset < 0 || bindSize > Integer.MAX_VALUE || offset + bindSize > buffer.allocatedSize) {
            throw new IllegalStateException("Uniform buffer '" + buffer.label() + "' range " + offset + "+" + bindSize
                + " exceeds allocated size " + buffer.allocatedSize + " for pipeline " + p.name);
        }
        device.gl.bindBufferRange(GlConst.UNIFORM_BUFFER, binding, buffer.handle, (int) offset, (int) bindSize);
    }

    private void bindTexture(final WebGlPipeline.UniformBinding binding, final Object value) {
        WebGlTextureView view;
        @Nullable GpuSampler sampler;
        if (value instanceof TextureViewAndSampler pair) {
            view = (WebGlTextureView) pair.view();
            sampler = pair.sampler();
            if (sampler == null) {
                throw new IllegalArgumentException("Sampler uniform " + binding.binding + " has no sampler");
            }
        } else if (value instanceof GpuTextureView textureView) {
            view = (WebGlTextureView) textureView;
            sampler = null;
        } else {
            throw new IllegalArgumentException("Texture uniform binding " + binding.binding + " has invalid value " + value);
        }
        int unit = binding.unit;
        if (view.isClosed()) {
            throw new IllegalStateException("Texture view '" + view.webGlTexture().getLabel() + "' is closed");
        }
        WebGlTexture texture = view.webGlTexture();
        device.gl.activeTexture(GlConst.TEXTURE0 + unit);
        if (texture.cubemap) {
            device.gl.bindTexture(GlConst.TEXTURE_CUBE_MAP, texture.handle);
        } else {
            device.gl.bindTexture(GlConst.TEXTURE_2D, texture.handle);
        }
        device.gl.texParameteri(texture.cubemap ? GlConst.TEXTURE_CUBE_MAP : GlConst.TEXTURE_2D,
            GlConst.TEXTURE_BASE_LEVEL, view.baseMipLevel());
        device.gl.texParameteri(texture.cubemap ? GlConst.TEXTURE_CUBE_MAP : GlConst.TEXTURE_2D,
            GlConst.TEXTURE_MAX_LEVEL, view.baseMipLevel() + view.mipLevels() - 1);
        if (sampler instanceof WebGlSampler webGlSampler) {
            webGlSampler.configureMipLevels(view.mipLevels());
            device.gl.bindSampler(unit, webGlSampler.handle);
        } else {
            device.gl.bindSampler(unit, null);
        }
    }

    private void bindTexelBuffer(final WebGlPipeline.UniformBinding binding, final Object value) {
        if (!(value instanceof GpuBufferSlice slice)) {
            throw new IllegalArgumentException("Texel buffer uniform " + binding.name + " requires a GpuBufferSlice");
        }
        if (binding.format == null) {
            throw new IllegalArgumentException("Texel buffer uniform " + binding.name + " has no format");
        }
        if (!(slice.buffer() instanceof WebGlBuffer buffer)) {
            throw new IllegalArgumentException("Texel buffer uniform " + binding.name + " was not created by the WebGL2 device");
        }
        if (slice.offset() != 0 || slice.length() != buffer.size()) {
            throw new IllegalArgumentException("Texel buffer uniform " + binding.name + " must bind the whole buffer");
        }
        buffer.checkUsable();
        WebGlTexelBuffer texel = buffer.texelTexture(binding.format);
        texel.update();
        int unit = binding.unit;
        device.gl.activeTexture(GlConst.TEXTURE0 + unit);
        device.gl.bindTexture(GlConst.TEXTURE_2D, texel.handle);
        device.gl.bindSampler(unit, null);
    }

    void finish() {
        if (closed) {
            return;
        }
        closed = true;
        device.gl.disable(GlConst.SCISSOR_TEST);
        encoder.finishRenderPass(this);
    }

    @Override
    public void close() {
        finish();
    }
}
