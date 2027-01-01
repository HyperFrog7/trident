package org.teavm.classlib.java.net;

/** Browser classlib mapping for java.net.IDN; IDN conversion is not available. */
public final class TIDN {
    private TIDN() {
    }

    public static String toASCII(String input, int flag) {
        if (input == null) {
            throw new NullPointerException();
        }
        return input;
    }

    public static String toASCII(String input) {
        return toASCII(input, 0);
    }

    public static String toUnicode(String input, int flag) {
        return input;
    }

    public static String toUnicode(String input) {
        return toUnicode(input, 0);
    }
}
