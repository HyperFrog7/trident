package org.teavm.classlib.java.net;

/** Browser classlib mapping for java.net.StandardProtocolFamily. */
public final class TStandardProtocolFamily implements java.net.ProtocolFamily {
    public static final TStandardProtocolFamily INET = new TStandardProtocolFamily("INET", 0);
    public static final TStandardProtocolFamily INET6 = new TStandardProtocolFamily("INET6", 1);
    public static final TStandardProtocolFamily UNIX = new TStandardProtocolFamily("UNIX", 2);

    private static final TStandardProtocolFamily[] VALUES = { INET, INET6, UNIX };

    private final String name;
    private final int ordinal;

    private TStandardProtocolFamily(String name, int ordinal) {
        this.name = name;
        this.ordinal = ordinal;
    }

    public static TStandardProtocolFamily[] values() {
        return VALUES.clone();
    }

    public static TStandardProtocolFamily valueOf(String name) {
        for (TStandardProtocolFamily family : VALUES) {
            if (family.name.equals(name)) {
                return family;
            }
        }
        throw new IllegalArgumentException("No enum constant " + name);
    }

    public String name() {
        return name;
    }

    public int ordinal() {
        return ordinal;
    }

    @Override
    public String toString() {
        return name;
    }
}
