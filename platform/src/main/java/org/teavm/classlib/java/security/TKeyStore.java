package org.teavm.classlib.java.security;

import java.io.File;
import java.io.InputStream;
import java.util.Collections;
import java.util.Enumeration;

/** Browser classlib mapping for java.security.KeyStore. */
public class TKeyStore {
    private TKeyStore() {
    }

    public static String getDefaultType() {
        return "PKCS12";
    }

    public static TKeyStore getInstance(final String type) throws TKeyStoreException {
        return new TKeyStore();
    }

    public void load(final InputStream stream, final char[] password) throws TKeyStoreException {
        throw new TKeyStoreException("Key stores are unavailable in the browser runtime");
    }

    public void load(final File file, final char[] password) throws TKeyStoreException {
        throw new TKeyStoreException("Key stores are unavailable in the browser runtime");
    }

    public boolean isKeyEntry(final String alias) {
        return false;
    }

    public boolean isCertificateEntry(final String alias) {
        return false;
    }

    public TKey getKey(final String alias, final char[] password) {
        return null;
    }

    public Enumeration<String> aliases() {
        return Collections.emptyEnumeration();
    }
}
