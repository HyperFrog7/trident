package org.teavm.classlib.java.util.concurrent.atomic;

/** Browser classlib mapping for java.util.concurrent.atomic.LongAdder. */
public class TLongAdder extends Number {
    private long value;

    public TLongAdder() {
    }

    public void add(long x) {
        synchronized (this) {
            value += x;
        }
    }

    public void increment() {
        add(1L);
    }

    public void decrement() {
        add(-1L);
    }

    public long sum() {
        synchronized (this) {
            return value;
        }
    }

    public void reset() {
        synchronized (this) {
            value = 0L;
        }
    }

    public long sumThenReset() {
        synchronized (this) {
            long result = value;
            value = 0L;
            return result;
        }
    }

    public long longValue() {
        return sum();
    }

    @Override public int intValue() { return (int) sum(); }
    @Override public float floatValue() { return sum(); }
    @Override public double doubleValue() { return sum(); }
}
