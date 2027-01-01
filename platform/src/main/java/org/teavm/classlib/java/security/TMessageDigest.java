package org.teavm.classlib.java.security;

/** Browser classlib mapping for java.security.MessageDigest. */
public class TMessageDigest {
    private final String algorithm;
    private byte[] buffer = new byte[0];

    protected TMessageDigest(final String algorithm) {
        this.algorithm = algorithm == null ? "MD5" : algorithm.toUpperCase(java.util.Locale.ROOT);
    }

    public static TMessageDigest getInstance(final String algorithm) throws TNoSuchAlgorithmException {
        if (algorithm == null) {
            throw new TNoSuchAlgorithmException("null algorithm");
        }
        String upper = algorithm.toUpperCase(java.util.Locale.ROOT);
        if (!upper.equals("MD5") && !upper.equals("SHA-1") && !upper.equals("SHA-256")) {
            throw new TNoSuchAlgorithmException("Unsupported digest: " + algorithm);
        }
        return new TMessageDigest(upper);
    }

    public static boolean isEqual(final byte[] digesta, final byte[] digestb) {
        if (digesta == null || digestb == null) {
            return false;
        }
        if (digesta.length != digestb.length) {
            return false;
        }
        int result = 0;
        for (int i = 0; i < digesta.length; i++) {
            result |= digesta[i] ^ digestb[i];
        }
        return result == 0;
    }

    public String getAlgorithm() {
        return algorithm;
    }

    public int getDigestLength() {
        if (algorithm.equals("MD5")) {
            return 16;
        }
        return algorithm.equals("SHA-256") ? 32 : 20;
    }

    public void update(final byte input) {
        byte[] appended = java.util.Arrays.copyOf(buffer, buffer.length + 1);
        appended[buffer.length] = input;
        buffer = appended;
    }

    public void update(final byte[] input, final int offset, final int length) {
        byte[] appended = java.util.Arrays.copyOf(buffer, buffer.length + length);
        System.arraycopy(input, offset, appended, buffer.length, length);
        buffer = appended;
    }

    public void update(final byte[] input) {
        update(input, 0, input.length);
    }

    public void update(final java.nio.ByteBuffer input) {
        byte[] chunk = new byte[8192];
        while (input.hasRemaining()) {
            int count = Math.min(chunk.length, input.remaining());
            input.get(chunk, 0, count);
            update(chunk, 0, count);
        }
    }

    public byte[] digest() {
        byte[] input = buffer;
        buffer = new byte[0];
        if (algorithm.equals("MD5")) {
            return md5(input);
        }
        if (algorithm.equals("SHA-1")) {
            return sha1(input);
        }
        return sha256(input);
    }

    public byte[] digest(final byte[] input) {
        update(input);
        return digest();
    }

    public int digest(final byte[] buf, final int offset, final int len) {
        byte[] result = digest();
        int count = Math.min(len, result.length);
        System.arraycopy(result, 0, buf, offset, count);
        return count;
    }

    public void reset() {
        buffer = new byte[0];
    }

    public static byte[] md5(final byte[] input) {
        int[] state = {0x67452301, 0xefcdab89, 0x98badcfe, 0x10325476};
        int[] shifts = {
            7, 12, 17, 22, 7, 12, 17, 22, 7, 12, 17, 22, 7, 12, 17, 22,
            5, 9, 14, 20, 5, 9, 14, 20, 5, 9, 14, 20, 5, 9, 14, 20,
            4, 11, 16, 23, 4, 11, 16, 23, 4, 11, 16, 23, 4, 11, 16, 23,
            6, 10, 15, 21, 6, 10, 15, 21, 6, 10, 15, 21, 6, 10, 15, 21
        };
        int[] k = new int[64];
        for (int i = 0; i < 64; i++) {
            k[i] = (int) Math.floor(Math.abs(Math.sin(i + 1)) * 4294967296.0);
        }
        int originalLength = input.length;
        int paddedLength = ((originalLength + 8) / 64 + 1) * 64;
        byte[] padded = java.util.Arrays.copyOf(input, paddedLength);
        padded[originalLength] = (byte) 0x80;
        long bitLength = (long) originalLength * 8L;
        for (int i = 0; i < 8; i++) {
            padded[paddedLength - 8 + i] = (byte) (bitLength >>> (8 * i));
        }
        int[] m = new int[16];
        for (int chunk = 0; chunk < paddedLength; chunk += 64) {
            for (int i = 0; i < 16; i++) {
                int base = chunk + i * 4;
                m[i] = (padded[base] & 0xFF) | ((padded[base + 1] & 0xFF) << 8)
                    | ((padded[base + 2] & 0xFF) << 16) | ((padded[base + 3] & 0xFF) << 24);
            }
            int a = state[0], b = state[1], c = state[2], d = state[3];
            for (int i = 0; i < 64; i++) {
                int f;
                int g;
                if (i < 16) {
                    f = (b & c) | (~b & d);
                    g = i;
                } else if (i < 32) {
                    f = (d & b) | (~d & c);
                    g = (5 * i + 1) & 15;
                } else if (i < 48) {
                    f = b ^ c ^ d;
                    g = (3 * i + 5) & 15;
                } else {
                    f = c ^ (b | ~d);
                    g = (7 * i) & 15;
                }
                int temp = d;
                d = c;
                c = b;
                b = b + Integer.rotateLeft(a + f + k[i] + m[g], shifts[i]);
                a = temp;
            }
            state[0] += a;
            state[1] += b;
            state[2] += c;
            state[3] += d;
        }
        byte[] output = new byte[16];
        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 4; j++) {
                output[i * 4 + j] = (byte) (state[i] >>> (8 * j));
            }
        }
        return output;
    }

    private static byte[] sha1(final byte[] input) {
        throw new UnsupportedOperationException("SHA-1 is not implemented yet");
    }

    private static byte[] sha256(final byte[] input) {
        throw new UnsupportedOperationException("SHA-256 is not implemented yet");
    }
}
