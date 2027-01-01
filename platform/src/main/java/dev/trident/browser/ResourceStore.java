package dev.trident.browser;

import org.teavm.jso.JSBody;

/** Reads packed vanilla resources exposed by trident-pack.js. */
public final class ResourceStore {
    private ResourceStore() {
    }

    @JSBody(params = { "path" }, script = "return globalThis.__tridentPackGet ? globalThis.__tridentPackGet(path) : null;")
    public static native String get(String path);

    @JSBody(params = { "path" }, script = "return !!(globalThis.__tridentPackHas && globalThis.__tridentPackHas(path));")
    public static native boolean has(String path);

    @JSBody(params = { "prefix" }, script = "return globalThis.__tridentPackList ? globalThis.__tridentPackList(prefix) : '';")
    public static native String list(String prefix);

    @JSBody(params = { "typeDir" }, script = "return globalThis.__tridentPackNamespaces ? globalThis.__tridentPackNamespaces(typeDir) : '';")
    public static native String namespaces(String typeDir);
}
