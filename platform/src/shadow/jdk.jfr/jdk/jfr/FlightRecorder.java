package jdk.jfr;

/** Minimal browser stand-in for jdk.jfr.FlightRecorder. */
public final class FlightRecorder {
    private FlightRecorder() {
    }

    public static FlightRecorder getPlatformRecorder() {
        return new FlightRecorder();
    }

    public static boolean isAvailable() { return false; }
    public static void register(Class<? extends Event> eventClass) { }
    public static void unregister(Class<? extends Event> eventClass) { }
    public static void addListener(FlightRecorderListener listener) { }
    public static boolean removeListener(FlightRecorderListener listener) { return false; }
    public static void addPeriodicEvent(Class<? extends Event> eventClass, Runnable runnable) { }
    public static boolean removePeriodicEvent(Runnable runnable) { return false; }
    public Recording newRecording() { return new Recording(); }
}
