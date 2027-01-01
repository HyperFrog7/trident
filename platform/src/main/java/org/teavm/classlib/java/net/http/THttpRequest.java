package org.teavm.classlib.java.net.http;

import java.io.InputStream;
import java.net.URI;
import java.time.Duration;
import java.util.Optional;
import java.util.function.Supplier;

/** Browser classlib mapping for java.net.http.HttpRequest; HTTP client is unavailable. */
public abstract class THttpRequest {
    protected THttpRequest() {
    }

    public abstract Optional<BodyPublisher> bodyPublisher();

    public abstract String method();

    public abstract Optional<Duration> timeout();

    public abstract boolean expectContinue();

    public abstract URI uri();

    public abstract java.net.http.HttpClient.Version version();

    public abstract THttpHeaders headers();

    public static Builder newBuilder(URI uri) {
        return new Builder(uri);
    }

    public static Builder newBuilder() {
        return new Builder(null);
    }

    public interface BodyPublisher extends java.util.concurrent.Flow.Publisher<java.nio.ByteBuffer> {
        long contentLength();
    }

    public static final class Builder {
        private URI uri;
        private String method = "GET";
        private Duration timeout;
        private BodyPublisher publisher;

        private Builder(URI uri) {
            this.uri = uri;
        }

        public Builder uri(URI uri) {
            this.uri = uri;
            return this;
        }

        public Builder expectContinue(boolean enable) {
            return this;
        }

        public Builder version(java.net.http.HttpClient.Version version) {
            return this;
        }

        public Builder header(String name, String value) {
            return this;
        }

        public Builder headers(String... headers) {
            return this;
        }

        public Builder timeout(Duration duration) {
            this.timeout = duration;
            return this;
        }

        public Builder setHeader(String name, String value) {
            return header(name, value);
        }

        public Builder GET() {
            method = "GET";
            return this;
        }

        public Builder POST(BodyPublisher bodyPublisher) {
            method = "POST";
            publisher = bodyPublisher;
            return this;
        }

        public Builder PUT(BodyPublisher bodyPublisher) {
            method = "PUT";
            publisher = bodyPublisher;
            return this;
        }

        public Builder DELETE() {
            method = "DELETE";
            return this;
        }

        public Builder method(String method, BodyPublisher bodyPublisher) {
            this.method = method;
            this.publisher = bodyPublisher;
            return this;
        }

        public Builder HEAD() {
            method = "HEAD";
            return this;
        }

        public THttpRequest build() {
            THttpRequest.Builder self = this;
            return new THttpRequest() {
                @Override public Optional<BodyPublisher> bodyPublisher() {
                    return Optional.ofNullable(self.publisher);
                }
                @Override public String method() { return self.method; }
                @Override public Optional<Duration> timeout() { return Optional.ofNullable(self.timeout); }
                @Override public boolean expectContinue() { return false; }
                @Override public URI uri() { return self.uri; }
                @Override public java.net.http.HttpClient.Version version() {
                    return java.net.http.HttpClient.Version.HTTP_1_1;
                }
                @Override public THttpHeaders headers() {
                    return THttpHeaders.of(java.util.Collections.emptyMap(), (a, b) -> true);
                }
            };
        }
    }

    public static final class BodyPublishers {
        private BodyPublishers() {
        }

        public static BodyPublisher noBody() {
            return new SimplePublisher(null, 0L);
        }

        public static BodyPublisher ofString(String body) {
            return new SimplePublisher(body, body == null ? 0 : body.length());
        }

        public static BodyPublisher ofByteArray(byte[] body) {
            return new SimplePublisher(body, body == null ? 0 : body.length);
        }

        public static BodyPublisher ofInputStream(Supplier<? extends InputStream> streamSupplier) {
            return new SimplePublisher(streamSupplier, -1L);
        }

        public static BodyPublisher ofFile(java.nio.file.Path path) {
            return new SimplePublisher(path, -1L);
        }

        public static BodyPublisher fromPublisher(java.util.concurrent.Flow.Publisher<? extends java.nio.ByteBuffer> publisher,
                long contentLength) {
            return new SimplePublisher(publisher, contentLength);
        }

        private static final class SimplePublisher implements BodyPublisher {
            private final Object source;
            private final long length;

            SimplePublisher(Object source, long length) {
                this.source = source;
                this.length = length;
            }

            @Override public long contentLength() { return length; }

            @Override public void subscribe(java.util.concurrent.Flow.Subscriber<? super java.nio.ByteBuffer> subscriber) {
                subscriber.onSubscribe(new java.util.concurrent.Flow.Subscription() {
                    @Override public void request(long n) { }
                    @Override public void cancel() { }
                });
                subscriber.onComplete();
            }
        }
    }
}
