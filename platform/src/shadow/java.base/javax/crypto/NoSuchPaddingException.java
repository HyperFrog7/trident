package javax.crypto;

/** Browser stand-in for javax.crypto.NoSuchPaddingException. */
public class NoSuchPaddingException extends java.security.GeneralSecurityException {
    public NoSuchPaddingException() {
    }

    public NoSuchPaddingException(String message) {
        super(message);
    }
}
