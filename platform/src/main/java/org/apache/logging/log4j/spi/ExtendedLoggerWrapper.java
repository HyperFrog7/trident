package org.apache.logging.log4j.spi;

import java.io.Serializable;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.message.MessageFactory;

/** Minimal browser stand-in for org.apache.logging.log4j.spi.ExtendedLoggerWrapper. */
public class ExtendedLoggerWrapper implements org.apache.logging.log4j.Logger, Serializable {
    private static final long serialVersionUID = 1L;
    private final ExtendedLogger logger;
    private final String name;
    private final MessageFactory messageFactory;

    protected ExtendedLoggerWrapper(ExtendedLogger logger, String name, MessageFactory messageFactory) {
        this.logger = logger;
        this.name = name == null ? logger.getName() : name;
        this.messageFactory = messageFactory;
    }

    @Override public String getName() { return name; }
    @Override public MessageFactory getMessageFactory() { return messageFactory; }
    @Override public boolean isEnabled(Level level, String message) { return false; }
    @Override public boolean isEnabled(Level level) { return false; }
    @Override public void log(Level level, String message) { }
    @Override public void log(Level level, String message, Object p0) { }
    @Override public void log(Level level, String message, Object p0, Object p1) { }
    @Override public void log(Level level, String message, Object... params) { }
    @Override public void log(Level level, String message, Throwable t) { }
}
