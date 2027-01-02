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
      // The vanilla asset tree ships without sound files, so the sound engine logs
      // one warning per registered event during reload; skip that console burst.
      if (level == Level.WARN && "Missing sound for event: {}".equals(message)) {
         return;
      }
      String formatted = arguments == null || arguments.length == 0
         ? message
         : MessageFormatter.basicArrayFormat(message, arguments);
      String line = "[" + level.name() + "] " + this.name + ": " + formatted;
      if (level == Level.ERROR || level == Level.WARN) {
         Js.error(line + describe(throwable));
      } else {
         Js.log(line + describe(throwable));
      }
   }

   private static String describe(final Throwable throwable) {
      if (throwable == null) {
         return "";
      }
      StringBuilder out = new StringBuilder();
      Throwable current = throwable;
      for (int depth = 0; current != null && depth < 8; depth++) {
         out.append(depth == 0 ? " " : "\nCaused by: ").append(current);
         StackTraceElement[] frames = current.getStackTrace();
         int limit = Math.min(frames.length, 48);
         for (int i = 0; i < limit; i++) {
            out.append("\n    at ").append(frames[i]);
         }
         if (frames.length > limit) {
            out.append("\n    ... ").append(frames.length - limit).append(" more");
         }
         Throwable next = current.getCause();
         if (next == current) {
            break;
         }
         current = next;
      }
      return out.toString();
   }
}
