package javax.crypto;

import java.nio.ByteBuffer;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.Key;
import java.security.NoSuchAlgorithmException;
import java.security.spec.AlgorithmParameterSpec;

/** Browser stand-in for javax.crypto.Mac. */
public class Mac implements Cloneable {
    private final String algorithm;

    private Mac(String algorithm) {
        this.algorithm = algorithm;
    }

    public static final Mac getInstance(String algorithm) throws NoSuchAlgorithmException {
        if (algorithm == null) {
            throw new NoSuchAlgorithmException("null algorithm");
        }
        return new Mac(algorithm);
    }

    public static final Mac getInstance(String algorithm, String provider) throws NoSuchAlgorithmException {
        return getInstance(algorithm);
    }

    public final String getAlgorithm() {
        return algorithm;
    }

    public final int getMacLength() {
        return algorithm.equalsIgnoreCase("HmacSHA256") ? 32 : 16;
    }

    public final void init(Key key) throws InvalidKeyException {
        if (key == null) {
            throw new InvalidKeyException("null key");
        }
    }

    public final void init(Key key, AlgorithmParameterSpec params)
            throws InvalidKeyException, InvalidAlgorithmParameterException {
        init(key);
    }

    public final void update(byte input) {
    }

    public final void update(byte[] input) {
    }

    public final void update(byte[] input, int offset, int len) {
    }

    public final void update(ByteBuffer input) {
    }

    public final byte[] doFinal() {
        return new byte[getMacLength()];
    }

    public final void doFinal(byte[] output, int outOffset) throws ShortBufferException {
        byte[] digest = doFinal();
        if (output == null || output.length - outOffset < digest.length) {
            throw new ShortBufferException("Output buffer too small");
        }
        System.arraycopy(digest, 0, output, outOffset, digest.length);
    }

    public final byte[] doFinal(byte[] input) {
        return new byte[getMacLength()];
    }

    public final void reset() {
    }

    @Override
    public final Object clone() throws CloneNotSupportedException {
        return new Mac(algorithm);
    }
}
