package org.lwjgl.sdl;

/** Browser-side stand-in for SDL's mouse button event. */
public class SDL_MouseButtonEvent {
    private int type;
    private long timestamp;
    private int windowID;
    private byte button;
    private float x;
    private float y;

    void fill(final SdlState.Event event) {
        this.type = event.type;
        this.timestamp = event.timestamp;
        this.windowID = event.windowId;
        this.button = event.button;
        this.x = event.x;
        this.y = event.y;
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

    public byte button() {
        return button;
    }

    public boolean down() {
        return type == 1025;
    }

    public float x() {
        return x;
    }

    public float y() {
        return y;
    }
}
