package org.apache.logging.log4j;

import org.apache.logging.log4j.message.MessageFactory;
import org.apache.logging.log4j.spi.ExtendedLoggerWrapper;

/** Minimal browser stand-in for org.apache.logging.log4j.LogManager; logging is discarded. */
public final class LogManager {
    private static final MessageFactory FACTORY = new MessageFactory() {
    };

    private LogManager() {
    }

    public static Logger getLogger(String name) {
        return new LoggerImpl(name == null ? "root" : name);
    }

    public static Logger getLogger(Class<?> clazz) {
        return getLogger(clazz != null ? clazz.getName() : "root");
    }

    public static Logger getLogger(String name, MessageFactory messageFactory) {
        return getLogger(name);
    }

    public static Logger getLogger(Class<?> clazz, MessageFactory messageFactory) {
        return getLogger(clazz);
    }

    public static Logger getRootLogger() {
        return getLogger("root");
    }

    private static final class LoggerImpl extends ExtendedLoggerWrapper
            implements org.apache.logging.log4j.Logger {
        private static final long serialVersionUID = 1L;

        LoggerImpl(String name) {
            super(new org.apache.logging.log4j.spi.ExtendedLogger() {
                @Override public String getName() { return name; }
                @Override public MessageFactory getMessageFactory() { return FACTORY; }
                @Override public boolean isEnabled(Level level, String message) { return false; }
                @Override public boolean isEnabled(Level level) { return false; }
                @Override public void log(Level level, String message) { }
                @Override public void log(Level level, String message, Object p0) { }
                @Override public void log(Level level, String message, Object p0, Object p1) { }
                @Override public void log(Level level, String message, Object... params) { }
                @Override public void log(Level level, String message, Throwable t) { }
            }, name, FACTORY);
        }
    }
}
