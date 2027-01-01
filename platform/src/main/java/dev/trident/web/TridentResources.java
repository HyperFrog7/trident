package dev.trident.web;

import org.teavm.classlib.ResourceSupplier;
import org.teavm.classlib.ResourceSupplierContext;

/** Resources that are embedded into the wasm binary and served by WasmGCResources. */
public final class TridentResources implements ResourceSupplier {
    private static final String[] RESOURCES = {
        "version.json",
        "assets/minecraft/lang/en_us.json",
        "assets/minecraft/lang/deprecated.json"
    };

    @Override
    public String[] supplyResources(ResourceSupplierContext context) {
        return RESOURCES;
    }
}
