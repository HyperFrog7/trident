package org.teavm.classlib.java.util.concurrent;

/** Browser classlib mapping for java.util.concurrent.RejectedExecutionHandler. */
public interface TRejectedExecutionHandler {
    void rejectedExecution(Runnable r, java.util.concurrent.ThreadPoolExecutor executor);
}
