package org.teavm.classlib.java.net;

/** Browser classlib mapping for java.net.Authenticator. */
public abstract class TAuthenticator {
    private static TAuthenticator defaultAuthenticator;

    public TAuthenticator() {
    }

    public static void setDefault(TAuthenticator a) {
        defaultAuthenticator = a;
    }

    public static TAuthenticator getDefault() {
        return defaultAuthenticator;
    }

    public java.net.PasswordAuthentication getPasswordAuthentication() {
        return null;
    }
}
