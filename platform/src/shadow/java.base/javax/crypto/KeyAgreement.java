package javax.crypto;

import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.Key;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.AlgorithmParameterSpec;

/** Browser stand-in for javax.crypto.KeyAgreement with real X25519. */
public class KeyAgreement {
    private final String algorithm;
    private byte[] privateKey;
    private byte[] secret;

    private KeyAgreement(String algorithm) {
        this.algorithm = algorithm;
    }

    public static final KeyAgreement getInstance(String algorithm) throws NoSuchAlgorithmException {
        if (algorithm == null) {
            throw new NoSuchAlgorithmException("null algorithm");
        }
        if (!algorithm.equalsIgnoreCase("XDH")) {
            throw new NoSuchAlgorithmException("Unsupported key agreement: " + algorithm);
        }
        return new KeyAgreement("XDH");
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
        byte[] encoded = key.getEncoded();
        if (encoded == null) {
            throw new InvalidKeyException("Key does not support encoding");
        }
        if (encoded.length == 32) {
            privateKey = encoded.clone();
            secret = null;
            return;
        }
        byte[] prefix = {
            0x30, 0x2e, 0x02, 0x01, 0x00, 0x30, 0x05, 0x06, 0x03, 0x2b, 0x65, 0x6e,
            0x04, 0x22, 0x04, 0x20
        };
        if (encoded.length != 48) {
            throw new InvalidKeyException("Unsupported X25519 private key encoding");
        }
        for (int i = 0; i < prefix.length; i++) {
            if (encoded[i] != prefix[i]) {
                throw new InvalidKeyException("Unsupported X25519 private key encoding");
            }
        }
        privateKey = new byte[32];
        System.arraycopy(encoded, 16, privateKey, 0, 32);
        secret = null;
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
        if (privateKey == null) {
            throw new IllegalStateException("KeyAgreement is not initialized");
        }
        byte[] encoded = key.getEncoded();
        if (encoded == null) {
            throw new InvalidKeyException("Key does not support encoding");
        }
        byte[] publicKey = new byte[32];
        if (encoded.length == 32) {
            System.arraycopy(encoded, 0, publicKey, 0, 32);
        } else {
            byte[] prefix = {
                0x30, 0x2a, 0x30, 0x05, 0x06, 0x03, 0x2b, 0x65, 0x6e, 0x03, 0x21, 0x00
            };
            if (encoded.length != 44) {
                throw new InvalidKeyException("Unsupported X25519 public key encoding");
            }
            for (int i = 0; i < prefix.length; i++) {
                if (encoded[i] != prefix[i]) {
                    throw new InvalidKeyException("Unsupported X25519 public key encoding");
                }
            }
            System.arraycopy(encoded, 12, publicKey, 0, 32);
        }
        byte[] shared = x25519(privateKey, publicKey);
        boolean allZero = true;
        for (int i = 0; i < shared.length; i++) {
            if (shared[i] != 0) {
                allZero = false;
                break;
            }
        }
        if (allZero) {
            throw new InvalidKeyException("Invalid X25519 public key");
        }
        secret = lastPhase ? shared : null;
        return null;
    }

    public final byte[] generateSecret() {
        if (secret == null) {
            throw new IllegalStateException("Key agreement is not complete");
        }
        return secret.clone();
    }

    public final int generateSecret(byte[] sharedSecret, int offset) throws ShortBufferException {
        byte[] value = generateSecret();
        if (sharedSecret == null || sharedSecret.length - offset < value.length) {
            throw new ShortBufferException("Output buffer too small");
        }
        System.arraycopy(value, 0, sharedSecret, offset, value.length);
        return value.length;
    }

    public final SecretKey generateSecret(String algorithm) {
        return new javax.crypto.spec.HKDFParameterSpec.RawKey(algorithm, generateSecret());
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
