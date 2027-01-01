package org.teavm.classlib.java.util.concurrent;

/** Browser classlib mapping for java.util.concurrent.RejectedExecutionException. */
public class TRejectedExecutionException extends RuntimeException {
    public TRejectedExecutionException() {
        super();
    }

    public TRejectedExecutionException(String message) {
        super(message);
    }

    public TRejectedExecutionException(String message, Throwable cause) {
        super(message, cause);
    }

    public TRejectedExecutionException(Throwable cause) {
        super(cause);
    }
}
