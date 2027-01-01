package org.teavm.classlib.java.util.concurrent.locks;

import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.locks.ReadWriteLock;

/** Browser classlib mapping for java.util.concurrent.locks.StampedLock. */
public class TStampedLock {
    private final ReentrantLock readLock = new ReentrantLock();
    private final ReentrantLock writeLock = new ReentrantLock();
    private long stamp;

    public TStampedLock() {
    }

    public long writeLock() {
        writeLock.lock();
        return ++stamp;
    }

    public long tryWriteLock() {
        if (!writeLock.tryLock()) {
            return 0L;
        }
        return ++stamp;
    }

    public long tryWriteLock(long time, java.util.concurrent.TimeUnit unit) throws InterruptedException {
        if (!writeLock.tryLock(time, unit)) {
            return 0L;
        }
        return ++stamp;
    }

    public long writeLockInterruptibly() throws InterruptedException {
        writeLock.lockInterruptibly();
        return ++stamp;
    }

    public long readLock() {
        readLock.lock();
        return ++stamp;
    }

    public long tryReadLock() {
        if (!readLock.tryLock()) {
            return 0L;
        }
        return ++stamp;
    }

    public void unlockWrite(long stamp) {
        writeLock.unlock();
    }

    public void unlockRead(long stamp) {
        readLock.unlock();
    }

    public void unlock(long stamp) {
        if (writeLock.isHeldByCurrentThread()) {
            writeLock.unlock();
        } else if (readLock.isHeldByCurrentThread()) {
            readLock.unlock();
        }
    }

    public boolean tryUnlockWrite() {
        if (writeLock.isHeldByCurrentThread()) {
            writeLock.unlock();
            return true;
        }
        return false;
    }

    public boolean tryUnlockRead() {
        if (readLock.isHeldByCurrentThread()) {
            readLock.unlock();
            return true;
        }
        return false;
    }

    public boolean isWriteLocked() {
        return writeLock.isLocked();
    }

    public boolean isReadLocked() {
        return readLock.isLocked();
    }

    public Lock asReadLock() {
        return new Lock() {
            @Override public void lock() { readLock(); }
            @Override public void lockInterruptibly() throws InterruptedException { readLockInterruptibly(); }
            @Override public boolean tryLock() { return tryReadLock() != 0L; }
            @Override public boolean tryLock(long time, java.util.concurrent.TimeUnit unit) { return false; }
            @Override public void unlock() { readLock.unlock(); }
            @Override public java.util.concurrent.locks.Condition newCondition() {
                throw new UnsupportedOperationException();
            }
        };
    }

    public Lock asWriteLock() {
        return new Lock() {
            @Override public void lock() { writeLock(); }
            @Override public void lockInterruptibly() throws InterruptedException { writeLockInterruptibly(); }
            @Override public boolean tryLock() { return tryWriteLock() != 0L; }
            @Override public boolean tryLock(long time, java.util.concurrent.TimeUnit unit) { return false; }
            @Override public void unlock() { writeLock.unlock(); }
            @Override public java.util.concurrent.locks.Condition newCondition() {
                throw new UnsupportedOperationException();
            }
        };
    }

    public ReadWriteLock asReadWriteLock() {
        return new ReadWriteLock() {
            @Override public Lock readLock() { return asReadLock(); }
            @Override public Lock writeLock() { return asWriteLock(); }
        };
    }

    public long tryConvertToWriteLock(long stamp) {
        return 0L;
    }

    public long readLockInterruptibly() throws InterruptedException {
        readLock.lockInterruptibly();
        return ++stamp;
    }
}
