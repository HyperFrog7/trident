package org.teavm.classlib.java.security;

/**
 * Browser classlib mapping for java.security.Signature. Verification refuses
 * every signature and signing throws, so callers fail closed.
 */
public class TSignature {
    private final String algorithm;

    private TSignature(final String algorithm) {
        this.algorithm = algorithm;
    }

    public static TSignature getInstance(final String algorithm) throws TNoSuchAlgorithmException {
        return new TSignature(algorithm);
    }

    public String getAlgorithm() {
        return algorithm;
    }

    public void initSign(final TPrivateKey privateKey) throws TInvalidKeyException {
    }

    public void initVerify(final TPublicKey publicKey) throws TInvalidKeyException {
    }

    public void update(final byte[] data) throws TSignatureException {
    }

    public void update(final byte[] data, final int offset, final int length) throws TSignatureException {
    }

    public void update(final byte data) throws TSignatureException {
    }

    public byte[] sign() throws TSignatureException {
        throw new TSignatureException("Signing is unavailable in the browser runtime");
    }

    public boolean verify(final byte[] signature) throws TSignatureException {
        return false;
    }
}
