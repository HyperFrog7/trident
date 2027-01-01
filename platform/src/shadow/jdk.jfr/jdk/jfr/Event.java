package jdk.jfr;

/** Minimal browser stand-in for jdk.jfr.Event; JFR is not recorded. */
public class Event {
    protected Event() {
    }

    public void begin() { }
    public void end() { }
    public void commit() { }
    public boolean isEnabled() { return false; }
    public boolean shouldCommit() { return false; }
    public void set(String name, int value) { }
    public void set(String name, long value) { }
    public void set(String name, float value) { }
    public void set(String name, double value) { }
    public void set(String name, boolean value) { }
    public void set(String name, char value) { }
    public void set(String name, byte value) { }
    public void set(String name, short value) { }
    public void set(String name, String value) { }
    public void set(String name, Class<?> value) { }
    public void set(String name, Object value) { }
    public boolean hasField(String name) { return false; }
}
