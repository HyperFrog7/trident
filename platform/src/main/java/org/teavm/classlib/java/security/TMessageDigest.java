package org.teavm.classlib.java.security;

/** Browser classlib mapping for the constant-time helper on java.security.MessageDigest. */
public class TMessageDigest {
    protected TMessageDigest() {
    }

    public static boolean isEqual(final byte[] digesta, final byte[] digestb) {
        if (digesta == null || digestb == null) {
            return false;
        }
        if (digesta.length != digestb.length) {
            return false;
        }
        int result = 0;
        for (int i = 0; i < digesta.length; i++) {
            result |= digesta[i] ^ digestb[i];
        }
        return result == 0;
    }
}
