package javax.crypto;

/** Browser stand-in for javax.crypto.ShortBufferException. */
public class ShortBufferException extends java.security.GeneralSecurityException {
    public ShortBufferException() {
    }

    public ShortBufferException(String message) {
        super(message);
    }
}
