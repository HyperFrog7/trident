package org.teavm.classlib.java.lang;

/** Browser classlib mapping for java.lang.ExceptionInInitializerError. */
public class TExceptionInInitializerError extends LinkageError {
    public TExceptionInInitializerError() {
        super();
    }

    public TExceptionInInitializerError(String message) {
        super(message);
    }

    public TExceptionInInitializerError(Throwable thrown) {
        super();
        initCause(thrown);
    }

    public TExceptionInInitializerError(String message, Throwable thrown) {
        super(message);
        initCause(thrown);
    }

    public Throwable getException() {
        return getCause();
    }
}
