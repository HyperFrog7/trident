package dev.trident.web;

import dev.trident.browser.Js;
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
        ready = true;
        frame(0);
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
