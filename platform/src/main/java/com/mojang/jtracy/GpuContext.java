package com.mojang.jtracy;

public final class GpuContext {
    GpuContext() {
    }

    public GpuContext setName(final String name) {
        return this;
    }

    public void beginZone(final int id, final String name, final String function, final String file, final int line) {
    }

    public void endZone(final int id) {
    }

    public void submitQueryTimestamp(final int id, final long timestamp) {
    }
}
