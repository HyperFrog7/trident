package dev.trident.webgl2;

import org.teavm.jso.JSBody;
import org.teavm.jso.typedarrays.ArrayBuffer;
import org.teavm.jso.typedarrays.Uint8Array;
import org.teavm.jso.JSObject;
import org.teavm.jso.webgl.WebGL2RenderingContext;
import org.teavm.jso.webgl.WebGLBuffer;
import org.teavm.jso.webgl.WebGLQuery;
import org.teavm.jso.webgl.WebGLTexture;
import org.teavm.jso.webgl.WebGLSync;

final class GlExt {
    private GlExt() {
    }

    @JSBody(params = { "canvas" }, script = "var attrs = { alpha: false, antialias: false, depth: true, stencil: true, preserveDrawingBuffer: false, powerPreference: 'high-performance' }; return canvas.getContext('webgl2', attrs) || canvas.getContext('webgl2');")
    static native WebGL2RenderingContext createContext(JSObject canvas);

    @JSBody(params = { "gl", "program", "blockIndex" }, script = "var size = gl.getActiveUniformBlockParameter(program, blockIndex, gl.UNIFORM_BLOCK_DATA_SIZE); return typeof size === 'number' ? size : 0;")
    static native int uniformBlockDataSize(WebGL2RenderingContext gl, org.teavm.jso.webgl.WebGLProgram program, int blockIndex);

    @JSBody(params = { "canvas" }, script = "return canvas.getContext('webgl2');")
    static native WebGL2RenderingContext context(JSObject canvas);

    @JSBody(params = { "gl", "target", "level", "x", "y", "width", "height", "format", "type", "offset" },
        script = "gl.texSubImage2D(target, level, x, y, width, height, format, type, Number(offset));")
    static native void texSubImage2DOffset(WebGL2RenderingContext gl, int target, int level, int x, int y,
        int width, int height, int format, int type, long offset);

    @JSBody(params = { "gl", "x", "y", "width", "height", "format", "type", "offset" },
        script = "gl.readPixels(x, y, width, height, format, type, Number(offset));")
    static native void readPixelsOffset(WebGL2RenderingContext gl, int x, int y, int width, int height,
        int format, int type, long offset);

    @JSBody(params = { "gl", "query", "pname" }, script = "return gl.getQueryParameter(query, pname);")
    static native double queryParameter(WebGL2RenderingContext gl, WebGLQuery query, int pname);

    @JSBody(params = { "gl", "sync", "flags", "timeout" }, script = "return gl.clientWaitSync(sync, flags, Number(timeout));")
    static native int clientWaitSync(WebGL2RenderingContext gl, WebGLSync sync, int flags, long timeout);

    @JSBody(params = { "gl", "pname" }, script = "return gl.getParameter(pname);")
    static native WebGLTexture textureParameter(WebGL2RenderingContext gl, int pname);

    @JSBody(params = { "gl", "pname" }, script = "return gl.getParameter(pname);")
    static native WebGLBuffer bufferParameter(WebGL2RenderingContext gl, int pname);

    @JSBody(params = { "gl", "query", "target" }, script = "gl.queryCounterEXT(query, target);")
    static native void queryCounterEXT(WebGL2RenderingContext gl, WebGLQuery query, int target);

    @JSBody(params = { "buffer", "offset", "length" }, script = "return new Uint8Array(buffer, offset, length);")
    static native Uint8Array uint8View(ArrayBuffer buffer, int offset, int length);
}
