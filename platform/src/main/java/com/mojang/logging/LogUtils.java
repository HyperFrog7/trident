package com.mojang.logging;

import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.Marker;
import org.slf4j.MarkerFactory;
import org.slf4j.event.Level;

public class LogUtils {
   public static final String FATAL_MARKER_ID = "FATAL";
   public static final Marker FATAL_MARKER = MarkerFactory.getMarker(FATAL_MARKER_ID);
   private static final Logger LOGGER = LoggerFactory.getLogger("minecraft");

   public LogUtils() {
   }

   public static boolean isLoggerActive() {
      return true;
   }

   public static void configureRootLoggingLevel(final Level level) {
   }

   public static Object defer(final Supplier<Object> supplier) {
      return new Object() {
         @Override
         public String toString() {
            return String.valueOf(supplier.get());
         }
      };
   }

   public static Logger getLogger() {
      return LOGGER;
   }
}
