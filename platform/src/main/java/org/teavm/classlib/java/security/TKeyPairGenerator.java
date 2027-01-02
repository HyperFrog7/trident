package org.teavm.classlib.java.security;

import java.security.SecureRandom;
import java.security.spec.AlgorithmParameterSpec;
import java.security.spec.NamedParameterSpec;

/** Browser classlib mapping for java.security.KeyPairGenerator. XDH uses X25519. */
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
        if (params instanceof NamedParameterSpec) {
            NamedParameterSpec named = (NamedParameterSpec) params;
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
        if (algorithm.equalsIgnoreCase("XDH")) {
            byte[] privateRaw = new byte[32];
            random.nextBytes(privateRaw);
            byte[] basePoint = new byte[32];
            basePoint[0] = 9;
            byte[] publicRaw = x25519(privateRaw, basePoint);
            byte[] publicEncoded = new byte[44];
            byte[] spkiPrefix = {
                0x30, 0x2a, 0x30, 0x05, 0x06, 0x03, 0x2b, 0x65, 0x6e, 0x03, 0x21, 0x00
            };
            System.arraycopy(spkiPrefix, 0, publicEncoded, 0, spkiPrefix.length);
            System.arraycopy(publicRaw, 0, publicEncoded, spkiPrefix.length, 32);
            byte[] privateEncoded = new byte[48];
            byte[] pkcs8Prefix = {
                0x30, 0x2e, 0x02, 0x01, 0x00, 0x30, 0x05, 0x06, 0x03, 0x2b, 0x65, 0x6e,
                0x04, 0x22, 0x04, 0x20
            };
            System.arraycopy(pkcs8Prefix, 0, privateEncoded, 0, pkcs8Prefix.length);
            System.arraycopy(privateRaw, 0, privateEncoded, pkcs8Prefix.length, 32);
            return new TKeyPair(new Key("XDH", "X.509", publicEncoded),
                new Key("XDH", "PKCS#8", privateEncoded));
        }
        byte[] publicBytes = new byte[Math.max(32, keySize / 8)];
        byte[] privateBytes = new byte[Math.max(32, keySize / 8)];
        random.nextBytes(publicBytes);
        random.nextBytes(privateBytes);
        return new TKeyPair(new Key(algorithm, "X.509", publicBytes),
            new Key(algorithm, "PKCS#8", privateBytes));
    }

    private static final class Key implements TPublicKey, TPrivateKey {
        private final String algorithm;
        private final String format;
        private final byte[] encoded;

        private Key(final String algorithm, final String format, final byte[] encoded) {
            this.algorithm = algorithm;
            this.format = format;
            this.encoded = encoded.clone();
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
            if (algorithm.equalsIgnoreCase("XDH")) {
                return NamedParameterSpec.X25519;
            }
            return null;
        }
    }

    private static long[] normalize(long[] a) {
        for (int pass = 0; pass < 3; pass++) {
            long carry = 0;
            for (int i = 0; i < 16; i++) {
                long v = a[i] + carry;
                a[i] = v & 0xffffL;
                carry = v >> 16;
            }
            a[0] += carry * 38L;
        }
        return a;
    }

    private static long[] fieldAdd(long[] a, long[] b) {
        long[] r = new long[16];
        for (int i = 0; i < 16; i++) {
            r[i] = a[i] + b[i];
        }
        return normalize(r);
    }

    private static long[] fieldSub(long[] a, long[] b) {
        long[] r = new long[16];
        for (int i = 0; i < 16; i++) {
            r[i] = a[i] - b[i];
        }
        return normalize(r);
    }

    private static long[] fieldMul(long[] a, long[] b) {
        long[] t = new long[32];
        for (int i = 0; i < 16; i++) {
            for (int j = 0; j < 16; j++) {
                t[i + j] += a[i] * b[j];
            }
        }
        for (int i = 31; i >= 16; i--) {
            t[i - 16] += t[i] * 38L;
        }
        long[] r = new long[16];
        System.arraycopy(t, 0, r, 0, 16);
        return normalize(r);
    }

    private static long[] mulSmall(long[] a, long c) {
        long[] r = new long[16];
        for (int i = 0; i < 16; i++) {
            r[i] = a[i] * c;
        }
        return normalize(r);
    }

    private static long[] invert(long[] a) {
        long[] result = new long[16];
        result[0] = 1;
        long[] base = a.clone();
        for (int bit = 0; bit < 255; bit++) {
            boolean set = bit == 0 || bit == 1 || bit == 3 || bit >= 5;
            if (set) {
                result = fieldMul(result, base);
            }
            base = fieldMul(base, base);
        }
        return result;
    }

    private static boolean geP(long[] b) {
        for (int i = 15; i >= 0; i--) {
            long p = i == 0 ? 0xffedL : (i == 15 ? 0x7fffL : 0xffffL);
            if (b[i] != p) {
                return b[i] > p;
            }
        }
        return true;
    }

    private static void subP(long[] b) {
        long borrow = 0;
        for (int i = 0; i < 16; i++) {
            long pi = i == 0 ? 0xffedL : (i == 15 ? 0x7fffL : 0xffffL);
            long v = b[i] - pi - borrow;
            if (v < 0) {
                v += 65536;
                borrow = 1;
            } else {
                borrow = 0;
            }
            b[i] = v;
        }
    }

    private static byte[] encodeField(long[] a) {
        long[] b = normalize(a.clone());
        while (geP(b)) {
            subP(b);
        }
        byte[] out = new byte[32];
        for (int i = 0; i < 16; i++) {
            out[2 * i] = (byte) (b[i] & 0xff);
            out[2 * i + 1] = (byte) ((b[i] >> 8) & 0xff);
        }
        return out;
    }

    private static byte[] x25519(byte[] scalar, byte[] point) {
        byte[] k = scalar.clone();
        k[0] &= (byte) 248;
        k[31] &= (byte) 127;
        k[31] |= (byte) 64;
        long[] x1 = new long[16];
        for (int i = 0; i < 16; i++) {
            x1[i] = (point[2 * i] & 0xffL) | ((point[2 * i + 1] & 0xffL) << 8);
        }
        x1[15] &= 0x7fffL;
        normalize(x1);
        long[] x2 = new long[16];
        x2[0] = 1;
        long[] z2 = new long[16];
        long[] x3 = x1.clone();
        long[] z3 = new long[16];
        z3[0] = 1;
        int swap = 0;
        for (int t = 254; t >= 0; t--) {
            int kt = (k[t >>> 3] >>> (t & 7)) & 1;
            swap ^= kt;
            if (swap != 0) {
                long[] tmp = x2;
                x2 = x3;
                x3 = tmp;
                tmp = z2;
                z2 = z3;
                z3 = tmp;
            }
            swap = kt;
            long[] a = fieldAdd(x2, z2);
            long[] aa = fieldMul(a, a);
            long[] b = fieldSub(x2, z2);
            long[] bb = fieldMul(b, b);
            long[] e = fieldSub(aa, bb);
            long[] c = fieldAdd(x3, z3);
            long[] d = fieldSub(x3, z3);
            long[] da = fieldMul(d, a);
            long[] cb = fieldMul(c, b);
            x3 = fieldMul(fieldAdd(da, cb), fieldAdd(da, cb));
            z3 = fieldMul(x1, fieldMul(fieldSub(da, cb), fieldSub(da, cb)));
            x2 = fieldMul(aa, bb);
            z2 = fieldMul(e, fieldAdd(aa, mulSmall(e, 121665)));
        }
        if (swap != 0) {
            long[] tmp = x2;
            x2 = x3;
            x3 = tmp;
            tmp = z2;
            z2 = z3;
            z3 = tmp;
        }
        long[] result = fieldMul(x2, invert(z2));
        return encodeField(result);
    }
}
