package dev.trident.logging;

import dev.trident.browser.Js;
import org.slf4j.Logger;
import org.slf4j.Marker;
import org.slf4j.event.Level;
import org.slf4j.helpers.LegacyAbstractLogger;
import org.slf4j.helpers.MessageFormatter;

public final class TridentLogger extends LegacyAbstractLogger {
   public TridentLogger(final String name) {
      this.name = name;
   }

   @Override
   public boolean isTraceEnabled() {
      return false;
   }

   @Override
   public boolean isDebugEnabled() {
      return false;
   }

   @Override
   public boolean isInfoEnabled() {
      return true;
   }

   @Override
   public boolean isWarnEnabled() {
      return true;
   }

   @Override
   public boolean isErrorEnabled() {
      return true;
   }

   @Override
   protected String getFullyQualifiedCallerName() {
      return "dev.trident.logging.TridentLogger";
   }

   @Override
   protected void handleNormalizedLoggingCall(final Level level, final Marker marker, final String message,
      final Object[] arguments, final Throwable throwable) {
      String formatted = arguments == null || arguments.length == 0
         ? message
         : MessageFormatter.basicArrayFormat(message, arguments);
      String line = "[" + level.name() + "] " + this.name + ": " + formatted;
      if (level == Level.ERROR || level == Level.WARN) {
         Js.error(line + (throwable != null ? " " + throwable : ""));
      } else {
         Js.log(line + (throwable != null ? " " + throwable : ""));
      }
   }
}
