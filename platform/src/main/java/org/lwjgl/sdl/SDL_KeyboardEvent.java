package org.lwjgl.sdl;

/** Browser-side stand-in for SDL's keyboard event. */
public class SDL_KeyboardEvent {
    private int type;
    private long timestamp;
    private int windowID;
    private int scancode;
    private int key;
    private short mod;
    private boolean repeat;

    int typeValue() {
        return type;
    }

    void fill(final SdlState.Event event) {
        this.type = event.type;
        this.timestamp = event.timestamp;
        this.windowID = event.windowId;
        this.scancode = event.scancode;
        this.key = event.key;
        this.mod = event.mod;
        this.repeat = event.repeat;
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

    public int scancode() {
        return scancode;
    }

    public int key() {
        return key;
    }

    public short mod() {
        return mod;
    }

    public boolean down() {
        return type == 768;
    }

    public boolean repeat() {
        return repeat;
    }
}
