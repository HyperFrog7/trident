package com.mojang.text2speech;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Browser narrator stand-in: text-to-speech is unavailable in the web platform. */
public interface Narrator {
    Logger LOGGER = LoggerFactory.getLogger("Text2Speech");
    Narrator EMPTY = new Narrator() {
        @Override
        public void say(final String msg, final boolean interrupt, final float volume) {
        }

        @Override
        public void clear() {
        }

        @Override
        public void destroy() {
        }
    };

    static Narrator getNarrator() {
        return EMPTY;
    }

    void say(String msg, boolean interrupt, float volume);

    void clear();

    default boolean active() {
        return false;
    }

    void destroy();
}
