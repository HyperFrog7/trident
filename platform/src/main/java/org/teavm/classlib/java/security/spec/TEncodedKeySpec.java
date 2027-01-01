package org.teavm.classlib.java.security.spec;

public abstract class TEncodedKeySpec implements TKeySpec {
    private final byte[] encoded;

    protected TEncodedKeySpec(final byte[] encodedKey) {
        this.encoded = encodedKey.clone();
    }

    public byte[] getEncoded() {
        return encoded.clone();
    }

    public abstract String getFormat();
}
