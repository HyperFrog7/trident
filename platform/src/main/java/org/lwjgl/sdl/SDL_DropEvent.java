package org.lwjgl.sdl;

/** Browser-side stand-in for SDL's drag and drop event. */
public class SDL_DropEvent {
    private int type;
    private long timestamp;
    private int windowID;
    private String data = "";
    private String source = "";

    void fill(final SdlState.Event event) {
        this.type = event.type;
        this.timestamp = event.timestamp;
        this.windowID = event.windowId;
        this.data = event.text == null ? "" : event.text;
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

    public String dataString() {
        return data;
    }

    public String sourceString() {
        return source;
    }
}
