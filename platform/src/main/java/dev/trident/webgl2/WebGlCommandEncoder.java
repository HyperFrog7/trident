package dev.trident.webgl2;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.buffers.TransientMemory;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.GpuFence;
import com.mojang.renderpearl.api.commands.GpuQueryPool;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import org.joml.Vector4fc;
import org.jspecify.annotations.Nullable;
import org.teavm.jso.typedarrays.Uint8Array;
import org.teavm.jso.webgl.WebGLFramebuffer;

final class WebGlCommandEncoder implements CommandEncoder {
    private final WebGlDevice device;
    private final WebGlTransientMemory transientMemory;
    private @Nullable WebGlRenderPass activeRenderPass;
    private boolean closed;

    WebGlCommandEncoder(final WebGlDevice device) {
        this.device = device;
        this.transientMemory = new WebGlTransientMemory(device, this);
    }

    WebGlDevice device() {
        return device;
    }

    void close() {
        if (!closed) {
            closed = true;
            transientMemory.close();
        }
    }

    void flushCommands() {
        device.gl.flush();
    }

    @Override
    public void submit() {
        device.gl.flush();
        transientMemory.endFrame();
    }

    @Override
    public TransientMemory transientMemory() {
        return transientMemory;
    }

    @Override
    public RenderPass createRenderPass(final RenderPassDescriptor descriptor) {
        if (activeRenderPass != null) {
            throw new IllegalStateException("Close the existing render pass before creating a new one");
        }
        if (descriptor.attachments().size() != descriptor.layout().attachmentFormats().size()) {
            throw new IllegalArgumentException("Attachment count does not match RenderPassLayout");
        }
        if (descriptor.attachments().isEmpty()) {
            throw new IllegalArgumentException("Render pass needs at least one attachment");
        }
        int width = descriptor.attachments().get(0).textureView().getWidth(0);
        int height = descriptor.attachments().get(0).textureView().getHeight(0);
        for (int i = 0; i < descriptor.attachments().size(); i++) {
            RenderPassDescriptor.Attachment attachment = descriptor.attachments().get(i);
            GpuTexture texture = attachment.textureView().texture();
            if (texture.getFormat() != descriptor.layout().attachmentFormats().get(i)) {
                throw new IllegalArgumentException("Attachment " + i + " format does not match layout");
            }
            if ((texture.usage() & GpuTexture.USAGE_RENDER_ATTACHMENT) == 0) {
                throw new IllegalStateException("Attachment " + i + " must have USAGE_RENDER_ATTACHMENT");
            }
            if (attachment.textureView().getWidth(0) != width || attachment.textureView().getHeight(0) != height) {
                throw new IllegalArgumentException("Attachment " + i + " size does not match render pass size");
            }
        }
        RenderPass.RenderArea area = descriptor.renderArea();
        if (area.x() < 0 || area.y() < 0 || area.x() + area.width() > width || area.y() + area.height() > height) {
            throw new IllegalArgumentException("Render area " + area + " is out of bounds for " + width + "x" + height);
        }
        WebGlRenderPass pass = new WebGlRenderPass(this, device, descriptor);
        activeRenderPass = pass;
        pass.begin();
        return pass;
    }

    void finishRenderPass(final WebGlRenderPass pass) {
        if (activeRenderPass != pass) {
            throw new IllegalStateException("Render pass is not active");
        }
        activeRenderPass = null;
        device.gl.bindFramebuffer(GlConst.FRAMEBUFFER, null);
    }

    @Override
    public void clearColorTexture(final GpuTexture colorTexture, final Vector4fc clearColor) {
        ensureNoRenderPass();
        WebGlTexture texture = (WebGlTexture) colorTexture;
        device.gl.disable(GlConst.SCISSOR_TEST);
        device.gl.colorMask(true, true, true, true);
        device.gl.clearColor(clearColor.x(), clearColor.y(), clearColor.z(), clearColor.w());
        for (int mip = 0; mip < texture.getMipLevels(); mip++) {
            WebGLFramebuffer framebuffer = device.rawTextureFramebuffer(texture, mip, true, false, false);
            device.gl.bindFramebuffer(GlConst.FRAMEBUFFER, framebuffer);
            device.gl.drawBuffers(new int[] { GlConst.COLOR_ATTACHMENT0 });
            device.gl.clear(GlConst.COLOR_BUFFER_BIT);
        }
        device.gl.bindFramebuffer(GlConst.FRAMEBUFFER, null);
    }

    @Override
    public void clearColorAndDepthTextures(final GpuTexture colorTexture, final Vector4fc clearColor,
        final GpuTexture depthTexture, final double clearDepth) {
        ensureNoRenderPass();
        clearColorTexture(colorTexture, clearColor);
        clearDepthTexture(depthTexture, clearDepth);
    }

    @Override
    public void clearDepthTexture(final GpuTexture depthTexture, final double clearDepth) {
        ensureNoRenderPass();
        WebGlTexture texture = (WebGlTexture) depthTexture;
        GlConst.FormatInfo info = GlConst.formatInfo(texture.getFormat());
        device.gl.disable(GlConst.SCISSOR_TEST);
        device.gl.depthMask(true);
        device.gl.clearDepth((float) clearDepth);
        for (int mip = 0; mip < texture.getMipLevels(); mip++) {
            WebGLFramebuffer framebuffer = device.rawTextureFramebuffer(texture, mip, false, info.depth, info.stencil);
            device.gl.bindFramebuffer(GlConst.FRAMEBUFFER, framebuffer);
            device.gl.drawBuffers(new int[] { GlConst.NONE });
            device.gl.clear(GlConst.DEPTH_BUFFER_BIT);
        }
        device.gl.bindFramebuffer(GlConst.FRAMEBUFFER, null);
    }

    @Override
    public void clearStencilTexture(final GpuTexture stencilTexture, final byte clearStencil) {
        ensureNoRenderPass();
        WebGlTexture texture = (WebGlTexture) stencilTexture;
        GlConst.FormatInfo info = GlConst.formatInfo(texture.getFormat());
        device.gl.disable(GlConst.SCISSOR_TEST);
        device.gl.stencilMask(-1);
        device.gl.clearStencil(clearStencil & 0xFF);
        for (int mip = 0; mip < texture.getMipLevels(); mip++) {
            WebGLFramebuffer framebuffer = device.rawTextureFramebuffer(texture, mip, false, info.depth, info.stencil);
            device.gl.bindFramebuffer(GlConst.FRAMEBUFFER, framebuffer);
            device.gl.drawBuffers(new int[] { GlConst.NONE });
            device.gl.clear(GlConst.STENCIL_BUFFER_BIT);
        }
        device.gl.bindFramebuffer(GlConst.FRAMEBUFFER, null);
    }

    @Override
    public void writeToBuffer(final GpuBufferSlice destination, final ByteBuffer data) {
        ensureNoRenderPass();
        WebGlBuffer buffer = (WebGlBuffer) destination.buffer();
        buffer.checkUsable();
        if (data.remaining() > destination.length()) {
            throw new IllegalArgumentException("Write exceeds destination slice length");
        }
        device.gl.bindBuffer(buffer.target, buffer.handle);
        device.gl.bufferSubData(buffer.target, (int) destination.offset(), GlBuffers.view(data));
        buffer.markDirty(destination.offset(), data.remaining());
    }

    @Override
    public void copyToBuffer(final GpuBufferSlice source, final GpuBufferSlice target) {
        ensureNoRenderPass();
        if (source.length() != target.length()) {
            throw new IllegalArgumentException("Source and target slices must have the same size");
        }
        WebGlBuffer sourceBuffer = (WebGlBuffer) source.buffer();
        WebGlBuffer targetBuffer = (WebGlBuffer) target.buffer();
        sourceBuffer.checkUsable();
        targetBuffer.checkUsable();
        long sourceOffset = source.offset();
        long targetOffset = target.offset();
        long length = source.length();
        if (sourceOffset < 0 || targetOffset < 0 || length > Integer.MAX_VALUE
                || sourceOffset + length > sourceBuffer.size() || targetOffset + length > targetBuffer.size()) {
            throw new IllegalArgumentException("Buffer copy range out of bounds");
        }
        // WebGL2 classifies a buffer as element or non-element on first bind and
        // forbids copyBufferSubData across the two classes, so index uploads go
        // through the CPU read/write path instead.
        if (sourceBuffer.target == GlConst.ELEMENT_ARRAY_BUFFER || targetBuffer.target == GlConst.ELEMENT_ARRAY_BUFFER) {
            Uint8Array bytes = Uint8Array.create((int) length);
            device.gl.bindBuffer(sourceBuffer.target, sourceBuffer.handle);
            device.gl.getBufferSubData(sourceBuffer.target, (int) sourceOffset, bytes);
            device.gl.bindBuffer(targetBuffer.target, targetBuffer.handle);
            device.gl.bufferSubData(targetBuffer.target, (int) targetOffset, bytes);
        } else {
            device.gl.bindBuffer(GlConst.COPY_READ_BUFFER, sourceBuffer.handle);
            device.gl.bindBuffer(GlConst.COPY_WRITE_BUFFER, targetBuffer.handle);
            device.gl.copyBufferSubData(GlConst.COPY_READ_BUFFER, GlConst.COPY_WRITE_BUFFER, (int) sourceOffset,
                (int) targetOffset, (int) length);
            device.gl.bindBuffer(GlConst.COPY_READ_BUFFER, null);
            device.gl.bindBuffer(GlConst.COPY_WRITE_BUFFER, null);
        }
        targetBuffer.markDirty(targetOffset, length);
    }

    @Override
    public void writeToTexture(final GpuTexture destination, final ByteBuffer source, final int mipLevel,
        final int depthOrLayer, final int destX, final int destY, final int width, final int height) {
        ensureNoRenderPass();
        WebGlTexture texture = (WebGlTexture) destination;
        GlConst.FormatInfo info = GlConst.formatInfo(texture.getFormat());
        if (mipLevel < 0 || mipLevel >= texture.getMipLevels()) {
            throw new IllegalArgumentException("Invalid mip level " + mipLevel);
        }
        if ((long) width * height * texture.getFormat().blockSize() > source.remaining()) {
            throw new IllegalArgumentException("Texture upload would overrun source buffer");
        }
        device.drainErrors();
        int target = texture.cubemap ? GlConst.CUBEMAP_TARGETS[depthOrLayer % 6] : GlConst.TEXTURE_2D;
        device.gl.bindTexture(texture.cubemap ? GlConst.TEXTURE_CUBE_MAP : GlConst.TEXTURE_2D, texture.handle);
        device.gl.pixelStorei(GlConst.UNPACK_ALIGNMENT, Math.max(1, texture.getFormat().byteAlignment()));
        device.gl.pixelStorei(GlConst.UNPACK_ROW_LENGTH, width);
        device.gl.pixelStorei(GlConst.UNPACK_SKIP_PIXELS, 0);
        device.gl.pixelStorei(GlConst.UNPACK_SKIP_ROWS, 0);
        device.gl.pixelStorei(GlConst.UNPACK_IMAGE_HEIGHT, 0);
        device.gl.texSubImage2D(target, mipLevel, destX, destY, width, height, info.format, info.type,
            GlBuffers.view(source));
        int error = device.gl.getError();
        if (error != 0) {
            throw new IllegalStateException("writeToTexture failed for " + texture.getLabel() + " (GL error " + error + ")");
        }
    }

    @Override
    public void copyBufferToTexture(final GpuBufferSlice source, final int sourceX, final int sourceY,
        final int sourceWidth, final int sourceHeight, final GpuTexture destination, final int destinationX,
        final int destinationY, final int copyWidth, final int copyHeight, final int mipLevel, final int arrayLayer) {
        ensureNoRenderPass();
        WebGlTexture texture = (WebGlTexture) destination;
        WebGlBuffer buffer = (WebGlBuffer) source.buffer();
        buffer.checkUsable();
        device.drainErrors();
        GlConst.FormatInfo info = GlConst.formatInfo(texture.getFormat());
        int target = texture.cubemap ? GlConst.CUBEMAP_TARGETS[arrayLayer % 6] : GlConst.TEXTURE_2D;
        device.gl.bindTexture(texture.cubemap ? GlConst.TEXTURE_CUBE_MAP : GlConst.TEXTURE_2D, texture.handle);
        device.gl.bindBuffer(GlConst.PIXEL_UNPACK_BUFFER, buffer.handle);
        device.gl.pixelStorei(GlConst.UNPACK_ALIGNMENT, Math.max(1, texture.getFormat().byteAlignment()));
        device.gl.pixelStorei(GlConst.UNPACK_ROW_LENGTH, sourceWidth);
        device.gl.pixelStorei(GlConst.UNPACK_SKIP_PIXELS, 0);
        device.gl.pixelStorei(GlConst.UNPACK_SKIP_ROWS, 0);
        long skipBytes = ((long) sourceX + (long) sourceY * sourceWidth) * texture.getFormat().blockSize();
        GlExt.texSubImage2DOffset(device.gl, target, mipLevel, destinationX, destinationY, copyWidth, copyHeight,
            info.format, info.type, source.offset() + skipBytes);
        device.gl.bindBuffer(GlConst.PIXEL_UNPACK_BUFFER, null);
        int error = device.gl.getError();
        if (error != 0) {
            throw new IllegalStateException("copyBufferToTexture failed for " + texture.getLabel() + " (GL error " + error + ")");
        }
    }

    @Override
    public void copyTextureToBuffer(final GpuTexture source, final GpuBuffer destination, final long offset,
        final int mipLevel, final int x, final int y, final int width, final int height) {
        ensureNoRenderPass();
        WebGlTexture texture = (WebGlTexture) source;
        WebGlBuffer buffer = (WebGlBuffer) destination;
        buffer.checkUsable();
        device.drainErrors();
        GlConst.FormatInfo info = GlConst.formatInfo(texture.getFormat());
        WebGLFramebuffer framebuffer = device.rawTextureFramebuffer(texture, mipLevel, texture.getFormat().hasColorAspect(),
            texture.getFormat().hasDepthAspect(), texture.getFormat().hasStencilAspect());
        checkGl("fbo " + texture.getLabel());
        device.gl.bindFramebuffer(GlConst.READ_FRAMEBUFFER, framebuffer);
        checkGl("bind read fbo " + texture.getLabel());
        device.gl.bindBuffer(GlConst.PIXEL_PACK_BUFFER, buffer.handle);
        checkGl("bind pbo " + texture.getLabel());
        device.gl.pixelStorei(GlConst.PACK_ALIGNMENT, Math.max(1, texture.getFormat().byteAlignment()));
        device.gl.pixelStorei(GlConst.PACK_ROW_LENGTH, 0);
        device.gl.pixelStorei(GlConst.PACK_SKIP_PIXELS, 0);
        device.gl.pixelStorei(GlConst.PACK_SKIP_ROWS, 0);
        checkGl("pack params " + texture.getLabel());
        GlExt.readPixelsOffset(device.gl, x, y, width, height, info.format, info.type, offset);
        checkGl("readPixels " + texture.getLabel() + " format=" + info.format + " type=" + info.type);
        device.gl.bindBuffer(GlConst.PIXEL_PACK_BUFFER, null);
        device.gl.bindFramebuffer(GlConst.READ_FRAMEBUFFER, null);
        int error = device.gl.getError();
        if (error != 0) {
            throw new IllegalStateException("copyTextureToBuffer failed for " + texture.getLabel() + " (GL error " + error + ")");
        }
    }

    @Override
    public void copyTextureToBuffer(final GpuTexture source, final GpuBuffer destination, final long offset,
        final int mipLevel) {
        copyTextureToBuffer(source, destination, offset, mipLevel, 0, 0, source.getWidth(mipLevel), source.getHeight(mipLevel));
    }

    @Override
    public void copyTextureToTexture(final GpuTexture source, final GpuTexture destination, final int mipLevel,
        final int destX, final int destY, final int sourceX, final int sourceY, final int width, final int height) {
        ensureNoRenderPass();
        device.drainErrors();
        WebGlTexture src = (WebGlTexture) source;
        WebGlTexture dst = (WebGlTexture) destination;
        WebGLFramebuffer readFbo = device.rawTextureFramebuffer(src, mipLevel, src.getFormat().hasColorAspect(),
            src.getFormat().hasDepthAspect(), src.getFormat().hasStencilAspect());
        WebGLFramebuffer drawFbo = device.rawTextureFramebuffer(dst, mipLevel, dst.getFormat().hasColorAspect(),
            dst.getFormat().hasDepthAspect(), dst.getFormat().hasStencilAspect());
        device.gl.disable(GlConst.SCISSOR_TEST);
        device.gl.bindFramebuffer(GlConst.READ_FRAMEBUFFER, readFbo);
        device.gl.bindFramebuffer(GlConst.DRAW_FRAMEBUFFER, drawFbo);
        int mask = 0;
        if (src.getFormat().hasColorAspect()) {
            mask |= GlConst.COLOR_BUFFER_BIT;
        }
        if (src.getFormat().hasDepthAspect()) {
            mask |= GlConst.DEPTH_BUFFER_BIT;
        }
        if (src.getFormat().hasStencilAspect()) {
            mask |= GlConst.STENCIL_BUFFER_BIT;
        }
        device.gl.blitFramebuffer(sourceX, sourceY, sourceX + width, sourceY + height, destX, destY,
            destX + width, destY + height, mask, GlConst.NEAREST);
        device.gl.bindFramebuffer(GlConst.FRAMEBUFFER, null);
        int error = device.gl.getError();
        if (error != 0) {
            throw new IllegalStateException("copyTextureToTexture failed (GL error " + error + ")");
        }
    }

    @Override
    public GpuFence createFence() {
        return new WebGlFence(device);
    }

    @Override
    public void writeTimestamp(final GpuQueryPool pool, final int index) {
        if (pool instanceof WebGlQueryPool webGlPool) {
            webGlPool.writeTimestamp(index);
        }
    }

    private void checkGl(final String step) {
        int error = device.gl.getError();
        if (error != 0) {
            throw new IllegalStateException("copyTextureToBuffer failed at " + step + " (GL error " + error + ")");
        }
    }

    private void ensureNoRenderPass() {
        if (activeRenderPass != null) {
            throw new IllegalStateException("Close the existing render pass before encoding other commands");
        }
    }
}
