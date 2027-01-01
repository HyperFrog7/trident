package org.teavm.classlib.java.security;

import java.security.spec.AlgorithmParameterSpec;

/** Browser classlib mapping for java.security.KeyPairGenerator. */
public class TKeyPairGenerator {
    private final String algorithm;

    private TKeyPairGenerator(final String algorithm) {
        this.algorithm = algorithm;
    }

    public static TKeyPairGenerator getInstance(final String algorithm) throws TNoSuchAlgorithmException {
        return new TKeyPairGenerator(algorithm);
    }

    public String getAlgorithm() {
        return algorithm;
    }

    public void initialize(final int keySize) {
    }

    public void initialize(final AlgorithmParameterSpec params) {
    }

    public void initialize(final AlgorithmParameterSpec params, final java.security.SecureRandom random) {
    }

    public void initialize(final int keySize, final java.security.SecureRandom random) {
    }

    public TKeyPair generateKeyPair() {
        throw new UnsupportedOperationException("Key generation is unavailable in the browser runtime");
    }
}
