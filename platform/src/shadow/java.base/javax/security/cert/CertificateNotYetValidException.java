package javax.security.cert;

/** Browser stand-in for javax.security.cert.CertificateNotYetValidException. */
public class CertificateNotYetValidException extends CertificateException {
    public CertificateNotYetValidException() {
    }

    public CertificateNotYetValidException(String message) {
        super(message);
    }
}
