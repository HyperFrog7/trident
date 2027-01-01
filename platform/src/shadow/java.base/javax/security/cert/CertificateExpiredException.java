package javax.security.cert;

/** Browser stand-in for javax.security.cert.CertificateExpiredException. */
public class CertificateExpiredException extends CertificateException {
    public CertificateExpiredException() {
    }

    public CertificateExpiredException(String message) {
        super(message);
    }
}
