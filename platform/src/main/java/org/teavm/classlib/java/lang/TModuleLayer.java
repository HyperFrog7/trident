package org.teavm.classlib.java.lang;

import java.util.Collections;
import java.util.Optional;
import java.util.Set;

/** Minimal browser classlib mapping for java.lang.ModuleLayer. */
public final class TModuleLayer {
    private static final TModuleLayer BOOT = new TModuleLayer();
    private final TModule baseModule = new TModule("java.base", this);

    private TModuleLayer() {
    }

    public static TModuleLayer boot() {
        return BOOT;
    }

    public static TModuleLayer empty() {
        return BOOT;
    }

    public Optional<TModule> findModule(String name) {
        if ("java.base".equals(name) || "java.logging".equals(name) || "java.xml".equals(name)) {
            return Optional.of("java.base".equals(name) ? baseModule : new TModule(name, this));
        }
        return Optional.empty();
    }

    public Set<TModule> modules() {
        return Collections.singleton(baseModule);
    }

    public TModuleLayer configuration() {
        return this;
    }
}
