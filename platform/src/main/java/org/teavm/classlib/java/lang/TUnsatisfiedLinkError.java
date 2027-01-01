package org.teavm.classlib.java.lang;

/** Browser classlib mapping for java.lang.UnsatisfiedLinkError. */
public class TUnsatisfiedLinkError extends LinkageError {
    public TUnsatisfiedLinkError() {
        super();
    }

    public TUnsatisfiedLinkError(String message) {
        super(message);
    }
}
