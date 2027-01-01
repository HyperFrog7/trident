package org.slf4j;

import dev.trident.logging.TridentLogger;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.helpers.BasicMarkerFactory;
import org.slf4j.helpers.NOPMDCAdapter;
import org.slf4j.spi.MDCAdapter;
import org.slf4j.spi.SLF4JServiceProvider;

public final class LoggerFactory {
   private static final Map<String, Logger> LOGGERS = new HashMap<>();
   private static final String REQUESTED_API_VERSION = "2.0.99";
   private static final ILoggerFactory LOGGER_FACTORY = LoggerFactory::getLogger;
   private static final SLF4JServiceProvider PROVIDER = new SLF4JServiceProvider() {
      private final IMarkerFactory markerFactory = new BasicMarkerFactory();
      private final MDCAdapter mdcAdapter = new NOPMDCAdapter();

      @Override
      public ILoggerFactory getLoggerFactory() {
         return LOGGER_FACTORY;
      }

      @Override
      public IMarkerFactory getMarkerFactory() {
         return markerFactory;
      }

      @Override
      public MDCAdapter getMDCAdapter() {
         return mdcAdapter;
      }

      @Override
      public String getRequestedApiVersion() {
         return REQUESTED_API_VERSION;
      }

      @Override
      public void initialize() {
      }
   };

   private LoggerFactory() {
   }

   public static Logger getLogger(final String name) {
      return LOGGERS.computeIfAbsent(name == null ? "root" : name, TridentLogger::new);
   }

   public static Logger getLogger(final Class<?> type) {
      return getLogger(type.getName());
   }

   public static ILoggerFactory getILoggerFactory() {
      return LOGGER_FACTORY;
   }

   static SLF4JServiceProvider getProvider() {
      return PROVIDER;
   }

   public static String getRequestedApiVersion() {
      return REQUESTED_API_VERSION;
   }
}
