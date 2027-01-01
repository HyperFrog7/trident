package org.teavm.classlib.java.net.http;

import java.io.IOException;
import java.net.ProxySelector;
import java.net.URI;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/** Browser classlib mapping for java.net.http.HttpClient; HTTP client is unavailable. */
public abstract class THttpClient implements AutoCloseable {
    protected THttpClient() {
    }

    public static THttpClient newHttpClient() {
        return newBuilder().build();
    }

    public static Builder newBuilder() {
        return new Builder();
    }

    public abstract Optional<java.net.CookieHandler> cookieHandler();

    public abstract Optional<Duration> connectTimeout();

    public abstract Redirect followRedirects();

    public abstract Optional<ProxySelector> proxy();

    public abstract javax.net.ssl.SSLContext sslContext();

    public abstract javax.net.ssl.SSLParameters sslParameters();

    public abstract Optional<Executor> executor();

    public abstract java.net.http.HttpClient.Version version();

    public abstract <T> THttpResponse<T> send(THttpRequest request, THttpResponse.BodyHandler<T> responseBodyHandler)
            throws IOException, InterruptedException;

    public abstract <T> CompletableFuture<THttpResponse<T>> sendAsync(THttpRequest request,
            THttpResponse.BodyHandler<T> responseBodyHandler);

    public abstract java.net.http.WebSocket.Builder newWebSocketBuilder();

    public abstract void shutdown();

    public abstract void shutdownNow();

    @Override
    public void close() {
        shutdown();
    }

    public enum Redirect {
        NEVER, ALWAYS, NORMAL
    }

    public enum Version {
        HTTP_1_1, HTTP_2
    }

    public static final class Builder {
        private Duration connectTimeout;
        private Executor executor;
        private Redirect followRedirects = Redirect.NEVER;
        private ProxySelector proxy;

        private Builder() {
        }

        public Builder connectTimeout(Duration duration) {
            connectTimeout = duration;
            return this;
        }

        public Builder executor(Executor executor) {
            this.executor = executor;
            return this;
        }

        public Builder followRedirects(Redirect policy) {
            followRedirects = policy;
            return this;
        }

        public Builder proxy(ProxySelector proxySelector) {
            proxy = proxySelector;
            return this;
        }

        public Builder sslContext(javax.net.ssl.SSLContext sslContext) {
            return this;
        }

        public Builder sslParameters(javax.net.ssl.SSLParameters sslParameters) {
            return this;
        }

        public Builder cookieHandler(java.net.CookieHandler cookieHandler) {
            return this;
        }

        public Builder version(Version version) {
            return this;
        }

        public THttpClient build() {
            final Duration timeout = connectTimeout;
            final Executor exec = executor;
            final Redirect redirects = followRedirects;
            final ProxySelector proxySelector = proxy;
            return new THttpClient() {
                @Override public Optional<java.net.CookieHandler> cookieHandler() { return Optional.empty(); }
                @Override public Optional<Duration> connectTimeout() { return Optional.ofNullable(timeout); }
                @Override public Redirect followRedirects() { return redirects; }
                @Override public Optional<ProxySelector> proxy() { return Optional.ofNullable(proxySelector); }
                @Override public javax.net.ssl.SSLContext sslContext() { return null; }
                @Override public javax.net.ssl.SSLParameters sslParameters() { return null; }
                @Override public Optional<Executor> executor() { return Optional.ofNullable(exec); }
                @Override public java.net.http.HttpClient.Version version() { return java.net.http.HttpClient.Version.HTTP_1_1; }
                @Override public <T> THttpResponse<T> send(THttpRequest request,
                        THttpResponse.BodyHandler<T> handler) throws IOException {
                    throw new IOException("java.net.http.HttpClient is not available in the browser runtime");
                }
                @Override public <T> CompletableFuture<THttpResponse<T>> sendAsync(THttpRequest request,
                        THttpResponse.BodyHandler<T> handler) {
                    CompletableFuture<THttpResponse<T>> future = new CompletableFuture<>();
                    future.completeExceptionally(new IOException(
                            "java.net.http.HttpClient is not available in the browser runtime"));
                    return future;
                }
                @Override public java.net.http.WebSocket.Builder newWebSocketBuilder() {
                    return null;
                }
                @Override public void shutdown() { }
                @Override public void shutdownNow() { }
            };
        }
    }
}
