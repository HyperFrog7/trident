package org.teavm.classlib.java.lang.reflect;

/** Browser classlib mapping for java.lang.reflect.AccessFlag. */
public enum TAccessFlag {
    PUBLIC(0x0001),
    PRIVATE(0x0002),
    PROTECTED(0x0004),
    STATIC(0x0008),
    FINAL(0x0010),
    SYNCHRONIZED(0x0020),
    VOLATILE(0x0040),
    TRANSIENT(0x0080),
    NATIVE(0x0100),
    INTERFACE(0x0200),
    ABSTRACT(0x0400),
    STRICT(0x0800),
    SYNTHETIC(0x1000),
    ANNOTATION(0x2000),
    ENUM(0x4000),
    MANDATED(0x8000),
    MODULE(0x8000),
    OPEN(0x0020),
    TRANSITIVE(0x0020),
    STATIC_PHASE(0x0040),
    BRIDGE(0x0040),
    VARARGS(0x0080);

    private final int mask;

    TAccessFlag(int mask) {
        this.mask = mask;
    }

    public int mask() {
        return mask;
    }

    public static java.util.Set<TAccessFlag> maskToAccessFlags(int mask, TAccessFlag.Location location) {
        java.util.EnumSet<TAccessFlag> flags = java.util.EnumSet.noneOf(TAccessFlag.class);
        for (TAccessFlag flag : values()) {
            if ((mask & flag.mask) != 0) {
                flags.add(flag);
            }
        }
        return flags;
    }

    public enum Location {
        CLASS, FIELD, METHOD, INNER_CLASS, CONSTRUCTOR, MODULE, PARAMETER
    }
}
