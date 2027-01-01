package org.lwjgl.util.shaderc;

public final class ShadercIncludeResolve implements ShadercIncludeResolveI {
    private final ShadercIncludeResolveI target;

    private ShadercIncludeResolve(final ShadercIncludeResolveI target) {
        this.target = target;
    }

    public static ShadercIncludeResolve create(final ShadercIncludeResolveI target) {
        return new ShadercIncludeResolve(target);
    }

    @Override
    public long invoke(final long userData, final long requestedSource, final int includeType,
        final long requestingSource, final long includeDepth) {
        return target.invoke(userData, requestedSource, includeType, requestingSource, includeDepth);
    }

    public void close() {
    }
}
