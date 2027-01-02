package org.teavm.classlib.java.security;

import java.security.SecureRandom;
import java.security.spec.AlgorithmParameterSpec;
import java.security.spec.NamedParameterSpec;

/**
 * Browser classlib mapping for java.security.KeyPairGenerator. XDH and EC keys
 * are represented by encoded placeholders because the browser transport uses
 * the memory connection for singleplayer and does not negotiate session keys.
 */
public class TKeyPairGenerator {
    private final String algorithm;
    private SecureRandom random = new SecureRandom();
    private int keySize = 256;

    private TKeyPairGenerator(final String algorithm) {
        this.algorithm = algorithm;
    }

    public static TKeyPairGenerator getInstance(final String algorithm) throws TNoSuchAlgorithmException {
        if (algorithm == null) {
            throw new TNoSuchAlgorithmException("null algorithm");
        }
        return new TKeyPairGenerator(algorithm);
    }

    public String getAlgorithm() {
        return algorithm;
    }

    public void initialize(final int keySize) {
        this.keySize = keySize;
    }

    public void initialize(final AlgorithmParameterSpec params) {
        if (params instanceof NamedParameterSpec named) {
            this.keySize = named.getName().equals("X25519") ? 256 : 448;
        }
    }

    public void initialize(final AlgorithmParameterSpec params, final SecureRandom random) {
        initialize(params);
        if (random != null) {
            this.random = random;
        }
    }

    public void initialize(final int keySize, final SecureRandom random) {
        initialize(keySize);
        if (random != null) {
            this.random = random;
        }
    }

    public TKeyPair generateKeyPair() {
        byte[] publicBytes = new byte[Math.max(32, keySize / 8)];
        byte[] privateBytes = new byte[Math.max(32, keySize / 8)];
        random.nextBytes(publicBytes);
        random.nextBytes(privateBytes);
        AlgorithmParameterSpec params = NamedParameterSpec.X25519;
        return new TKeyPair(new Key(algorithm, "X.509", publicBytes, params),
            new Key(algorithm, "PKCS#8", privateBytes, params));
    }

    private static final class Key implements TPublicKey, TPrivateKey {
        private final String algorithm;
        private final String format;
        private final byte[] encoded;
        private final AlgorithmParameterSpec params;

        private Key(final String algorithm, final String format, final byte[] encoded,
                final AlgorithmParameterSpec params) {
            this.algorithm = algorithm;
            this.format = format;
            this.encoded = encoded.clone();
            this.params = params;
        }

        @Override
        public String getAlgorithm() {
            return algorithm;
        }

        @Override
        public String getFormat() {
            return format;
        }

        @Override
        public byte[] getEncoded() {
            return encoded.clone();
        }

        @Override
        public AlgorithmParameterSpec getParams() {
            return params;
        }
    }
}
