package javax.crypto;

import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.spec.AlgorithmParameterSpec;
import java.util.List;
import javax.crypto.spec.HKDFParameterSpec;

/** Browser stand-in for javax.crypto.KDF with real HKDF-SHA256. */
public final class KDF {
    private static final int HASH_LEN = 32;

    private final String algorithm;

    private KDF(String algorithm) {
        this.algorithm = algorithm;
    }

    public String getAlgorithm() {
        return algorithm;
    }

    public String getProviderName() {
        return "browser";
    }

    public static KDF getInstance(String algorithm) throws NoSuchAlgorithmException {
        if (algorithm == null) {
            throw new NoSuchAlgorithmException("null algorithm");
        }
        if (!algorithm.equalsIgnoreCase("HKDF-SHA256")) {
            throw new NoSuchAlgorithmException("Unsupported KDF: " + algorithm);
        }
        return new KDF(algorithm);
    }

    public SecretKey deriveKey(String algorithm, AlgorithmParameterSpec spec)
            throws InvalidAlgorithmParameterException, NoSuchAlgorithmException {
        byte[] data = deriveData(spec);
        return new HKDFParameterSpec.RawKey(algorithm, data);
    }

    public byte[] deriveData(AlgorithmParameterSpec spec) throws InvalidAlgorithmParameterException {
        try {
            if (spec instanceof HKDFParameterSpec.Extract) {
                HKDFParameterSpec.Extract extract = (HKDFParameterSpec.Extract) spec;
                return extract(extract.ikms(), extract.salts());
            }
            if (spec instanceof HKDFParameterSpec.Expand) {
                HKDFParameterSpec.Expand expand = (HKDFParameterSpec.Expand) spec;
                return expand(expand.prk().getEncoded(), expand.info(), expand.length());
            }
            if (spec instanceof HKDFParameterSpec.ExtractThenExpand) {
                HKDFParameterSpec.ExtractThenExpand extract = (HKDFParameterSpec.ExtractThenExpand) spec;
                byte[] prk = extract(extract.ikms(), extract.salts());
                return expand(prk, extract.info(), extract.length());
            }
        } catch (InvalidKeyException e) {
            throw new InvalidAlgorithmParameterException(e.getMessage());
        }
        throw new InvalidAlgorithmParameterException("Unsupported HKDF parameters");
    }

    private static byte[] extract(List<SecretKey> ikms, List<SecretKey> salts) throws InvalidKeyException {
        byte[] salt = new byte[HASH_LEN];
        if (!salts.isEmpty()) {
            int total = 0;
            for (SecretKey saltKey : salts) {
                total += saltKey.getEncoded().length;
            }
            salt = new byte[total];
            int offset = 0;
            for (SecretKey saltKey : salts) {
                byte[] bytes = saltKey.getEncoded();
                System.arraycopy(bytes, 0, salt, offset, bytes.length);
                offset += bytes.length;
            }
        }
        int ikmLength = 0;
        for (SecretKey ikm : ikms) {
            ikmLength += ikm.getEncoded().length;
        }
        byte[] ikm = new byte[ikmLength];
        int offset = 0;
        for (SecretKey key : ikms) {
            byte[] bytes = key.getEncoded();
            System.arraycopy(bytes, 0, ikm, offset, bytes.length);
            offset += bytes.length;
        }
        Mac mac;
        try {
            mac = Mac.getInstance("HmacSHA256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        mac.init(new HKDFParameterSpec.RawKey("RAW", salt));
        return mac.doFinal(ikm);
    }

    private static byte[] expand(byte[] prk, byte[] info, int length) throws InvalidKeyException {
        if (length < 0 || length > 255 * HASH_LEN) {
            throw new IllegalArgumentException("Invalid HKDF output length: " + length);
        }
        byte[] output = new byte[length];
        byte[] previous = new byte[0];
        int offset = 0;
        int counter = 1;
        Mac mac;
        try {
            mac = Mac.getInstance("HmacSHA256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        mac.init(new HKDFParameterSpec.RawKey("RAW", prk));
        while (offset < length) {
            mac.update(previous);
            mac.update(info);
            mac.update((byte) counter);
            byte[] block = mac.doFinal();
            previous = block;
            int copy = Math.min(block.length, length - offset);
            System.arraycopy(block, 0, output, offset, copy);
            offset += copy;
            counter++;
        }
        return output;
    }
}
