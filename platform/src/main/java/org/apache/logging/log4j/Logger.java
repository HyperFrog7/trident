package org.apache.logging.log4j;

/** Minimal browser stand-in for org.apache.logging.log4j.Logger. */
public interface Logger extends org.apache.logging.log4j.spi.ExtendedLogger {
    @Override String getName();
    @Override org.apache.logging.log4j.message.MessageFactory getMessageFactory();
}
