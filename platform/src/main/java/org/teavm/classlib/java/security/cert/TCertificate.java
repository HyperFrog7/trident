package org.teavm.classlib.java.security.cert;

/** Browser classlib mapping for java.security.cert.Certificate. */
public abstract class TCertificate {
    public byte[] getEncoded() throws java.security.cert.CertificateEncodingException {
        return new byte[0];
    }

    public void verify(java.security.PublicKey key) throws java.security.cert.CertificateException,
            java.security.NoSuchAlgorithmException, java.security.InvalidKeyException,
            java.security.NoSuchProviderException, java.security.SignatureException {
    }

    public void verify(java.security.PublicKey key, String sigProvider) throws java.security.cert.CertificateException,
            java.security.NoSuchAlgorithmException, java.security.InvalidKeyException,
            java.security.NoSuchProviderException, java.security.SignatureException {
    }

    public String toString() {
        return "Certificate";
    }
}
