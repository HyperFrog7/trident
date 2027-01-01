package jdk.jfr;

/** Minimal browser stand-in for jdk.jfr.EventType; JFR is not recorded. */
public final class EventType {
    private final String name;

    private EventType(String name) {
        this.name = name;
    }

    public static EventType getEventType(Class<? extends Event> eventClass) {
        return new EventType(eventClass == null ? "unknown" : eventClass.getName());
    }

    public String getName() {
        return name;
    }

    public String getLabel() {
        return name;
    }

    public String getDescription() {
        return "";
    }

    public boolean isEnabled() {
        return false;
    }
}
