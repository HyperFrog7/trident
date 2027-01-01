package org.teavm.classlib.java.security;

/** Browser classlib mapping for java.security.KeyPair. */
public class TKeyPair {
    private final TPublicKey publicKey;
    private final TPrivateKey privateKey;

    public TKeyPair(final TPublicKey publicKey, final TPrivateKey privateKey) {
        this.publicKey = publicKey;
        this.privateKey = privateKey;
    }

    public TPublicKey getPublic() {
        return publicKey;
    }

    public TPrivateKey getPrivate() {
        return privateKey;
    }
}
