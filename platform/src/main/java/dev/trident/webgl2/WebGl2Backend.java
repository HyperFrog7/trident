package dev.trident.webgl2;

import com.mojang.renderpearl.api.device.BackendCreationException;
import com.mojang.renderpearl.api.device.GpuBackend;
import com.mojang.renderpearl.api.device.GpuDebugOptions;
import com.mojang.renderpearl.api.device.GpuDevice;
import dev.trident.browser.Js;
import org.jspecify.annotations.Nullable;
import org.teavm.jso.JSObject;
import org.teavm.jso.webgl.WebGL2RenderingContext;

public final class WebGl2Backend implements GpuBackend {
    private @Nullable JSObject canvas;
    private @Nullable WebGL2RenderingContext gl;
    private int width = 1280;
    private int height = 720;

    public WebGl2Backend() {
    }

    public WebGl2Backend(final JSObject canvas) {
        this.canvas = canvas;
    }

    private @Nullable JSObject ensureCanvas() {
        if (canvas != null) {
            return canvas;
        }
        JSObject existing = Js.elementById("trident-canvas");
        if (Js.isNull(existing)) {
            existing = Js.createElement("canvas");
            Js.set(existing, "id", "trident-canvas");
            Js.appendChild(Js.documentBody(), existing);
        }
        canvas = existing;
        return canvas;
    }

    @Override
    public String getName() {
        return "WebGL2";
    }

    @Override
    public void loadLibrary() throws BackendCreationException {
        if (gl == null) {
            JSObject surface = ensureCanvas();
            if (Js.isNull(surface)) {
                throw new BackendCreationException("WebGL2 canvas is unavailable", BackendCreationException.Reason.OPENGL_MISSING);
            }
            JSObject context = GlExt.createContext(surface);
            if (Js.isNull(context)) {
                throw new BackendCreationException("WebGL2 is unavailable in this browser", BackendCreationException.Reason.OPENGL_MISSING);
            }
            gl = (WebGL2RenderingContext) context;
        }
    }

    @Override
    public void unloadLibrary() {
    }

    @Override
    public long createWindow(@Nullable final String title, final int width, final int height, final long flags) {
        this.width = width;
        this.height = height;
        JSObject surface = ensureCanvas();
        if (!Js.isNull(surface)) {
            Js.setNumber(surface, "width", width);
            Js.setNumber(surface, "height", height);
        }
        return 1L;
    }

    @Override
    public GpuDevice createDevice(final String applicationName, final int applicationVersion, final GpuDebugOptions debugOptions)
        throws BackendCreationException {
        if (gl == null) {
            loadLibrary();
        }
        if (gl == null) {
            throw new BackendCreationException("WebGL2 context is unavailable", BackendCreationException.Reason.OTHER);
        }
        return new WebGlDevice(gl);
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }
}
