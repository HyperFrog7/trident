package org.teavm.classlib.java.util.concurrent;

/** Browser classlib mapping for java.util.concurrent.Semaphore. */
public class TSemaphore {
    private int permits;

    public TSemaphore(int permits) {
        this(permits, false);
    }

    public TSemaphore(int permits, boolean fair) {
        if (permits < 0) {
            throw new IllegalArgumentException("permits < 0");
        }
        this.permits = permits;
    }

    public void acquire() throws InterruptedException {
        while (true) {
            synchronized (this) {
                if (permits > 0) {
                    permits--;
                    return;
                }
            }
            if (Thread.interrupted()) {
                throw new InterruptedException();
            }
            Thread.sleep(1L);
        }
    }

    public void acquire(int permits) throws InterruptedException {
        for (int i = 0; i < permits; i++) {
            acquire();
        }
    }

    public void release() {
        synchronized (this) {
            permits++;
        }
    }

    public void release(int permits) {
        synchronized (this) {
            this.permits += permits;
        }
    }

    public boolean tryAcquire() {
        synchronized (this) {
            if (permits > 0) {
                permits--;
                return true;
            }
            return false;
        }
    }

    public boolean tryAcquire(long timeout, java.util.concurrent.TimeUnit unit) throws InterruptedException {
        long deadline = System.currentTimeMillis() + unit.toMillis(timeout);
        while (true) {
            if (tryAcquire()) {
                return true;
            }
            if (System.currentTimeMillis() >= deadline) {
                return false;
            }
            if (Thread.interrupted()) {
                throw new InterruptedException();
            }
            Thread.sleep(1L);
        }
    }

    public int availablePermits() {
        return permits;
    }
}
