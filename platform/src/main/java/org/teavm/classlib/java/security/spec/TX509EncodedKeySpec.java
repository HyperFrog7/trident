package org.teavm.classlib.java.security.spec;

public class TX509EncodedKeySpec extends TEncodedKeySpec {
    public TX509EncodedKeySpec(final byte[] encodedKey) {
        super(encodedKey);
    }

    @Override
    public String getFormat() {
        return "X.509";
    }
}
