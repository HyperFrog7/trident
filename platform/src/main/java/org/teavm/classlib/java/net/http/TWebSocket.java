package org.teavm.classlib.java.net.http;

import java.net.URI;
import java.nio.ByteBuffer;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

/** Browser classlib mapping for java.net.http.WebSocket; websocket client is unavailable. */
public interface TWebSocket {
    interface Builder {
        Builder header(String name, String value);
        CompletableFuture<TWebSocket> buildAsync(URI uri, Listener listener);
    }

    interface Listener {
        default void onOpen(TWebSocket webSocket) { }
        default CompletionStage<?> onText(TWebSocket webSocket, CharSequence data, boolean last) {
            return null;
        }
        default CompletionStage<?> onBinary(TWebSocket webSocket, ByteBuffer data, boolean last) {
            return null;
        }
        default CompletionStage<?> onPing(TWebSocket webSocket, ByteBuffer message) {
            return null;
        }
        default CompletionStage<?> onPong(TWebSocket webSocket, ByteBuffer message) {
            return null;
        }
        default CompletionStage<?> onClose(TWebSocket webSocket, int statusCode, String reason) {
            return null;
        }
        void onError(TWebSocket webSocket, Throwable error);
    }
}
