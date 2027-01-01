package net.minecraft;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class SystemReport {
   public static final long BYTES_PER_MEBIBYTE = 1048576L;
   private static String versionName = "Unknown";
   private static String versionId = "Unknown";
   private static String debugFlagPrefix = "MC_DEBUG_";
   private final List<CrashReportCategory.Entry> entries = new ArrayList<>();

   public static void setVersionDetails(final String name, final String id, final String debugPrefix) {
      versionName = name;
      versionId = id;
      debugFlagPrefix = debugPrefix;
   }

   public SystemReport() {
      this.setDetail("Minecraft Version", versionName);
      this.setDetail("Minecraft Version ID", versionId);
      this.setDetail("Operating System", "Browser");
      this.setDetail("Java Version", "TeaVM", (Object)null);
      this.setDetail("Java VM Version", "Trident WebAssembly", (Object)null);
      this.setDetail("Memory", "managed by browser");
      this.setDetail("Memory (heap)", "managed by browser");
      this.setDetail("Memory (non-heap)", "managed by browser");
      this.setDetail("CPUs", () -> String.valueOf(Runtime.getRuntime().availableProcessors()));
      this.setDetail("JVM Flags", "");
      this.setDetail("Debug Flags", "");
   }

   private void setDetail(final String key, final String value, final Object ignored) {
      this.setDetail(key, value);
   }

   public void setDetail(final String key, final String value) {
      this.entries.add(new CrashReportCategory.Entry(key, value));
   }

   public void setDetail(final String key, final CrashReportDetail<Object> valueSupplier) {
      try {
         this.entries.add(new CrashReportCategory.Entry(key, valueSupplier.call()));
      } catch (Throwable throwable) {
         this.entries.add(new CrashReportCategory.Entry(key, throwable));
      }
   }

   public static float sizeInMiB(final long bytes) {
      return (float)bytes / 1048576.0F;
   }

   public void appendToCrashReportString(final StringBuilder builder) {
      builder.append("-- ").append("System Details").append(" --\n");
      builder.append("Details:");
      this.entries.forEach(entry -> {
         builder.append("\n\t");
         builder.append(entry.key());
         builder.append(": ");
         builder.append(entry.value());
      });
   }

   public String toLineSeparatedString() {
      return this.entries.stream().map(entry -> entry.key() + ": " + entry.value())
         .collect(Collectors.joining(System.lineSeparator()));
   }
}
