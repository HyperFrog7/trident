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

    final class BodySubscribers {
        private BodySubscribers() {
        }

        public static BodySubscriber<InputStream> ofInputStream() {
            return new BodySubscriber<InputStream>() {
                private final java.util.concurrent.CompletableFuture<InputStream> body =
                        java.util.concurrent.CompletableFuture.completedFuture(InputStream.nullInputStream());
                @Override public void onSubscribe(java.util.concurrent.Flow.Subscription subscription) { }
                @Override public void onNext(java.util.List<java.nio.ByteBuffer> item) { }
                @Override public void onError(Throwable throwable) { }
                @Override public void onComplete() { }
                @Override public java.util.concurrent.CompletionStage<InputStream> getBody() { return body; }
            };
        }

        public static BodySubscriber<byte[]> ofByteArray() {
            return new BodySubscriber<byte[]>() {
                private final java.util.concurrent.CompletableFuture<byte[]> body =
                        java.util.concurrent.CompletableFuture.completedFuture(new byte[0]);
                @Override public void onSubscribe(java.util.concurrent.Flow.Subscription subscription) { }
                @Override public void onNext(java.util.List<java.nio.ByteBuffer> item) { }
                @Override public void onError(Throwable throwable) { }
                @Override public void onComplete() { }
                @Override public java.util.concurrent.CompletionStage<byte[]> getBody() { return body; }
            };
        }

        public static BodySubscriber<String> ofString(Charset charset) {
            return new BodySubscriber<String>() {
                private final java.util.concurrent.CompletableFuture<String> body =
                        java.util.concurrent.CompletableFuture.completedFuture("");
                @Override public void onSubscribe(java.util.concurrent.Flow.Subscription subscription) { }
                @Override public void onNext(java.util.List<java.nio.ByteBuffer> item) { }
                @Override public void onError(Throwable throwable) { }
                @Override public void onComplete() { }
                @Override public java.util.concurrent.CompletionStage<String> getBody() { return body; }
            };
        }

        public static BodySubscriber<String> ofString() {
            return ofString(StandardCharsets.UTF_8);
        }

        public static BodySubscriber<Void> discarding() {
            return new BodySubscriber<Void>() {
                private final java.util.concurrent.CompletableFuture<Void> body =
                        java.util.concurrent.CompletableFuture.completedFuture(null);
                @Override public void onSubscribe(java.util.concurrent.Flow.Subscription subscription) { }
                @Override public void onNext(java.util.List<java.nio.ByteBuffer> item) { }
                @Override public void onError(Throwable throwable) { }
                @Override public void onComplete() { }
                @Override public java.util.concurrent.CompletionStage<Void> getBody() { return body; }
            };
        }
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
