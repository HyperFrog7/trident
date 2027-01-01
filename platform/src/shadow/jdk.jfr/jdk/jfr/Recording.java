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

    public EventSettings enable(Class<? extends Event> eventClass) {
        return new EventSettings(false);
    }

    public EventSettings disable(Class<? extends Event> eventClass) {
        return new EventSettings(false);
    }

    public EventSettings enable(String name) {
        return new EventSettings(true);
    }

    public EventSettings disable(String name) {
        return new EventSettings(false);
    }

    public void setDumpOnExit(boolean dumpOnExit) {
    }

    public void setToDisk(boolean toDisk) {
    }

    public void setName(String name) {
    }

    public void setMaxSize(long maxSize) {
    }

    public void setMaxAge(java.time.Duration maxAge) {
    }
}
