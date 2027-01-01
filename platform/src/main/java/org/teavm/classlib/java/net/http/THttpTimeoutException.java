package org.teavm.classlib.java.net.http;

/** Browser classlib mapping for java.net.http.HttpTimeoutException. */
public class THttpTimeoutException extends java.io.IOException {
    public THttpTimeoutException(String message) {
        super(message);
    }

    public THttpTimeoutException(String message, Throwable cause) {
        super(message, cause);
    }
}
