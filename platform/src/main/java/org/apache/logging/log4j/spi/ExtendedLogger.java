package org.apache.logging.log4j.spi;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.message.MessageFactory;

/** Minimal browser stand-in for org.apache.logging.log4j.spi.ExtendedLogger. */
public interface ExtendedLogger {
    String getName();
    MessageFactory getMessageFactory();
    boolean isEnabled(Level level, String message);
    boolean isEnabled(Level level);
    void log(Level level, String message);
    void log(Level level, String message, Object p0);
    void log(Level level, String message, Object p0, Object p1);
    void log(Level level, String message, Object... params);
    void log(Level level, String message, Throwable t);
}
