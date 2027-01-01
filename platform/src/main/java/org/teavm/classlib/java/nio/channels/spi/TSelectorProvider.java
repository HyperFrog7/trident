package org.teavm.classlib.java.nio.channels.spi;

import java.io.IOException;
import org.teavm.classlib.java.nio.channels.TDatagramChannel;
import org.teavm.classlib.java.nio.channels.TServerSocketChannel;
import org.teavm.classlib.java.nio.channels.TSocketChannel;

/** Browser classlib mapping for java.nio.channels.spi.SelectorProvider. */
public abstract class TSelectorProvider {
    private static final TSelectorProvider PROVIDER = new TSelectorProvider() {
        @Override public TAbstractSelector openSelector() {
            return new TAbstractSelector(this) {
            };
        }
        @Override public TDatagramChannel openDatagramChannel() {
            return null;
        }
        @Override public TDatagramChannel openDatagramChannel(java.net.ProtocolFamily family) {
            return null;
        }
        @Override public TServerSocketChannel openServerSocketChannel() {
            return null;
        }
        @Override public TSocketChannel openSocketChannel() {
            return null;
        }
        @Override public TSocketChannel openSocketChannel(java.net.ProtocolFamily family) {
            return null;
        }
        @Override public TServerSocketChannel openServerSocketChannel(java.net.ProtocolFamily family) {
            return null;
        }
    };

    protected TSelectorProvider() {
    }

    public static TSelectorProvider provider() {
        return PROVIDER;
    }

    public abstract TAbstractSelector openSelector() throws IOException;

    public abstract TDatagramChannel openDatagramChannel() throws IOException;

    public abstract TDatagramChannel openDatagramChannel(java.net.ProtocolFamily family) throws IOException;

    public abstract TServerSocketChannel openServerSocketChannel() throws IOException;

    public abstract TSocketChannel openSocketChannel() throws IOException;

    public TSocketChannel openSocketChannel(java.net.ProtocolFamily family) throws IOException {
        return openSocketChannel();
    }

    public TServerSocketChannel openServerSocketChannel(java.net.ProtocolFamily family) throws IOException {
        return openServerSocketChannel();
    }

    public java.nio.channels.Pipe openPipe() throws IOException {
        throw new IOException("Pipes are not supported in the browser runtime");
    }
}
