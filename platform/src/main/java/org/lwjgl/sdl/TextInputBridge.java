package org.lwjgl.sdl;

import org.teavm.jso.JSBody;

/** Keeps the hidden browser text field focused only while Minecraft wants text input. */
final class TextInputBridge {
    private TextInputBridge() {
    }

    @JSBody(params = { "active" }, script = """
            if (active) {
              if (globalThis.tridentFocusTextInput) globalThis.tridentFocusTextInput();
            } else if (document.activeElement && document.activeElement.id === 'trident-text-input') {
              document.activeElement.blur();
            }
            """)
    static native void setActive(boolean active);
}
