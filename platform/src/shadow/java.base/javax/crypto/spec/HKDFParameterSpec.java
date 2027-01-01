package javax.crypto.spec;

import java.security.spec.AlgorithmParameterSpec;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.crypto.SecretKey;

/** Browser stand-in for javax.crypto.spec.HKDFParameterSpec. */
public interface HKDFParameterSpec extends AlgorithmParameterSpec {
    static Builder ofExtract() {
        return new Builder();
    }

    static Expand expandOnly(SecretKey prk, byte[] info, int length) {
        return new Expand(prk, info, length);
    }

    final class RawKey implements SecretKey {
        private final String algorithm;
        private final byte[] bytes;

        public RawKey(String algorithm, byte[] bytes) {
            this.algorithm = algorithm;
            this.bytes = bytes == null ? new byte[0] : bytes.clone();
        }

        public String getAlgorithm() {
            return algorithm;
        }

        public String getFormat() {
            return "RAW";
        }

        public byte[] getEncoded() {
            return bytes.clone();
        }
    }

    final class Builder {
        private final List<SecretKey> ikms = new ArrayList<>();
        private final List<SecretKey> salts = new ArrayList<>();

        private Builder() {
        }

        public Extract extractOnly() {
            return new Extract(Collections.unmodifiableList(new ArrayList<>(ikms)),
                    Collections.unmodifiableList(new ArrayList<>(salts)));
        }

        public ExtractThenExpand thenExpand(byte[] info, int length) {
            return new ExtractThenExpand(extractOnly(), info, length);
        }

        public Builder addIKM(SecretKey key) {
            if (key == null) {
                throw new NullPointerException("key");
            }
            ikms.add(key);
            return this;
        }

        public Builder addIKM(byte[] bytes) {
            if (bytes == null) {
                throw new NullPointerException("bytes");
            }
            ikms.add(new RawKey("RAW", bytes));
            return this;
        }

        public Builder addSalt(SecretKey key) {
            if (key == null) {
                throw new NullPointerException("key");
            }
            salts.add(key);
            return this;
        }

        public Builder addSalt(byte[] bytes) {
            if (bytes == null) {
                throw new NullPointerException("bytes");
            }
            salts.add(new RawKey("RAW", bytes));
            return this;
        }
    }

    final class Extract implements HKDFParameterSpec {
        private final List<SecretKey> ikms;
        private final List<SecretKey> salts;

        private Extract(List<SecretKey> ikms, List<SecretKey> salts) {
            this.ikms = ikms;
            this.salts = salts;
        }

        public List<SecretKey> ikms() {
            return ikms;
        }

        public List<SecretKey> salts() {
            return salts;
        }
    }

    final class Expand implements HKDFParameterSpec {
        private final SecretKey prk;
        private final byte[] info;
        private final int length;

        private Expand(SecretKey prk, byte[] info, int length) {
            this.prk = prk;
            this.info = info == null ? new byte[0] : info.clone();
            this.length = length;
        }

        public SecretKey prk() {
            return prk;
        }

        public byte[] info() {
            return info.clone();
        }

        public int length() {
            return length;
        }
    }

    final class ExtractThenExpand implements HKDFParameterSpec {
        private final Extract extract;
        private final byte[] info;
        private final int length;

        private ExtractThenExpand(Extract extract, byte[] info, int length) {
            this.extract = extract;
            this.info = info == null ? new byte[0] : info.clone();
            this.length = length;
        }

        public List<SecretKey> ikms() {
            return extract.ikms();
        }

        public List<SecretKey> salts() {
            return extract.salts();
        }

        public byte[] info() {
            return info.clone();
        }

        public int length() {
            return length;
        }
    }
}
