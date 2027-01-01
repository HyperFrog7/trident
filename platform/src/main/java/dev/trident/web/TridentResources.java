package dev.trident.web;

import org.teavm.classlib.ResourceSupplier;
import org.teavm.classlib.ResourceSupplierContext;

/** Resources that are embedded into the wasm binary and served by WasmGCResources. */
public final class TridentResources implements ResourceSupplier {
    private static final String[] RESOURCES = {
        "version.json",
        "assets/minecraft/lang/en_us.json",
        "assets/minecraft/lang/deprecated.json",
        "com/ibm/icu/ICUConfig.properties",
        "com/ibm/icu/impl/data/icudata/root.res",
        "com/ibm/icu/impl/data/icudata/pool.res",
        "com/ibm/icu/impl/data/icudata/zoneinfo64.res",
        "com/ibm/icu/impl/data/icudata/supplementalData.res",
        "com/ibm/icu/impl/data/icudata/numberingSystems.res",
        "com/ibm/icu/impl/data/icudata/en_US.res",
        "com/ibm/icu/impl/data/icudata/en.res",
        "com/ibm/icu/impl/data/icudata/langInfo.res",
        "com/ibm/icu/impl/data/icudata/uprops.icu",
        "com/ibm/icu/impl/data/icudata/pnames.icu",
        "com/ibm/icu/impl/data/icudata/ubidi.icu"
    };

    @Override
    public String[] supplyResources(ResourceSupplierContext context) {
        return RESOURCES;
    }
}
