package dev.trident.webgl2;

import com.mojang.renderpearl.api.commands.GpuQueryPool;
import java.util.OptionalLong;
import org.teavm.jso.webgl.WebGLQuery;

final class WebGlQueryPool implements GpuQueryPool {
    private final WebGlDevice device;
    private final WebGLQuery[] queries;
    private boolean closed;

    WebGlQueryPool(final WebGlDevice device, final int size) {
        this.device = device;
        this.queries = new WebGLQuery[size];
        if (device.timerQueryAvailable) {
            for (int i = 0; i < size; i++) {
                queries[i] = device.gl.createQuery();
            }
        }
    }

    @Override
    public int size() {
        return queries.length;
    }

    @Override
    public OptionalLong getValue(final int index) {
        if (index < 0 || index >= queries.length || queries[index] == null) {
            return OptionalLong.empty();
        }
        double available = GlExt.queryParameter(device.gl, queries[index], GlConst.QUERY_RESULT_AVAILABLE);
        if (available == 0.0) {
            return OptionalLong.empty();
        }
        return OptionalLong.of((long) GlExt.queryParameter(device.gl, queries[index], GlConst.QUERY_RESULT));
    }

    @Override
    public OptionalLong[] getValues(final int index, final int count) {
        if (index < 0 || index + count > queries.length) {
            throw new IndexOutOfBoundsException("Query pool range out of bounds");
        }
        OptionalLong[] result = new OptionalLong[count];
        for (int i = 0; i < count; i++) {
            result[i] = getValue(index + i);
        }
        return result;
    }

    void writeTimestamp(final int index) {
        if (index < 0 || index >= queries.length) {
            throw new IndexOutOfBoundsException("Timestamp query index " + index + " out of range " + queries.length);
        }
        if (device.timerQueryAvailable && queries[index] != null) {
            GlExt.queryCounterEXT(device.gl, queries[index], GlConst.TIMESTAMP_EXT);
        }
    }

    @Override
    public void close() {
        if (!closed) {
            closed = true;
            for (WebGLQuery query : queries) {
                if (query != null) {
                    device.gl.deleteQuery(query);
                }
            }
        }
    }
}
