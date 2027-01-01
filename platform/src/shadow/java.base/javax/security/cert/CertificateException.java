package javax.security.cert;

/** Browser stand-in for javax.security.cert.CertificateException. */
public class CertificateException extends Exception {
    public CertificateException() {
    }

    public CertificateException(String message) {
        super(message);
    }
}
