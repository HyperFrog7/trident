package org.teavm.classlib.java.security.spec;

public class TPKCS8EncodedKeySpec extends TEncodedKeySpec {
    public TPKCS8EncodedKeySpec(final byte[] encodedKey) {
        super(encodedKey);
    }

    @Override
    public String getFormat() {
        return "PKCS#8";
    }
}
