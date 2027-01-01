package org.teavm.classlib.java.security;

import java.security.spec.KeySpec;

/**
 * Browser classlib mapping for java.security.KeyFactory. Key decoding is not
 * available in the browser runtime, so parsing throws instead of returning a
 * half-valid key.
 */
public class TKeyFactory {
    private final String algorithm;

    private TKeyFactory(final String algorithm) {
        this.algorithm = algorithm;
    }

    public static TKeyFactory getInstance(final String algorithm) throws TNoSuchAlgorithmException {
        return new TKeyFactory(algorithm);
    }

    public String getAlgorithm() {
        return algorithm;
    }

    public TPublicKey generatePublic(final KeySpec keySpec) throws TInvalidKeySpecException {
        throw new TInvalidKeySpecException("Public key decoding is unavailable in the browser runtime");
    }

    public TPrivateKey generatePrivate(final KeySpec keySpec) throws TInvalidKeySpecException {
        throw new TInvalidKeySpecException("Private key decoding is unavailable in the browser runtime");
    }
}
