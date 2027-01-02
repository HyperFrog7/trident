package javax.crypto;

import java.nio.ByteBuffer;
import java.security.AlgorithmParameters;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.Key;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.AlgorithmParameterSpec;
import javax.crypto.spec.IvParameterSpec;

/** Browser stand-in for javax.crypto.Cipher with real AES/CFB8. */
public class Cipher {
    public static final int ENCRYPT_MODE = 1;
    public static final int DECRYPT_MODE = 2;
    public static final int WRAP_MODE = 3;
    public static final int UNWRAP_MODE = 4;
    public static final int PUBLIC_KEY = 1;
    public static final int PRIVATE_KEY = 2;
    public static final int SECRET_KEY = 3;

    private static final int[] SBOX = new int[256];

    static {
        for (int x = 0; x < 256; x++) {
            int inverse = 0;
            if (x != 0) {
                for (int y = 1; y < 256; y++) {
                    if (gfMultiply(x, y) == 1) {
                        inverse = y;
                        break;
                    }
                }
            }
            SBOX[x] = (inverse ^ rotateLeft8(inverse, 1) ^ rotateLeft8(inverse, 2)
                ^ rotateLeft8(inverse, 3) ^ rotateLeft8(inverse, 4) ^ 0x63) & 0xff;
        }
    }

    private final String transformation;
    private int opmode = -1;
    private int rounds;
    private int[] roundKeys;
    private byte[] ivState;
    private byte[] initialIv;

    private Cipher(String transformation) {
        this.transformation = transformation;
    }

    public static final Cipher getInstance(String transformation)
            throws NoSuchAlgorithmException, NoSuchPaddingException {
        if (transformation == null) {
            throw new NoSuchAlgorithmException("null transformation");
        }
        if (!transformation.equalsIgnoreCase("AES/CFB8/NoPadding")) {
            throw new NoSuchAlgorithmException("Unsupported transformation: " + transformation);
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
        return initialIv == null ? null : initialIv.clone();
    }

    public final AlgorithmParameters getParameters() {
        return null;
    }

    public final void init(int opmode, Key key) throws InvalidKeyException {
        if (key == null) {
            throw new InvalidKeyException("null key");
        }
        throw new InvalidKeyException("IV is required for AES/CFB8");
    }

    public final void init(int opmode, Key key, SecureRandom random) throws InvalidKeyException {
        init(opmode, key);
    }

    public final void init(int opmode, Key key, AlgorithmParameterSpec params)
            throws InvalidKeyException, InvalidAlgorithmParameterException {
        if (key == null) {
            throw new InvalidKeyException("null key");
        }
        if (opmode != ENCRYPT_MODE && opmode != DECRYPT_MODE) {
            throw new InvalidKeyException("Unsupported cipher mode");
        }
        if (!(params instanceof IvParameterSpec)) {
            throw new InvalidAlgorithmParameterException("IV parameter required");
        }
        byte[] keyBytes = key.getEncoded();
        if (keyBytes == null) {
            throw new InvalidKeyException("Key does not support encoding");
        }
        if (keyBytes.length != 16 && keyBytes.length != 24 && keyBytes.length != 32) {
            throw new InvalidKeyException("Invalid AES key length");
        }
        byte[] iv = ((IvParameterSpec) params).getIV();
        if (iv == null || iv.length != 16) {
            throw new InvalidAlgorithmParameterException("Invalid AES IV length");
        }
        expandKey(keyBytes);
        initialIv = iv.clone();
        ivState = iv.clone();
        this.opmode = opmode;
    }

    public final void init(int opmode, Key key, AlgorithmParameterSpec params, SecureRandom random)
            throws InvalidKeyException, InvalidAlgorithmParameterException {
        init(opmode, key, params);
    }

    public final void init(int opmode, Key key, AlgorithmParameters params)
            throws InvalidKeyException, InvalidAlgorithmParameterException {
        if (key == null) {
            throw new InvalidKeyException("null key");
        }
        if (params == null) {
            throw new InvalidAlgorithmParameterException("IV parameter required");
        }
        try {
            init(opmode, key, params.getParameterSpec(IvParameterSpec.class));
        } catch (Exception e) {
            throw new InvalidAlgorithmParameterException(e.getMessage());
        }
    }

    public final byte[] update(byte[] input) {
        if (input == null) {
            return null;
        }
        return transform(input, 0, input.length);
    }

    public final byte[] update(byte[] input, int inputOffset, int inputLen) {
        if (input == null) {
            return null;
        }
        return transform(input, inputOffset, inputLen);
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
        transformInto(input, inputOffset, inputLen, output, outputOffset);
        return inputLen;
    }

    public final int update(ByteBuffer input, ByteBuffer output) throws ShortBufferException {
        int length = input.remaining();
        if (output.remaining() < length) {
            throw new ShortBufferException("Output buffer too small");
        }
        byte[] in = new byte[length];
        input.get(in);
        byte[] result = transform(in, 0, length);
        output.put(result);
        return length;
    }

    public final byte[] doFinal() {
        resetState();
        return new byte[0];
    }

    public final byte[] doFinal(byte[] input) {
        if (input == null) {
            resetState();
            return new byte[0];
        }
        byte[] result = transform(input, 0, input.length);
        resetState();
        return result;
    }

    public final byte[] doFinal(byte[] input, int inputOffset, int inputLen) {
        if (input == null) {
            resetState();
            return new byte[0];
        }
        byte[] result = transform(input, inputOffset, inputLen);
        resetState();
        return result;
    }

    public final int doFinal(byte[] output, int outputOffset) {
        resetState();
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
        transformInto(input, inputOffset, inputLen, output, outputOffset);
        resetState();
        return inputLen;
    }

    public final int doFinal(ByteBuffer input, ByteBuffer output) throws ShortBufferException {
        int length = input.remaining();
        if (output.remaining() < length) {
            throw new ShortBufferException("Output buffer too small");
        }
        byte[] in = new byte[length];
        input.get(in);
        byte[] result = transform(in, 0, length);
        output.put(result);
        resetState();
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

    private void resetState() {
        if (initialIv != null) {
            ivState = initialIv.clone();
        }
    }

    private byte[] transform(byte[] input, int offset, int length) {
        if (offset < 0 || length < 0 || offset > input.length - length) {
            throw new IllegalArgumentException("Invalid input range");
        }
        byte[] output = new byte[length];
        transformInto(input, offset, length, output, 0);
        return output;
    }

    private void transformInto(byte[] input, int offset, int length, byte[] output, int outputOffset) {
        if (opmode < 0 || ivState == null || roundKeys == null) {
            throw new IllegalStateException("Cipher is not initialized");
        }
        for (int i = 0; i < length; i++) {
            byte[] block = encryptBlock(ivState);
            byte in = input == null ? 0 : input[offset + i];
            byte result = (byte) (in ^ block[0]);
            output[outputOffset + i] = result;
            byte feedback = opmode == ENCRYPT_MODE ? result : in;
            System.arraycopy(ivState, 1, ivState, 0, 15);
            ivState[15] = feedback;
        }
    }

    private void expandKey(byte[] key) {
        int nk = key.length / 4;
        rounds = nk + 6;
        int total = 4 * (rounds + 1);
        int[] w = new int[total];
        for (int i = 0; i < nk; i++) {
            w[i] = ((key[4 * i] & 0xff) << 24) | ((key[4 * i + 1] & 0xff) << 16)
                | ((key[4 * i + 2] & 0xff) << 8) | (key[4 * i + 3] & 0xff);
        }
        int rcon = 1;
        for (int i = nk; i < total; i++) {
            int temp = w[i - 1];
            if (i % nk == 0) {
                temp = subWord(rotateWord(temp)) ^ (rcon << 24);
                rcon = gfMultiply(rcon, 2);
            } else if (nk > 6 && i % nk == 4) {
                temp = subWord(temp);
            }
            w[i] = w[i - nk] ^ temp;
        }
        roundKeys = w;
    }

    private static int rotateWord(int w) {
        return (w << 8) | (w >>> 24);
    }

    private static int subWord(int w) {
        return (SBOX[(w >>> 24) & 0xff] << 24) | (SBOX[(w >>> 16) & 0xff] << 16)
            | (SBOX[(w >>> 8) & 0xff] << 8) | SBOX[w & 0xff];
    }

    private void addRoundKey(byte[] state, int round) {
        for (int c = 0; c < 4; c++) {
            int k = roundKeys[round * 4 + c];
            state[4 * c] ^= (byte) (k >>> 24);
            state[4 * c + 1] ^= (byte) (k >>> 16);
            state[4 * c + 2] ^= (byte) (k >>> 8);
            state[4 * c + 3] ^= (byte) k;
        }
    }

    private static void subBytes(byte[] state) {
        for (int i = 0; i < 16; i++) {
            state[i] = (byte) SBOX[state[i] & 0xff];
        }
    }

    private static void shiftRows(byte[] state) {
        for (int r = 1; r < 4; r++) {
            byte t0 = state[r];
            byte t1 = state[4 + r];
            byte t2 = state[8 + r];
            byte t3 = state[12 + r];
            state[r] = (byte) (r == 1 ? t1 : (r == 2 ? t2 : t3));
            state[4 + r] = (byte) (r == 1 ? t2 : (r == 2 ? t3 : t0));
            state[8 + r] = (byte) (r == 1 ? t3 : (r == 2 ? t0 : t1));
            state[12 + r] = (byte) (r == 1 ? t0 : (r == 2 ? t1 : t2));
        }
    }

    private static void mixColumns(byte[] state) {
        for (int c = 0; c < 4; c++) {
            int base = 4 * c;
            int a0 = state[base] & 0xff;
            int a1 = state[base + 1] & 0xff;
            int a2 = state[base + 2] & 0xff;
            int a3 = state[base + 3] & 0xff;
            int t = a0 ^ a1 ^ a2 ^ a3;
            state[base] = (byte) (a0 ^ t ^ xtime(a0 ^ a1));
            state[base + 1] = (byte) (a1 ^ t ^ xtime(a1 ^ a2));
            state[base + 2] = (byte) (a2 ^ t ^ xtime(a2 ^ a3));
            state[base + 3] = (byte) (a3 ^ t ^ xtime(a3 ^ a0));
        }
    }

    private byte[] encryptBlock(byte[] input) {
        byte[] state = input.clone();
        addRoundKey(state, 0);
        for (int round = 1; round < rounds; round++) {
            subBytes(state);
            shiftRows(state);
            mixColumns(state);
            addRoundKey(state, round);
        }
        subBytes(state);
        shiftRows(state);
        addRoundKey(state, rounds);
        return state;
    }

    private static int xtime(int x) {
        return ((x << 1) ^ ((x & 0x80) != 0 ? 0x1b : 0)) & 0xff;
    }

    private static int rotateLeft8(int x, int n) {
        return ((x << n) | (x >> (8 - n))) & 0xff;
    }

    private static int gfMultiply(int a, int b) {
        int result = 0;
        for (int i = 0; i < 8; i++) {
            if ((b & 1) != 0) {
                result ^= a;
            }
            boolean high = (a & 0x80) != 0;
            a = (a << 1) & 0xff;
            if (high) {
                a ^= 0x1b;
            }
            b >>>= 1;
        }
        return result;
    }
}
