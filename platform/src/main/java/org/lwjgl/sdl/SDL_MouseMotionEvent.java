package org.lwjgl.sdl;

/** Browser-side stand-in for SDL's mouse motion event. */
public class SDL_MouseMotionEvent {
    private int type;
    private long timestamp;
    private int windowID;
    private float x;
    private float y;
    private float xrel;
    private float yrel;

    void fill(final SdlState.Event event) {
        this.type = event.type;
        this.timestamp = event.timestamp;
        this.windowID = event.windowId;
        this.x = event.x;
        this.y = event.y;
        this.xrel = event.xrel;
        this.yrel = event.yrel;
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

    public float xrel() {
        return xrel;
    }

    public float yrel() {
        return yrel;
    }
}
