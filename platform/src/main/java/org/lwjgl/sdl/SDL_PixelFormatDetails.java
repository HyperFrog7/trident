package org.lwjgl.sdl;

/** Browser-side stand-in for SDL's pixel format description. */
public class SDL_PixelFormatDetails {
    private int format;
    private byte bitsPerPixel;
    private byte bytesPerPixel;
    private byte rbits;
    private byte gbits;
    private byte bbits;
    private byte abits;
    private int rmask;
    private int gmask;
    private int bmask;
    private int amask;

    public int format() {
        return format;
    }

    public SDL_PixelFormatDetails format(final int value) {
        this.format = value;
        return this;
    }

    public byte bits_per_pixel() {
        return bitsPerPixel;
    }

    public SDL_PixelFormatDetails bits_per_pixel(final byte value) {
        this.bitsPerPixel = value;
        return this;
    }

    public byte bytes_per_pixel() {
        return bytesPerPixel;
    }

    public SDL_PixelFormatDetails bytes_per_pixel(final byte value) {
        this.bytesPerPixel = value;
        return this;
    }

    public byte Rbits() {
        return rbits;
    }

    public SDL_PixelFormatDetails Rbits(final byte value) {
        this.rbits = value;
        return this;
    }

    public byte Gbits() {
        return gbits;
    }

    public SDL_PixelFormatDetails Gbits(final byte value) {
        this.gbits = value;
        return this;
    }

    public byte Bbits() {
        return bbits;
    }

    public SDL_PixelFormatDetails Bbits(final byte value) {
        this.bbits = value;
        return this;
    }

    public byte Abits() {
        return abits;
    }

    public SDL_PixelFormatDetails Abits(final byte value) {
        this.abits = value;
        return this;
    }

    public int Rmask() {
        return rmask;
    }

    public SDL_PixelFormatDetails Rmask(final int value) {
        this.rmask = value;
        return this;
    }

    public int Gmask() {
        return gmask;
    }

    public SDL_PixelFormatDetails Gmask(final int value) {
        this.gmask = value;
        return this;
    }

    public int Bmask() {
        return bmask;
    }

    public SDL_PixelFormatDetails Bmask(final int value) {
        this.bmask = value;
        return this;
    }

    public int Amask() {
        return amask;
    }

    public SDL_PixelFormatDetails Amask(final int value) {
        this.amask = value;
        return this;
    }
}
