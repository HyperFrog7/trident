package javax.crypto;

/** Browser stand-in for javax.crypto.BadPaddingException. */
public class BadPaddingException extends java.security.GeneralSecurityException {
    public BadPaddingException() {
    }

    public BadPaddingException(String message) {
        super(message);
    }
}
