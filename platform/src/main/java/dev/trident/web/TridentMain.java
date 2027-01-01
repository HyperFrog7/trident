package dev.trident.web;

import dev.trident.browser.Js;
import dev.trident.webgl2.WebGl2Diagnostics;
import com.mojang.renderpearl.api.device.GpuBackend;
import com.mojang.renderpearl.api.device.GpuDebugOptions;
import com.mojang.renderpearl.api.device.GpuDevice;
import net.minecraft.client.PreferredGraphicsApi;
import org.teavm.jso.JSExport;
import org.teavm.jso.JSObject;

public final class TridentMain {
    private static JSObject canvas;
    private static JSObject gl;
    private static boolean ready;

    private TridentMain() {
    }

    public static void main(String[] args) {
        Js.log("Trident web runtime starting");
        canvas = Js.elementById("trident-canvas");
        if (Js.isNull(canvas)) {
            canvas = Js.createElement("canvas");
            Js.set(canvas, "id", "trident-canvas");
            Js.appendChild(documentBody(), canvas);
        }
        Js.setNumber(canvas, "width", 1280);
        Js.setNumber(canvas, "height", 720);
        String[] names = { "webgl2", "webgl", "experimental-webgl" };
        for (String name : names) {
            gl = Js.call(canvas, "getContext", name);
            if (gl != null) {
                Js.log("Acquired context: " + name);
                break;
            }
        }
        if (Js.isNull(gl)) {
            Js.error("WebGL2 is unavailable");
            return;
        }
        Js.call(gl, "viewport", 0, 0, 1280, 720);
        Js.call(gl, "clearColor", 0.08, 0.36, 0.22, 1.0);
        Js.call(gl, "clear", 16384.0);
        try {
            GpuBackend backend = PreferredGraphicsApi.DEFAULT.getBackendsToTry()[0];
            Js.log("Selected backend: " + backend.getName());
            backend.loadLibrary();
            backend.createWindow("Minecraft 26.4.1", 1280, 720, 0L);
            GpuDevice device = backend.createDevice("trident", 1, new GpuDebugOptions(0, true, false, false, false));
            String diagnostic = WebGl2Diagnostics.drawToTexture(device);
            Js.log("RenderPearl WebGL2 diagnostic: " + diagnostic);
            Js.set(glStatus(), "diagnostic", diagnostic);
        } catch (Throwable throwable) {
            Js.error("RenderPearl WebGL2 backend failed: " + throwable);
            Js.set(glStatus(), "diagnostic", "exception: " + throwable);
        }
        ready = true;
        frame(0);
    }

    private static JSObject glStatus() {
        return Js.call(Js.global(), "getTridentStatus");
    }

    private static JSObject documentBody() {
        JSObject doc = Js.document();
        return Js.call(doc, "getElementById", "root");
    }

    private static void frame(double timeSeconds) {
        tridentFrame(timeSeconds);
    }

    @JSExport
    public static void tridentFrame(double timeSeconds) {
        if (!ready || gl == null) {
            return;
        }
        double pulse = 0.5 + 0.5 * Math.sin(timeSeconds);
        Js.call(gl, "clearColor", 0.08, 0.36, 0.22 + 0.08 * pulse, 1.0);
        Js.call(gl, "clear", 16384.0);
        Js.setNumber(Js.global(), "__tridentFrameTime", timeSeconds);
    }
}
