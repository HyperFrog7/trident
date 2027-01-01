package org.teavm.classlib.java.net.http;

import java.io.InputStream;
import java.net.URI;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/** Browser classlib mapping for java.net.http.HttpResponse; HTTP client is unavailable. */
public interface THttpResponse<T> {
    int statusCode();

    THttpRequest request();

    Optional<THttpResponse<T>> previousResponse();

    THttpHeaders headers();

    T body();

    Optional<javax.net.ssl.SSLSession> sslSession();

    URI uri();

    java.net.http.HttpClient.Version version();

    interface BodyHandler<T> {
        BodySubscriber<T> apply(ResponseInfo responseInfo);
    }

    interface BodySubscriber<T> {
        void onSubscribe(java.util.concurrent.Flow.Subscription subscription);
        void onNext(java.util.List<java.nio.ByteBuffer> item);
        void onError(Throwable throwable);
        void onComplete();
        java.util.concurrent.CompletionStage<T> getBody();
    }

    interface ResponseInfo {
        int statusCode();
        THttpHeaders headers();
        java.net.http.HttpClient.Version version();
    }

    final class BodyHandlers {
        private BodyHandlers() {
        }

        public static BodyHandler<Void> discarding() {
            return info -> null;
        }

        public static BodyHandler<String> ofString(Charset charset) {
            return info -> null;
        }

        public static BodyHandler<String> ofString() {
            return ofString(StandardCharsets.UTF_8);
        }

        public static BodyHandler<InputStream> ofInputStream() {
            return info -> null;
        }

        public static BodyHandler<byte[]> ofByteArray() {
            return info -> null;
        }
    }
}
