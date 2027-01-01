package dev.trident.web;

import dev.trident.browser.Js;
import java.io.File;
import java.net.Proxy;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import net.minecraft.SharedConstants;
import net.minecraft.client.ClientBootstrap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.main.GameConfig;
import net.minecraft.server.Bootstrap;
import com.mojang.blaze3d.platform.DisplayData;
import com.mojang.blaze3d.systems.RenderSystem;

/** Diagnostic entry point that attempts to construct the official client. */
public final class ClientProbe {
    private ClientProbe() {
    }

    public static void main(final String[] args) {
        try {
            SharedConstants.tryDetectVersion();
            Js.log("version " + SharedConstants.getCurrentVersion().name());
            Bootstrap.bootStrap();
            ClientBootstrap.bootstrap();
            User user = new User("Player", UUID.randomUUID(), "0", Optional.empty(), Optional.empty());
            GameConfig config = new GameConfig(
                new GameConfig.UserData(user, Proxy.NO_PROXY),
                new DisplayData(1280, 720, OptionalInt.empty(), OptionalInt.empty(), false),
                new GameConfig.FolderData(new File("."), new File("resourcepacks"), new File("assets"), null),
                new GameConfig.GameData(false, "26.4.1", "release", true, true, false, false, null, true),
                new GameConfig.QuickPlayData(null, GameConfig.QuickPlayVariant.DISABLED));
            Js.log("creating Minecraft");
            RenderSystem.initRenderThread();
            new Minecraft(config);
            Js.log("Minecraft constructed");
            Js.set(Js.call(Js.global(), "getTridentStatus"), "diagnostic", "client-ok");
        } catch (Throwable throwable) {
            for (Throwable current = throwable; current != null; current = current.getCause()) {
                Js.error("ClientProbe failed: " + current);
                for (StackTraceElement frame : current.getStackTrace()) {
                    Js.error("  at " + frame);
                }
            }
            throw throwable;
        }
    }
}
