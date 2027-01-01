package org.apache.log4j;

/** Minimal browser stand-in for org.apache.log4j.Level. */
public class Level extends Priority {
    public static final Level OFF = new Level(2147483647, "OFF");
    public static final Level FATAL = new Level(50000, "FATAL");
    public static final Level ERROR = new Level(40000, "ERROR");
    public static final Level WARN = new Level(30000, "WARN");
    public static final Level INFO = new Level(20000, "INFO");
    public static final Level DEBUG = new Level(10000, "DEBUG");
    public static final Level TRACE = new Level(5000, "TRACE");
    public static final Level ALL = new Level(-2147483648, "ALL");

    protected Level(int level, String name) {
        super(level, name);
    }
}
