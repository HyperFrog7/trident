package org.lwjgl.util.shaderc;

public final class ShadercIncludeResultRelease implements ShadercIncludeResultReleaseI {
    private final ShadercIncludeResultReleaseI target;

    private ShadercIncludeResultRelease(final ShadercIncludeResultReleaseI target) {
        this.target = target;
    }

    public static ShadercIncludeResultRelease create(final ShadercIncludeResultReleaseI target) {
        return new ShadercIncludeResultRelease(target);
    }

    @Override
    public void invoke(final long userData, final long includeResult) {
        target.invoke(userData, includeResult);
    }

    public void close() {
    }
}
