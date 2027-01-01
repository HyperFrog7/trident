package org.teavm.classlib.java.util.concurrent;

/** Browser classlib mapping for java.util.concurrent.CountDownLatch. */
public class TCountDownLatch {
    private int count;

    public TCountDownLatch(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("count < 0");
        }
        this.count = count;
    }

    public void await() throws InterruptedException {
        while (count > 0) {
            if (Thread.interrupted()) {
                throw new InterruptedException();
            }
            Thread.sleep(1L);
        }
    }

    public boolean await(long timeout, java.util.concurrent.TimeUnit unit) throws InterruptedException {
        long deadline = System.currentTimeMillis() + unit.toMillis(timeout);
        while (count > 0) {
            if (Thread.interrupted()) {
                throw new InterruptedException();
            }
            if (System.currentTimeMillis() >= deadline) {
                return false;
            }
            Thread.sleep(1L);
        }
        return true;
    }

    public void countDown() {
        if (count > 0) {
            count--;
        }
    }

    public long getCount() {
        return count;
    }

    @Override
    public String toString() {
        return "CountDownLatch[" + count + "]";
    }
}
