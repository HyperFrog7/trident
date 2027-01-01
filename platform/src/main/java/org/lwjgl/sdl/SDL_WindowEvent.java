package org.lwjgl.sdl;

/** Browser-side stand-in for SDL's window event. */
public class SDL_WindowEvent {
    private int type;
    private long timestamp;
    private int windowID;
    private int data1;
    private int data2;

    void fill(final SdlState.Event event) {
        this.type = event.type;
        this.timestamp = event.timestamp;
        this.windowID = event.windowId;
        this.data1 = event.data1;
        this.data2 = event.data2;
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

    public int data1() {
        return data1;
    }

    public int data2() {
        return data2;
    }
}
