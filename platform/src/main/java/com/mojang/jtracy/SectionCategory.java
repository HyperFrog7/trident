package com.mojang.jtracy;

public final class SectionCategory {
    SectionCategory() {
    }

    public Section enterSection(final String name) {
        return new Section();
    }
}
