package jdk.jfr;

/** Minimal browser stand-in for jdk.jfr.Recording. */
public class Recording implements AutoCloseable {
    public Recording() {
    }
    public String getName() { return "browser"; }
    public void start() { }
    public void stop() { }
    public boolean isRunning() { return false; }
    public void close() { }
}
