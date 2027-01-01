package javax.crypto;

/** Browser stand-in for javax.crypto.IllegalBlockSizeException. */
public class IllegalBlockSizeException extends java.security.GeneralSecurityException {
    public IllegalBlockSizeException() {
    }

    public IllegalBlockSizeException(String message) {
        super(message);
    }
}
