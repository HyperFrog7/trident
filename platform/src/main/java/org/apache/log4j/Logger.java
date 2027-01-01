package org.apache.log4j;

/** Minimal browser stand-in for org.apache.log4j.Logger; logging is discarded. */
public class Logger {
    private final String name;

    protected Logger(String name) {
        this.name = name;
    }

    public static Logger getLogger(String name) {
        return new Logger(name == null ? "root" : name);
    }

    public static Logger getLogger(Class<?> clazz) {
        return getLogger(clazz != null ? clazz.getName() : "root");
    }

    public static Logger getRootLogger() {
        return new Logger("root");
    }

    public String getName() { return name; }
    public boolean isTraceEnabled() { return false; }
    public boolean isDebugEnabled() { return false; }
    public boolean isInfoEnabled() { return false; }
    public boolean isEnabledFor(Priority level) { return false; }
    public void log(String callerFQCN, Priority level, Object message, Throwable t) { }
    public void trace(Object message) { }
    public void debug(Object message) { }
    public void info(Object message) { }
    public void warn(Object message) { }
    public void error(Object message) { }
    public void debug(Object message, Throwable t) { }
    public void info(Object message, Throwable t) { }
    public void warn(Object message, Throwable t) { }
    public void error(Object message, Throwable t) { }
    public void setLevel(Level level) { }
}
