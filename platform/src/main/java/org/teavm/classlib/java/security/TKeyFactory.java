package org.teavm.classlib.java.security;

import java.security.spec.AlgorithmParameterSpec;
import java.security.spec.KeySpec;
import java.security.spec.NamedParameterSpec;
import org.teavm.classlib.java.security.spec.TPKCS8EncodedKeySpec;
import org.teavm.classlib.java.security.spec.TX509EncodedKeySpec;

/** Browser classlib mapping for java.security.KeyFactory with XDH X25519 keys. */
public class TKeyFactory {
    private static final byte[] X25519_SPKI_PREFIX = {
        0x30, 0x2a, 0x30, 0x05, 0x06, 0x03, 0x2b, 0x65, 0x6e, 0x03, 0x21, 0x00
    };
    private static final byte[] X25519_PKCS8_PREFIX = {
        0x30, 0x2e, 0x02, 0x01, 0x00, 0x30, 0x05, 0x06, 0x03, 0x2b, 0x65, 0x6e,
        0x04, 0x22, 0x04, 0x20
    };

    private final String algorithm;

    private TKeyFactory(final String algorithm) {
        this.algorithm = algorithm;
    }

    public static TKeyFactory getInstance(final String algorithm) throws TNoSuchAlgorithmException {
        if (algorithm == null) {
            throw new TNoSuchAlgorithmException("null algorithm");
        }
        return new TKeyFactory(algorithm);
    }

    public String getAlgorithm() {
        return algorithm;
    }

    public TPublicKey generatePublic(final KeySpec keySpec) throws TInvalidKeySpecException {
        if (!algorithm.equalsIgnoreCase("XDH")) {
            throw new TInvalidKeySpecException("Public key decoding is unavailable for " + algorithm);
        }
        if (!(keySpec instanceof TX509EncodedKeySpec)) {
            throw new TInvalidKeySpecException("Expected X.509 encoded key spec");
        }
        byte[] encoded = ((TX509EncodedKeySpec) keySpec).getEncoded();
        if (encoded.length != 44) {
            throw new TInvalidKeySpecException("Invalid X25519 public key length");
        }
        for (int i = 0; i < X25519_SPKI_PREFIX.length; i++) {
            if (encoded[i] != X25519_SPKI_PREFIX[i]) {
                throw new TInvalidKeySpecException("Invalid X25519 public key encoding");
            }
        }
        return new PublicKey("XDH", encoded);
    }

    public TPrivateKey generatePrivate(final KeySpec keySpec) throws TInvalidKeySpecException {
        if (!algorithm.equalsIgnoreCase("XDH")) {
            throw new TInvalidKeySpecException("Private key decoding is unavailable for " + algorithm);
        }
        if (!(keySpec instanceof TPKCS8EncodedKeySpec)) {
            throw new TInvalidKeySpecException("Expected PKCS#8 encoded key spec");
        }
        byte[] encoded = ((TPKCS8EncodedKeySpec) keySpec).getEncoded();
        if (encoded.length != 48) {
            throw new TInvalidKeySpecException("Invalid X25519 private key length");
        }
        for (int i = 0; i < X25519_PKCS8_PREFIX.length; i++) {
            if (encoded[i] != X25519_PKCS8_PREFIX[i]) {
                throw new TInvalidKeySpecException("Invalid X25519 private key encoding");
            }
        }
        return new PrivateKey("XDH", encoded);
    }

    private static final class PublicKey implements TPublicKey {
        private final String algorithm;
        private final byte[] encoded;

        private PublicKey(String algorithm, byte[] encoded) {
            this.algorithm = algorithm;
            this.encoded = encoded.clone();
        }

        @Override
        public String getAlgorithm() {
            return algorithm;
        }

        @Override
        public String getFormat() {
            return "X.509";
        }

        @Override
        public byte[] getEncoded() {
            return encoded.clone();
        }

        @Override
        public AlgorithmParameterSpec getParams() {
            return NamedParameterSpec.X25519;
        }
    }

    private static final class PrivateKey implements TPrivateKey {
        private final String algorithm;
        private final byte[] encoded;

        private PrivateKey(String algorithm, byte[] encoded) {
            this.algorithm = algorithm;
            this.encoded = encoded.clone();
        }

        @Override
        public String getAlgorithm() {
            return algorithm;
        }

        @Override
        public String getFormat() {
            return "PKCS#8";
        }

        @Override
        public byte[] getEncoded() {
            return encoded.clone();
        }

        @Override
        public AlgorithmParameterSpec getParams() {
            return NamedParameterSpec.X25519;
        }
    }
}
