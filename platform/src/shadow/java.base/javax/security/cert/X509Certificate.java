package javax.security.cert;

import java.io.InputStream;
import java.math.BigInteger;
import java.security.Principal;
import java.util.Date;

/** Browser stand-in for javax.security.cert.X509Certificate; certificates are unavailable. */
public abstract class X509Certificate extends Certificate {
    protected X509Certificate() {
    }

    public static final X509Certificate getInstance(InputStream in) throws CertificateException {
        throw new CertificateException("X.509 certificates are not available in the browser runtime");
    }

    public static final X509Certificate getInstance(byte[] certData) throws CertificateException {
        throw new CertificateException("X.509 certificates are not available in the browser runtime");
    }

    public abstract void checkValidity() throws CertificateExpiredException, CertificateNotYetValidException;

    public abstract void checkValidity(Date date)
            throws CertificateExpiredException, CertificateNotYetValidException;

    public abstract int getVersion();

    public abstract BigInteger getSerialNumber();

    public abstract Principal getIssuerDN();

    public abstract Principal getSubjectDN();

    public abstract Date getNotBefore();

    public abstract Date getNotAfter();

    public abstract String getSigAlgName();

    public abstract String getSigAlgOID();

    public abstract byte[] getSigAlgParams();
}
