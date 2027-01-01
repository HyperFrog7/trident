package org.lwjgl.sdl;

/** Browser-side stand-in for SDL's text input event. */
public class SDL_TextInputEvent {
    private int type;
    private long timestamp;
    private int windowID;
    private String text = "";

    void fill(final SdlState.Event event) {
        this.type = event.type;
        this.timestamp = event.timestamp;
        this.windowID = event.windowId;
        this.text = event.text == null ? "" : event.text;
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
}
