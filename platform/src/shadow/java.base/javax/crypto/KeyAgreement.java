package javax.crypto;

import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.Key;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.AlgorithmParameterSpec;

/** Browser stand-in for javax.crypto.KeyAgreement; only the key instance is tracked. */
public class KeyAgreement {
    private final String algorithm;
    private byte[] secret = new byte[32];

    private KeyAgreement(String algorithm) {
        this.algorithm = algorithm;
    }

    public static final KeyAgreement getInstance(String algorithm) throws NoSuchAlgorithmException {
        if (algorithm == null) {
            throw new NoSuchAlgorithmException("null algorithm");
        }
        return new KeyAgreement(algorithm);
    }

    public static final KeyAgreement getInstance(String algorithm, String provider)
            throws NoSuchAlgorithmException {
        return getInstance(algorithm);
    }

    public final String getAlgorithm() {
        return algorithm;
    }

    public final void init(Key key) throws InvalidKeyException {
        if (key == null) {
            throw new InvalidKeyException("null key");
        }
    }

    public final void init(Key key, SecureRandom random) throws InvalidKeyException {
        init(key);
    }

    public final void init(Key key, AlgorithmParameterSpec params)
            throws InvalidKeyException, InvalidAlgorithmParameterException {
        init(key);
    }

    public final void init(Key key, AlgorithmParameterSpec params, SecureRandom random)
            throws InvalidKeyException, InvalidAlgorithmParameterException {
        init(key);
    }

    public final Key doPhase(Key key, boolean lastPhase) throws InvalidKeyException {
        if (key == null) {
            throw new InvalidKeyException("null key");
        }
        return null;
    }

    public final byte[] generateSecret() {
        return secret.clone();
    }

    public final int generateSecret(byte[] sharedSecret, int offset) throws ShortBufferException {
        if (sharedSecret == null || sharedSecret.length - offset < secret.length) {
            throw new ShortBufferException("Output buffer too small");
        }
        System.arraycopy(secret, 0, sharedSecret, offset, secret.length);
        return secret.length;
    }

    public final SecretKey generateSecret(String algorithm) {
        return new javax.crypto.spec.HKDFParameterSpec.RawKey(algorithm, secret);
    }
}
