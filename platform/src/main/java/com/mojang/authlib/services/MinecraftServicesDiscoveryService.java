package com.mojang.authlib.services;

import com.mojang.authlib.Environment;
import com.mojang.authlib.GameProfileRepository;
import com.mojang.authlib.ProfileLookupCallback;
import com.mojang.authlib.minecraft.MinecraftProfileTextures;
import com.mojang.authlib.minecraft.SessionService;
import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.services.response.NameAndId;
import com.mojang.authlib.services.signaling.MinecraftServicesSignalingService;
import java.net.InetAddress;
import java.net.Proxy;
import java.util.Optional;
import java.util.UUID;

/** Offline browser discovery service. Online services are not contacted by this build. */
public class MinecraftServicesDiscoveryService {
    private static final SessionService OFFLINE_SESSION = new SessionService() {
        @Override
        public void joinServer(final UUID profileId, final String authenticationToken, final String serverId) {
        }

        @Override
        public ProfileResult hasJoinedServer(final String username, final String serverId, final InetAddress address) {
            return null;
        }

        @Override
        public Property getPackedTextures(final com.mojang.authlib.GameProfile profile) {
            return null;
        }

        @Override
        public MinecraftProfileTextures unpackTextures(final Property packedTextures) {
            return MinecraftProfileTextures.EMPTY;
        }

        @Override
        public ProfileResult fetchProfile(final UUID profileId, final boolean requireSecure) {
            return null;
        }

        @Override
        public String getSecurePropertyValue(final Property property) {
            return property.value();
        }
    };

    private static final GameProfileRepository OFFLINE_PROFILES = new GameProfileRepository() {
        @Override
        public void findProfilesByNames(final String[] names, final ProfileLookupCallback callback) {
            for (String name : names) {
                callback.onProfileLookupFailed(name, new IllegalArgumentException("Offline profile lookup"));
            }
        }

        @Override
        public Optional<NameAndId> findProfileByName(final String name) {
            return Optional.empty();
        }
    };

    private static final FriendsService OFFLINE_FRIENDS = new FriendsService() {
        @Override
        public ResultCode getFriendData(final java.util.function.Consumer<com.mojang.authlib.services.response.FriendData> consumer) {
            return ResultCode.SERVICE_NOT_AVAILABLE;
        }

        @Override
        public ResultCode removeFriend(final UUID friendId) {
            return ResultCode.SERVICE_NOT_AVAILABLE;
        }

        @Override
        public ResultCode acceptIncomingFriendRequest(final UUID friendId) {
            return ResultCode.SERVICE_NOT_AVAILABLE;
        }

        @Override
        public ResultCode declineIncomingFriendRequest(final UUID friendId) {
            return ResultCode.SERVICE_NOT_AVAILABLE;
        }

        @Override
        public ResultCode sendFriendRequest(final String name) {
            return ResultCode.SERVICE_NOT_AVAILABLE;
        }

        @Override
        public ResultCode sendFriendRequest(final UUID profileId) {
            return ResultCode.SERVICE_NOT_AVAILABLE;
        }

        @Override
        public ResultCode revokeOutgoingFriendRequest(final UUID friendId) {
            return ResultCode.SERVICE_NOT_AVAILABLE;
        }

        @Override
        public ResultCode updateFriendSettings(final boolean allowInvites, final boolean showOnlineStatus) {
            return ResultCode.SERVICE_NOT_AVAILABLE;
        }

        @Override
        public com.mojang.authlib.services.response.PresenceResponse presence(final String profileId) {
            return com.mojang.authlib.services.response.PresenceResponse.empty();
        }
    };

    private final String clientVersion;

    private MinecraftServicesDiscoveryService(final String clientVersion) {
        this.clientVersion = clientVersion;
    }

    public static MinecraftServicesDiscoveryService create(final Proxy proxy, final String clientVersion) {
        return new MinecraftServicesDiscoveryService(clientVersion);
    }

    public static MinecraftServicesDiscoveryService create(final Proxy proxy, final boolean servicesKeySetEnabled,
            final String clientVersion) {
        return new MinecraftServicesDiscoveryService(clientVersion);
    }

    public static MinecraftServicesDiscoveryService create(final Proxy proxy, final boolean servicesKeySetEnabled,
            final Environment environment, final String clientVersion) {
        return new MinecraftServicesDiscoveryService(clientVersion);
    }

    public static MinecraftServicesDiscoveryService createOffline(final Proxy proxy, final String clientVersion) {
        return new MinecraftServicesDiscoveryService(clientVersion);
    }

    public String getClientVersion() {
        return clientVersion;
    }

    public SessionService createMinecraftSessionService() {
        return OFFLINE_SESSION;
    }

    public GameProfileRepository createProfileRepository() {
        return OFFLINE_PROFILES;
    }

    public UserApiService createUserApiService(final String accessToken) {
        return UserApiService.OFFLINE;
    }

    public FriendsService createFriendsService(final String accessToken) {
        return OFFLINE_FRIENDS;
    }

    public MinecraftServicesSignalingService createSignalingService(final String accessToken) {
        return new MinecraftServicesSignalingService();
    }

    public ServicesKeySet getServicesKeySet() {
        return ServicesKeySet.EMPTY;
    }
}
