package javax.crypto;

import java.nio.ByteBuffer;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.Key;
import java.security.NoSuchAlgorithmException;
import java.security.spec.AlgorithmParameterSpec;

/** Browser stand-in for javax.crypto.Mac with real HMAC-SHA256. */
public class Mac implements Cloneable {
    private final String algorithm;
    private byte[] keyBytes = new byte[0];
    private byte[] buffer = new byte[0];

    private Mac(String algorithm) {
        this.algorithm = algorithm;
    }

    public static final Mac getInstance(String algorithm) throws NoSuchAlgorithmException {
        if (algorithm == null) {
            throw new NoSuchAlgorithmException("null algorithm");
        }
        if (!algorithm.equalsIgnoreCase("HmacSHA256")) {
            throw new NoSuchAlgorithmException("Unsupported MAC: " + algorithm);
        }
        return new Mac("HmacSHA256");
    }

    public static final Mac getInstance(String algorithm, String provider) throws NoSuchAlgorithmException {
        return getInstance(algorithm);
    }

    public final String getAlgorithm() {
        return algorithm;
    }

    public final int getMacLength() {
        return 32;
    }

    public final void init(Key key) throws InvalidKeyException {
        if (key == null) {
            throw new InvalidKeyException("null key");
        }
        byte[] encoded = key.getEncoded();
        if (encoded == null) {
            throw new InvalidKeyException("Key does not support encoding");
        }
        keyBytes = encoded.clone();
        buffer = new byte[0];
    }

    public final void init(Key key, AlgorithmParameterSpec params)
            throws InvalidKeyException, InvalidAlgorithmParameterException {
        init(key);
    }

    public final void update(byte input) {
        append(new byte[] {input}, 0, 1);
    }

    public final void update(byte[] input) {
        if (input != null) {
            append(input, 0, input.length);
        }
    }

    public final void update(byte[] input, int offset, int len) {
        if (input == null) {
            return;
        }
        append(input, offset, len);
    }

    public final void update(ByteBuffer input) {
        byte[] chunk = new byte[Math.max(0, input.remaining())];
        input.get(chunk);
        append(chunk, 0, chunk.length);
    }

    public final byte[] doFinal() {
        byte[] key = new byte[64];
        if (keyBytes.length > 64) {
            byte[] hashed = sha256(keyBytes);
            System.arraycopy(hashed, 0, key, 0, hashed.length);
        } else {
            System.arraycopy(keyBytes, 0, key, 0, keyBytes.length);
        }
        byte[] inner = new byte[64 + buffer.length];
        for (int i = 0; i < 64; i++) {
            inner[i] = (byte) (key[i] ^ 0x36);
        }
        System.arraycopy(buffer, 0, inner, 64, buffer.length);
        byte[] innerHash = sha256(inner);
        byte[] outer = new byte[64 + innerHash.length];
        for (int i = 0; i < 64; i++) {
            outer[i] = (byte) (key[i] ^ 0x5c);
        }
        System.arraycopy(innerHash, 0, outer, 64, innerHash.length);
        buffer = new byte[0];
        return sha256(outer);
    }

    public final void doFinal(byte[] output, int outOffset) throws ShortBufferException {
        byte[] digest = doFinal();
        if (output == null || output.length - outOffset < digest.length) {
            throw new ShortBufferException("Output buffer too small");
        }
        System.arraycopy(digest, 0, output, outOffset, digest.length);
    }

    public final byte[] doFinal(byte[] input) {
        if (input != null) {
            update(input);
        }
        return doFinal();
    }

    public final void reset() {
        buffer = new byte[0];
    }

    @Override
    public final Object clone() throws CloneNotSupportedException {
        Mac copy = new Mac(algorithm);
        copy.keyBytes = keyBytes.clone();
        copy.buffer = buffer.clone();
        return copy;
    }

    private void append(byte[] input, int offset, int len) {
        if (len <= 0) {
            return;
        }
        byte[] grown = new byte[buffer.length + len];
        System.arraycopy(buffer, 0, grown, 0, buffer.length);
        System.arraycopy(input, offset, grown, buffer.length, len);
        buffer = grown;
    }

    private static final int[] K = {
        0x428a2f98, 0x71374491, 0xb5c0fbcf, 0xe9b5dba5, 0x3956c25b, 0x59f111f1, 0x923f82a4, 0xab1c5ed5,
        0xd807aa98, 0x12835b01, 0x243185be, 0x550c7dc3, 0x72be5d74, 0x80deb1fe, 0x9bdc06a7, 0xc19bf174,
        0xe49b69c1, 0xefbe4786, 0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
        0x983e5152, 0xa831c66d, 0xb00327c8, 0xbf597fc7, 0xc6e00bf3, 0xd5a79147, 0x06ca6351, 0x14292967,
        0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13, 0x650a7354, 0x766a0abb, 0x81c2c92e, 0x92722c85,
        0xa2bfe8a1, 0xa81a664b, 0xc24b8b70, 0xc76c51a3, 0xd192e819, 0xd6990624, 0xf40e3585, 0x106aa070,
        0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
        0x748f82ee, 0x78a5636f, 0x84c87814, 0x8cc70208, 0x90befffa, 0xa4506ceb, 0xbef9a3f7, 0xc67178f2
    };

    private static byte[] sha256(byte[] input) {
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
                int temp1 = hh + s1 + ch + K[i] + w[i];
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
