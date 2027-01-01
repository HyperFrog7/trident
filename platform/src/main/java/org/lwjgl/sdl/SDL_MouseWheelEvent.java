package org.lwjgl.sdl;

/** Browser-side stand-in for SDL's mouse wheel event. */
public class SDL_MouseWheelEvent {
    private int type;
    private long timestamp;
    private int windowID;
    private float x;
    private float y;

    void fill(final SdlState.Event event) {
        this.type = event.type;
        this.timestamp = event.timestamp;
        this.windowID = event.windowId;
        this.x = event.wheelX;
        this.y = event.wheelY;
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

    public float x() {
        return x;
    }

    public float y() {
        return y;
    }
}
