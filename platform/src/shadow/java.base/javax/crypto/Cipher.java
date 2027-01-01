package javax.crypto;

import java.nio.ByteBuffer;
import java.security.AlgorithmParameters;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.Key;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.AlgorithmParameterSpec;

/** Browser stand-in for javax.crypto.Cipher; block ciphers are unavailable. */
public class Cipher {
    public static final int ENCRYPT_MODE = 1;
    public static final int DECRYPT_MODE = 2;
    public static final int WRAP_MODE = 3;
    public static final int UNWRAP_MODE = 4;
    public static final int PUBLIC_KEY = 1;
    public static final int PRIVATE_KEY = 2;
    public static final int SECRET_KEY = 3;

    private final String transformation;

    private Cipher(String transformation) {
        this.transformation = transformation;
    }

    public static final Cipher getInstance(String transformation)
            throws NoSuchAlgorithmException, NoSuchPaddingException {
        if (transformation == null) {
            throw new NoSuchAlgorithmException("null transformation");
        }
        return new Cipher(transformation);
    }

    public static final Cipher getInstance(String transformation, String provider)
            throws NoSuchAlgorithmException, NoSuchPaddingException {
        return getInstance(transformation);
    }

    public final String getAlgorithm() {
        return transformation;
    }

    public final int getBlockSize() {
        return 16;
    }

    public final int getOutputSize(int inputLen) {
        return Math.max(0, inputLen);
    }

    public final byte[] getIV() {
        return null;
    }

    public final AlgorithmParameters getParameters() {
        return null;
    }

    public final void init(int opmode, Key key) throws InvalidKeyException {
        if (key == null) {
            throw new InvalidKeyException("null key");
        }
    }

    public final void init(int opmode, Key key, SecureRandom random) throws InvalidKeyException {
        init(opmode, key);
    }

    public final void init(int opmode, Key key, AlgorithmParameterSpec params)
            throws InvalidKeyException, InvalidAlgorithmParameterException {
        init(opmode, key);
    }

    public final void init(int opmode, Key key, AlgorithmParameterSpec params, SecureRandom random)
            throws InvalidKeyException, InvalidAlgorithmParameterException {
        init(opmode, key, params);
    }

    public final void init(int opmode, Key key, AlgorithmParameters params)
            throws InvalidKeyException, InvalidAlgorithmParameterException {
        init(opmode, key);
    }

    public final byte[] update(byte[] input) {
        return input == null ? null : input.clone();
    }

    public final byte[] update(byte[] input, int inputOffset, int inputLen) {
        if (input == null) {
            return null;
        }
        return java.util.Arrays.copyOfRange(input, inputOffset, inputOffset + inputLen);
    }

    public final int update(byte[] input, int inputOffset, int inputLen, byte[] output)
            throws ShortBufferException {
        return update(input, inputOffset, inputLen, output, 0);
    }

    public final int update(byte[] input, int inputOffset, int inputLen, byte[] output, int outputOffset)
            throws ShortBufferException {
        if (output == null || output.length - outputOffset < inputLen) {
            throw new ShortBufferException("Output buffer too small");
        }
        System.arraycopy(input, inputOffset, output, outputOffset, inputLen);
        return inputLen;
    }

    public final int update(ByteBuffer input, ByteBuffer output) throws ShortBufferException {
        int length = input.remaining();
        if (output.remaining() < length) {
            throw new ShortBufferException("Output buffer too small");
        }
        output.put(input);
        return length;
    }

    public final byte[] doFinal() {
        return new byte[0];
    }

    public final byte[] doFinal(byte[] input) {
        return input == null ? new byte[0] : input.clone();
    }

    public final byte[] doFinal(byte[] input, int inputOffset, int inputLen) {
        if (input == null) {
            return new byte[0];
        }
        return java.util.Arrays.copyOfRange(input, inputOffset, inputOffset + inputLen);
    }

    public final int doFinal(byte[] output, int outputOffset) {
        return 0;
    }

    public final int doFinal(byte[] input, int inputOffset, int inputLen, byte[] output)
            throws ShortBufferException {
        return doFinal(input, inputOffset, inputLen, output, 0);
    }

    public final int doFinal(byte[] input, int inputOffset, int inputLen, byte[] output, int outputOffset)
            throws ShortBufferException {
        if (output == null || output.length - outputOffset < inputLen) {
            throw new ShortBufferException("Output buffer too small");
        }
        System.arraycopy(input, inputOffset, output, outputOffset, inputLen);
        return inputLen;
    }

    public final int doFinal(ByteBuffer input, ByteBuffer output) throws ShortBufferException {
        int length = input.remaining();
        if (output.remaining() < length) {
            throw new ShortBufferException("Output buffer too small");
        }
        output.put(input);
        return length;
    }

    public final byte[] wrap(Key key) {
        throw new UnsupportedOperationException("Cipher wrapping is not available in the browser runtime");
    }

    public final Key unwrap(byte[] wrappedKey, String wrappedKeyAlgorithm, int wrappedKeyType)
            throws InvalidKeyException {
        throw new UnsupportedOperationException("Cipher unwrapping is not available in the browser runtime");
    }

    public final void updateAAD(byte[] src) {
    }

    public final void updateAAD(byte[] src, int offset, int len) {
    }

    public final void updateAAD(ByteBuffer src) {
    }

    public static final int getMaxAllowedKeyLength(String transformation) throws NoSuchAlgorithmException {
        return Integer.MAX_VALUE;
    }

    public static final AlgorithmParameterSpec getMaxAllowedParameterSpec(String transformation)
            throws NoSuchAlgorithmException {
        return null;
    }

    @Override
    public String toString() {
        return "Cipher[" + transformation + "]";
    }
}
