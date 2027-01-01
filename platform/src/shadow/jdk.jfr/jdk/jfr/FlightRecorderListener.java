package jdk.jfr;

/** Minimal browser stand-in for jdk.jfr.FlightRecorderListener. */
public interface FlightRecorderListener {
    default void recordingStarted(Recording recording) { }
    default void recordingStopped(Recording recording) { }
    default void recorderInitialized(FlightRecorder recorder) { }
}
