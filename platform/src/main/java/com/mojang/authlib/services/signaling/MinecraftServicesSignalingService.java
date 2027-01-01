package com.mojang.authlib.services.signaling;

import com.mojang.authlib.services.response.FriendUpdate;
import com.mojang.authlib.services.response.PresenceStatusDto;
import java.util.function.Consumer;

/** Offline signaling service stub: presence and friends are unavailable in the browser build. */
public final class MinecraftServicesSignalingService implements AutoCloseable {
    public MinecraftServicesSignalingService() {
    }

    public void start() {
    }

    public void addPresenceListener(final Consumer<PresenceStatusDto> listener) {
    }

    public void addFriendsListener(final Consumer<FriendUpdate> listener) {
    }

    @Override
    public void close() {
    }
}
