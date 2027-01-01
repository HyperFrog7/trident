package org.lwjgl.sdl;

/** Browser-side stand-in for SDL's tagged event union. */
public class SDL_Event {
    private int type = 0;
    private final SDL_KeyboardEvent key = new SDL_KeyboardEvent();
    private final SDL_TextInputEvent text = new SDL_TextInputEvent();
    private final SDL_TextEditingEvent edit = new SDL_TextEditingEvent();
    private final SDL_MouseMotionEvent motion = new SDL_MouseMotionEvent();
    private final SDL_MouseButtonEvent button = new SDL_MouseButtonEvent();
    private final SDL_MouseWheelEvent wheel = new SDL_MouseWheelEvent();
    private final SDL_WindowEvent window = new SDL_WindowEvent();
    private final SDL_DisplayEvent display = new SDL_DisplayEvent();
    private final SDL_DropEvent drop = new SDL_DropEvent();

    void fill(final SdlState.Event event) {
        this.type = event.type;
        switch (event.type) {
            case 768:
            case 769:
                key.fill(event);
                break;
            case 770:
                edit.fill(event);
                break;
            case 771:
                text.fill(event);
                break;
            case 1024:
                motion.fill(event);
                break;
            case 1025:
            case 1026:
                button.fill(event);
                break;
            case 1027:
                wheel.fill(event);
                break;
            case 338:
            case 339:
            case 342:
                display.fill(event);
                break;
            case 4096:
                drop.fill(event);
                break;
            default:
                window.fill(event);
                break;
        }
    }

    public int type() {
        return type;
    }

    public SDL_KeyboardEvent key() {
        return key;
    }

    public SDL_TextInputEvent text() {
        return text;
    }

    public SDL_TextEditingEvent edit() {
        return edit;
    }

    public SDL_MouseMotionEvent motion() {
        return motion;
    }

    public SDL_MouseButtonEvent button() {
        return button;
    }

    public SDL_MouseWheelEvent wheel() {
        return wheel;
    }

    public SDL_WindowEvent window() {
        return window;
    }

    public SDL_DisplayEvent display() {
        return display;
    }

    public SDL_DropEvent drop() {
        return drop;
    }

    public static SDL_Event malloc() {
        return new SDL_Event();
    }

    public static SDL_Event calloc() {
        return new SDL_Event();
    }

    public void free() {
    }

    public void close() {
    }
}
