package dev.trident.browser;

import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;

public final class Js {
    private Js() {
    }

    @JSBody(params = { "message" }, script = "console.log(message);")
    public static native void log(String message);

    @JSBody(params = { "message" }, script = "console.error(message);")
    public static native void error(String message);

    @JSBody(script = "return globalThis;")
    public static native JSObject global();

    @JSBody(script = "return globalThis.document;")
    public static native JSObject document();

    @JSBody(script = "return document.body;")
    public static native JSObject documentBody();

    @JSBody(params = { "id" }, script = "return document.getElementById(id);")
    public static native JSObject elementById(String id);

    @JSBody(params = { "name" }, script = "return new URLSearchParams(globalThis.location.search).get(name);")
    public static native String queryParam(String name);

    @JSBody(params = { "tag" }, script = "return document.createElement(tag);")
    public static native JSObject createElement(String tag);

    @JSBody(params = { "object", "property", "value" }, script = "object[property] = value;")
    public static native void set(JSObject object, String property, String value);

    @JSBody(params = { "object", "property", "value" }, script = "object[property] = value;")
    public static native void setObject(JSObject object, String property, JSObject value);

    @JSBody(params = { "parent", "child" }, script = "parent.appendChild(child);")
    public static native void appendChild(JSObject parent, JSObject child);

    @JSBody(params = { "object" }, script = "return object == null || object === undefined;")
    public static native boolean isNull(JSObject object);

    @JSBody(params = { "object", "property", "value" }, script = "object[property] = value;")
    public static native void setNumber(JSObject object, String property, double value);

    @JSBody(params = { "object", "property" }, script = "return object[property];")
    public static native double getNumber(JSObject object, String property);

    @JSBody(params = { "object", "property" }, script = "return object[property];")
    public static native String getString(JSObject object, String property);

    @JSBody(params = { "object", "method" }, script = "return object[method]();")
    public static native JSObject call(JSObject object, String method);

    @JSBody(params = { "object", "method", "a" }, script = "return object[method](a);")
    public static native JSObject call(JSObject object, String method, String a);

    @JSBody(params = { "object", "method", "a" }, script = "return object[method](a);")
    public static native JSObject call(JSObject object, String method, double a);

    @JSBody(params = { "object", "method", "a", "b" }, script = "return object[method](a, b);")
    public static native JSObject call(JSObject object, String method, double a, double b);

    @JSBody(params = { "object", "method", "a", "b", "c", "d" }, script = "return object[method](a, b, c, d);")
    public static native JSObject call(JSObject object, String method, double a, double b, double c, double d);

    @JSBody(script = "return performance.now();")
    public static native double now();

    @JSBody(params = { "id" }, script = "return globalThis.__tridentBuffers && globalThis.__tridentBuffers[id];")
    public static native JSObject buffer(long id);

    @JSBody(params = { "id", "buffer" }, script = "globalThis.__tridentBuffers[id] = buffer;")
    public static native void registerBuffer(long id, JSObject buffer);
}
