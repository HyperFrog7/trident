package io.netty.util.internal;

import com.google.gson.JsonElement;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.protocol.Packet;

/**
 * Browser shadow of Netty's generic parameter matcher. TeaVM has no class generic signature
 * reflection, so the default constructor path of Netty's codec handlers cannot infer the type
 * variable from the superclass. The handlers Minecraft installs are mapped to their erased
 * parameter type here; unknown handlers pass every message through, matching the no-op matcher.
 */
public abstract class TypeParameterMatcher {
    private static final TypeParameterMatcher MATCH_ALL = new TypeParameterMatcher() {
        @Override
        public boolean match(Object msg) {
            return true;
        }
    };

    private static final TypeParameterMatcher BYTE_BUF = new TypeParameterMatcher() {
        @Override
        public boolean match(Object msg) {
            return msg instanceof ByteBuf;
        }
    };

    private static final TypeParameterMatcher PACKET = new TypeParameterMatcher() {
        @Override
        public boolean match(Object msg) {
            return msg instanceof Packet<?>;
        }
    };

    private static final TypeParameterMatcher JSON_ELEMENT = new TypeParameterMatcher() {
        @Override
        public boolean match(Object msg) {
            return msg instanceof JsonElement;
        }
    };

    private static final TypeParameterMatcher TEXT_WEBSOCKET_FRAME = new TypeParameterMatcher() {
        @Override
        public boolean match(Object msg) {
            return msg.getClass().getName().equals(
                    "io.netty.handler.codec.http.websocketx.TextWebSocketFrame");
        }
    };

    public static TypeParameterMatcher get(final Class<?> parameterType) {
        if (parameterType == Object.class) {
            return MATCH_ALL;
        }
        return new TypeParameterMatcher() {
            @Override
            public boolean match(Object msg) {
                return parameterType.isInstance(msg);
            }
        };
    }

    public static TypeParameterMatcher find(Object handler, Class<?> parametrizedSuperclass, String typeParamName) {
        String name = handler.getClass().getName();
        switch (name) {
            case "net.minecraft.network.CipherEncoder":
            case "net.minecraft.network.CipherDecoder":
            case "net.minecraft.network.CompressionEncoder":
            case "net.minecraft.network.Varint21LengthFieldPrepender":
            case "net.minecraft.client.multiplayer.LegacyServerPinger":
                return BYTE_BUF;
            case "net.minecraft.network.PacketEncoder":
            case "net.minecraft.network.PacketBundlePacker":
            case "net.minecraft.network.PacketBundleUnpacker":
            case "net.minecraft.network.Connection":
                return PACKET;
            case "net.minecraft.server.jsonrpc.Connection":
            case "net.minecraft.server.jsonrpc.websocket.JsonToWebSocketEncoder":
                return JSON_ELEMENT;
            case "net.minecraft.server.jsonrpc.websocket.WebSocketToJsonCodec":
                return TEXT_WEBSOCKET_FRAME;
            default:
                return MATCH_ALL;
        }
    }

    public abstract boolean match(Object msg);
}
