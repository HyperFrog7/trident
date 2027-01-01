package org.lwjgl.sdl;

/** Browser-side stand-in for SDL's text editing event. */
public class SDL_TextEditingEvent {
    private int type;
    private long timestamp;
    private int windowID;
    private String text = "";
    private int start;
    private int length;

    void fill(final SdlState.Event event) {
        this.type = event.type;
        this.timestamp = event.timestamp;
        this.windowID = event.windowId;
        this.text = event.text == null ? "" : event.text;
        this.start = event.start;
        this.length = event.length;
    }

    public int type() {
        return type;
    }

    public long timestamp() {
        return timestamp;
    }

    public int windowID() {
        return windowID;
    }

    public String textString() {
        return text;
    }

    public int start() {
        return start;
    }

    public int length() {
        return length;
    }
}
