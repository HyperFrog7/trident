package org.joml;

/** Browser build options: direct NIO buffers only, no Unsafe. */
public final class Options {
   public static final boolean DEBUG = false;
   public static final boolean NO_UNSAFE = true;
   public static final boolean INTERNAL_UNSAFE = false;
   public static final boolean FORCE_UNSAFE = false;
   public static final boolean FASTMATH = false;
   public static final boolean SIN_LOOKUP = false;
   public static final int SIN_LOOKUP_BITS = 14;
   public static final boolean useNumberFormat = true;
   public static final boolean USE_MATH_FMA = false;
   public static final int numberFormatDecimals = 3;
   public static final java.text.NumberFormat NUMBER_FORMAT = java.text.NumberFormat.getNumberInstance(java.util.Locale.ENGLISH);

   private Options() {
   }
}
