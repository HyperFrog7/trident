package jdk.jfr;

/** Minimal browser stand-in for jdk.jfr.EventSettings. */
public final class EventSettings {
    private boolean enabled;
    private long thresholdNanos;
    private long periodNanos;
    private final java.util.Map<String, String> settings = new java.util.LinkedHashMap<>();

    EventSettings(boolean enabled) {
        this.enabled = enabled;
    }

    public EventSettings withEnabled(boolean enabled) {
        this.enabled = enabled;
        return this;
    }

    public EventSettings with(String name, String value) {
        settings.put(name, value);
        return this;
    }

    public EventSettings withThreshold(java.time.Duration threshold) {
        thresholdNanos = threshold == null ? 0L : threshold.toNanos();
        return this;
    }

    public EventSettings withPeriod(java.time.Duration period) {
        periodNanos = period == null ? 0L : period.toNanos();
        return this;
    }

    public boolean isEnabled() {
        return enabled;
    }
}
