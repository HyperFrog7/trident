package javax.crypto.spec;

/** Browser stand-in for javax.crypto.spec.IvParameterSpec. */
public class IvParameterSpec implements java.security.spec.AlgorithmParameterSpec {
    private final byte[] iv;

    public IvParameterSpec(byte[] iv) {
        this(iv, 0, iv.length);
    }

    public IvParameterSpec(byte[] iv, int offset, int len) {
        if (iv == null) {
            throw new NullPointerException("iv");
        }
        if (offset < 0 || len < 0 || len > iv.length - offset) {
            throw new IllegalArgumentException("Invalid offset/length combination");
        }
        this.iv = new byte[len];
        System.arraycopy(iv, offset, this.iv, 0, len);
    }

    public byte[] getIV() {
        return iv.clone();
    }
}
