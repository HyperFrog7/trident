package org.lwjgl.sdl;

import org.lwjgl.system.MemoryStack;

/** Browser-side stand-in for SDL's display mode description. */
public class SDL_DisplayMode {
    private int displayID;
    private int format;
    private int w;
    private int h;
    private float pixelDensity = 1.0F;
    private float refreshRate = 60.0F;
    private int refreshRateNumerator = 60;
    private int refreshRateDenominator = 1;

    public SDL_DisplayMode() {
    }

    public int displayID() {
        return displayID;
    }

    public SDL_DisplayMode displayID(final int value) {
        this.displayID = value;
        return this;
    }

    public int format() {
        return format;
    }

    public SDL_DisplayMode format(final int value) {
        this.format = value;
        return this;
    }

    public int w() {
        return w;
    }

    public SDL_DisplayMode w(final int value) {
        this.w = value;
        return this;
    }

    public int h() {
        return h;
    }

    public SDL_DisplayMode h(final int value) {
        this.h = value;
        return this;
    }

    public float pixel_density() {
        return pixelDensity;
    }

    public SDL_DisplayMode pixel_density(final float value) {
        this.pixelDensity = value;
        return this;
    }

    public float refresh_rate() {
        return refreshRate;
    }

    public SDL_DisplayMode refresh_rate(final float value) {
        this.refreshRate = value;
        return this;
    }

    public int refresh_rate_numerator() {
        return refreshRateNumerator;
    }

    public SDL_DisplayMode refresh_rate_numerator(final int value) {
        this.refreshRateNumerator = value;
        return this;
    }

    public int refresh_rate_denominator() {
        return refreshRateDenominator;
    }

    public SDL_DisplayMode refresh_rate_denominator(final int value) {
        this.refreshRateDenominator = value;
        return this;
    }

    public SDL_DisplayMode set(final int displayID, final int format, final int w, final int h, final float pixelDensity,
        final float refreshRate, final int numerator, final int denominator) {
        this.displayID = displayID;
        this.format = format;
        this.w = w;
        this.h = h;
        this.pixelDensity = pixelDensity;
        this.refreshRate = refreshRate;
        this.refreshRateNumerator = numerator;
        this.refreshRateDenominator = denominator;
        return this;
    }

    public static SDL_DisplayMode malloc() {
        return new SDL_DisplayMode();
    }

    public static SDL_DisplayMode calloc() {
        return new SDL_DisplayMode();
    }

    public static SDL_DisplayMode create() {
        return new SDL_DisplayMode();
    }

    public static SDL_DisplayMode create(final long address) {
        return SdlState.modeAt(address);
    }

    public static SDL_DisplayMode malloc(final MemoryStack stack) {
        return new SDL_DisplayMode();
    }

    public static SDL_DisplayMode calloc(final MemoryStack stack) {
        return new SDL_DisplayMode();
    }

    public void free() {
    }

    public void close() {
    }
}
