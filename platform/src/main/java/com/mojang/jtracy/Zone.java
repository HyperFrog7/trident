package com.mojang.jtracy;

public final class Zone implements AutoCloseable {
    Zone() {
    }

    public Zone addText(final String text) {
        return this;
    }

    public Zone setColor(final int color) {
        return this;
    }

    public Zone addValue(final long value) {
        return this;
    }

    @Override
    public void close() {
    }
}
