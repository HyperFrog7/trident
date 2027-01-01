package org.apache.log4j;

/** Minimal browser stand-in for org.apache.log4j.Priority. */
public class Priority {
    public static final Priority OFF = new Priority(2147483647, "OFF");
    public static final Priority FATAL = new Priority(50000, "FATAL");
    public static final Priority ERROR = new Priority(40000, "ERROR");
    public static final Priority WARN = new Priority(30000, "WARN");
    public static final Priority INFO = new Priority(20000, "INFO");
    public static final Priority DEBUG = new Priority(10000, "DEBUG");
    public static final Priority TRACE = new Priority(5000, "TRACE");
    public static final Priority ALL = new Priority(-2147483648, "ALL");

    private final int level;
    private final String name;

    protected Priority(int level, String name) {
        this.level = level;
        this.name = name;
    }

    public int toInt() { return level; }
    public int getSyslogEquivalent() { return 0; }
    public boolean isGreaterOrEqual(Priority r) { return level >= r.level; }
    public String toString() { return name; }
}
