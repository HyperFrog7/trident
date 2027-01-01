package org.lwjgl.util.shaderc;

import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryUtil;

public final class ShadercIncludeResult {
    public static final int SIZEOF = 40;
    public static final int ALIGNOF = 8;
    public static final int SOURCE_NAME = 0;
    public static final int SOURCE_NAME_LENGTH = 8;
    public static final int CONTENT = 16;
    public static final int CONTENT_LENGTH = 24;
    public static final int USER_DATA = 32;

    private long address;

    private ShadercIncludeResult(final long address) {
        this.address = address;
    }

    public static ShadercIncludeResult calloc() {
        long address = MemoryUtil.nmemCallocChecked(1L, SIZEOF);
        return new ShadercIncludeResult(address);
    }

    public static ShadercIncludeResult malloc() {
        return calloc();
    }

    public long address() {
        return address;
    }

    public int sizeof() {
        return SIZEOF;
    }

    public ShadercIncludeResult source_name(final ByteBuffer name) {
        MemoryUtil.memPutAddress(address + SOURCE_NAME, MemoryUtil.memAddress(name));
        MemoryUtil.memPutAddress(address + SOURCE_NAME_LENGTH, name.remaining());
        return this;
    }

    public ShadercIncludeResult content(final ByteBuffer content) {
        MemoryUtil.memPutAddress(address + CONTENT, MemoryUtil.memAddress(content));
        MemoryUtil.memPutAddress(address + CONTENT_LENGTH, content.remaining());
        return this;
    }

    public ShadercIncludeResult user_data(final long userData) {
        MemoryUtil.memPutAddress(address + USER_DATA, userData);
        return this;
    }

    public void free() {
        if (address != 0L) {
            MemoryUtil.nmemFree(address);
            address = 0L;
        }
    }
}
