package jdk.jfr;

/** Minimal browser stand-in for jdk.jfr.Recording. */
public class Recording implements AutoCloseable {
    public Recording() {
    }

    public Recording(Configuration configuration) {
    }

    public String getName() {
        return "browser";
    }

    public void start() {
    }

    public boolean stop() {
        return true;
    }

    public boolean isRunning() {
        return false;
    }

    public void close() {
    }

    public long getId() {
        return 0L;
    }

    public java.nio.file.Path getDestination() {
        return null;
    }

    public void setDestination(java.nio.file.Path destination) {
    }
}
