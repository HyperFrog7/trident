package org.teavm.classlib.java.lang;

/** Minimal browser classlib mapping for java.lang.Module. */
public final class TModule {
    private final String name;
    private final TModuleLayer layer;

    TModule(String name, TModuleLayer layer) {
        this.name = name;
        this.layer = layer;
    }

    public String getName() {
        return name;
    }

    public boolean isNamed() {
        return true;
    }

    public TModuleLayer getLayer() {
        return layer;
    }

    public ClassLoader getClassLoader() {
        return ClassLoader.getSystemClassLoader();
    }

    public boolean isExported(String pn) {
        return true;
    }

    public boolean canRead(TModule other) {
        return true;
    }

    @Override
    public String toString() {
        return name;
    }
}
