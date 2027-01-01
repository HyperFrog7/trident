package javax.crypto;

import java.security.InvalidAlgorithmParameterException;
import java.security.NoSuchAlgorithmException;
import java.security.spec.AlgorithmParameterSpec;
import javax.crypto.spec.HKDFParameterSpec;

/** Browser stand-in for javax.crypto.KDF. */
public final class KDF {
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
        if (spec instanceof HKDFParameterSpec.Expand expand) {
            return new byte[Math.max(0, expand.length())];
        }
        if (spec instanceof HKDFParameterSpec.ExtractThenExpand extract) {
            return new byte[Math.max(0, extract.length())];
        }
        throw new InvalidAlgorithmParameterException("Unsupported HKDF parameters");
    }
}
