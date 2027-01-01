package org.apache.logging.log4j;

/** Minimal browser stand-in for org.apache.logging.log4j.Level. */
public final class Level {
    public static final Level OFF = new Level("OFF", 2147483647);
    public static final Level FATAL = new Level("FATAL", 50000);
    public static final Level ERROR = new Level("ERROR", 40000);
    public static final Level WARN = new Level("WARN", 30000);
    public static final Level INFO = new Level("INFO", 20000);
    public static final Level DEBUG = new Level("DEBUG", 10000);
    public static final Level TRACE = new Level("TRACE", 5000);
    public static final Level ALL = new Level("ALL", -2147483648);

    private final String name;
    private final int intLevel;

    private Level(String name, int intLevel) {
        this.name = name;
        this.intLevel = intLevel;
    }

    public String name() { return name; }
    public int intLevel() { return intLevel; }
    public String toString() { return name; }
}
