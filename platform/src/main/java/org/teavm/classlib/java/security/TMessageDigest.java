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
        int[] h = {0x67452301, 0xefcdab89, 0x98badcfe, 0x10325476, 0xc3d2e1f0};
        int originalLength = input.length;
        int paddedLength = ((originalLength + 8) / 64 + 1) * 64;
        byte[] padded = java.util.Arrays.copyOf(input, paddedLength);
        padded[originalLength] = (byte) 0x80;
        long bitLength = (long) originalLength * 8L;
        for (int i = 0; i < 8; i++) {
            padded[paddedLength - 1 - i] = (byte) (bitLength >>> (8 * i));
        }
        int[] w = new int[80];
        for (int chunk = 0; chunk < paddedLength; chunk += 64) {
            for (int i = 0; i < 16; i++) {
                int base = chunk + i * 4;
                w[i] = ((padded[base] & 0xFF) << 24) | ((padded[base + 1] & 0xFF) << 16)
                    | ((padded[base + 2] & 0xFF) << 8) | (padded[base + 3] & 0xFF);
            }
            for (int i = 16; i < 80; i++) {
                w[i] = Integer.rotateLeft(w[i - 3] ^ w[i - 8] ^ w[i - 14] ^ w[i - 16], 1);
            }
            int a = h[0], b = h[1], c = h[2], d = h[3], e = h[4];
            for (int i = 0; i < 80; i++) {
                int f;
                int k;
                if (i < 20) {
                    f = (b & c) | (~b & d);
                    k = 0x5a827999;
                } else if (i < 40) {
                    f = b ^ c ^ d;
                    k = 0x6ed9eba1;
                } else if (i < 60) {
                    f = (b & c) | (b & d) | (c & d);
                    k = 0x8f1bbcdc;
                } else {
                    f = b ^ c ^ d;
                    k = 0xca62c1d6;
                }
                int temp = Integer.rotateLeft(a, 5) + f + e + k + w[i];
                e = d;
                d = c;
                c = Integer.rotateLeft(b, 30);
                b = a;
                a = temp;
            }
            h[0] += a;
            h[1] += b;
            h[2] += c;
            h[3] += d;
            h[4] += e;
        }
        byte[] output = new byte[20];
        for (int i = 0; i < 5; i++) {
            output[i * 4] = (byte) (h[i] >>> 24);
            output[i * 4 + 1] = (byte) (h[i] >>> 16);
            output[i * 4 + 2] = (byte) (h[i] >>> 8);
            output[i * 4 + 3] = (byte) h[i];
        }
        return output;
    }

    private static final int[] SHA256_K = {
        0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5, 0x3956c25b, 0x59f111f1, 0x923f82a4, 0xab1c5ed5,
        0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3, 0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174,
        0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
        0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7, 0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967,
        0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13, 0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85,
        0xa2bfe8a1, 0xa81a664b, 0xc24b8b70, 0xc76c51a3, 0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070,
        0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
        0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208, 0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2
    };

    private static byte[] sha256(final byte[] input) {
        int[] h = {
            0x6a09e667, 0xbb67ae85, 0x3c6ef372, 0xa54ff53a,
            0x510e527f, 0x9b05688c, 0x1f83d9ab, 0x5be0cd19
        };
        int originalLength = input.length;
        int paddedLength = ((originalLength + 8) / 64 + 1) * 64;
        byte[] padded = java.util.Arrays.copyOf(input, paddedLength);
        padded[originalLength] = (byte) 0x80;
        long bitLength = (long) originalLength * 8L;
        for (int i = 0; i < 8; i++) {
            padded[paddedLength - 1 - i] = (byte) (bitLength >>> (8 * i));
        }
        int[] w = new int[64];
        for (int chunk = 0; chunk < paddedLength; chunk += 64) {
            for (int i = 0; i < 16; i++) {
                int base = chunk + i * 4;
                w[i] = ((padded[base] & 0xFF) << 24) | ((padded[base + 1] & 0xFF) << 16)
                    | ((padded[base + 2] & 0xFF) << 8) | (padded[base + 3] & 0xFF);
            }
            for (int i = 16; i < 64; i++) {
                int s0 = Integer.rotateRight(w[i - 15], 7) ^ Integer.rotateRight(w[i - 15], 18) ^ (w[i - 15] >>> 3);
                int s1 = Integer.rotateRight(w[i - 2], 17) ^ Integer.rotateRight(w[i - 2], 19) ^ (w[i - 2] >>> 10);
                w[i] = w[i - 16] + s0 + w[i - 7] + s1;
            }
            int a = h[0], b = h[1], c = h[2], d = h[3], e = h[4], f = h[5], g = h[6], hh = h[7];
            for (int i = 0; i < 64; i++) {
                int s1 = Integer.rotateRight(e, 6) ^ Integer.rotateRight(e, 11) ^ Integer.rotateRight(e, 25);
                int ch = (e & f) ^ (~e & g);
                int temp1 = hh + s1 + ch + SHA256_K[i] + w[i];
                int s0 = Integer.rotateRight(a, 2) ^ Integer.rotateRight(a, 13) ^ Integer.rotateRight(a, 22);
                int maj = (a & b) ^ (a & c) ^ (b & c);
                int temp2 = s0 + maj;
                hh = g;
                g = f;
                f = e;
                e = d + temp1;
                d = c;
                c = b;
                b = a;
                a = temp1 + temp2;
            }
            h[0] += a;
            h[1] += b;
            h[2] += c;
            h[3] += d;
            h[4] += e;
            h[5] += f;
            h[6] += g;
            h[7] += hh;
        }
        byte[] output = new byte[32];
        for (int i = 0; i < 8; i++) {
            output[i * 4] = (byte) (h[i] >>> 24);
            output[i * 4 + 1] = (byte) (h[i] >>> 16);
            output[i * 4 + 2] = (byte) (h[i] >>> 8);
            output[i * 4 + 3] = (byte) h[i];
        }
        return output;
    }
}
