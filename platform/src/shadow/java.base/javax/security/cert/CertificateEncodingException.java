package javax.security.cert;

/** Browser stand-in for javax.security.cert.CertificateEncodingException. */
public class CertificateEncodingException extends CertificateException {
    public CertificateEncodingException() {
    }

    public CertificateEncodingException(String message) {
        super(message);
    }
}
