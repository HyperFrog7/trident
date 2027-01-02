package dev.trident.web;

import com.mojang.blaze3d.platform.DisplayData;
import com.mojang.blaze3d.systems.RenderSystem;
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
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.main.GameConfig;
import net.minecraft.server.Bootstrap;
import org.lwjgl.sdl.SDLBridge;
import org.teavm.jso.JSExport;
import org.teavm.jso.JSObject;

public final class TridentMain {
    private static JSObject canvas;
    private static boolean ready;
    private static boolean titleReady;
    private static Minecraft minecraft;

    private TridentMain() {
    }

    public static void main(String[] args) {
        Js.log("Trident web runtime starting");
        canvas = Js.elementById("trident-canvas");
        if (Js.isNull(canvas)) {
            canvas = Js.createElement("canvas");
            Js.set(canvas, "id", "trident-canvas");
            JSObject root = Js.elementById("root");
            Js.appendChild(Js.isNull(root) ? Js.documentBody() : root, canvas);
        }
        Js.setNumber(canvas, "width", 1280);
        Js.setNumber(canvas, "height", 720);
        try {
            bootClient();
        } catch (Throwable throwable) {
            Js.error("Trident boot failed: " + throwable);
            setStatus("boot-failed", String.valueOf(throwable));
            setStatus("error", String.valueOf(throwable));
            throw throwable;
        }
        ready = true;
        frame(0);
    }

    private static void setStatus(final String key, final String value) {
        Js.set(Js.call(Js.global(), "getTridentStatus"), key, value);
    }

    private static void setStatusNumber(final String key, final double value) {
        Js.setNumber(Js.call(Js.global(), "getTridentStatus"), key, value);
    }

    private static void bootClient() {
        setStatus("diagnostic", "bootstrap");
        setStatusNumber("bootstrapStartAt", Js.now());
        SharedConstants.tryDetectVersion();
        Js.log("version " + SharedConstants.getCurrentVersion().name());
        Bootstrap.bootStrap();
        setStatusNumber("bootstrapCoreAt", Js.now());
        ClientBootstrap.bootstrap();
        setStatusNumber("bootstrapClientAt", Js.now());
        Js.log("client bootstrap complete");
        setStatus("diagnostic", "starting-client-thread");
        Thread clientThread = new Thread(() -> {
            try {
                RenderSystem.initRenderThread();
                setStatusNumber("renderThreadAt", Js.now());
                setStatus("diagnostic", "constructing-client");
                User user = new User("Player", UUID.randomUUID(), "0", Optional.empty(), Optional.empty());
                GameConfig config = new GameConfig(
                    new GameConfig.UserData(user, Proxy.NO_PROXY),
                    new DisplayData(1280, 720, OptionalInt.empty(), OptionalInt.empty(), false),
                    new GameConfig.FolderData(new File("."), new File("resourcepacks"), new File("assets"), null),
                    new GameConfig.GameData(false, "26.4.1", "release", true, true, false, false, null, true),
                    new GameConfig.QuickPlayData(null, GameConfig.QuickPlayVariant.DISABLED));
                minecraft = new Minecraft(config);
                setStatusNumber("clientConstructedAt", Js.now());
                // The browser has no persisted options file, so skip the first-run
                // accessibility setup and land on the title screen.
                minecraft.options.onboardAccessibility = false;
                applyQueryOptions(minecraft);
                Js.log("Minecraft constructed");
                setStatus("diagnostic", "client-constructed");
                minecraft.run();
            } catch (Throwable throwable) {
                Js.error("Trident client failed: " + throwable);
                setStatus("error", String.valueOf(throwable));
                setStatus("boot-failed", String.valueOf(throwable));
            }
        }, "Client");
        clientThread.setDaemon(true);
        clientThread.start();
        setStatus("diagnostic", "client-loop");
    }

    private static void applyQueryOptions(final Minecraft minecraft) {
        String renderDistance = Js.queryParam("rd");
        if (renderDistance != null) {
            try {
                int value = Integer.parseInt(renderDistance);
                if (value >= 2 && value <= 32) {
                    minecraft.options.renderDistance().set(value);
                }
            } catch (NumberFormatException ignored) {
            }
        }
        String simulationDistance = Js.queryParam("sd");
        if (simulationDistance != null) {
            try {
                int value = Integer.parseInt(simulationDistance);
                if (value >= 5 && value <= 32) {
                    minecraft.options.simulationDistance().set(value);
                }
            } catch (NumberFormatException ignored) {
            }
        }
    }

    private static void frame(double timeSeconds) {
        tridentFrame(timeSeconds);
    }

    // Static @JSExport methods only become flat wasm exports on the entry class, so the
    // browser input bridge reaches the SDL stand-ins through these forwarders.
    @JSExport
    public static void key(final int down, final int scancode, final int keycode, final boolean repeat,
            final boolean shift, final boolean ctrl, final boolean alt, final boolean meta) {
        SDLBridge.key(down, scancode, keycode, repeat, shift, ctrl, alt, meta);
    }

    @JSExport
    public static void text(final String value) {
        SDLBridge.text(value);
    }

    @JSExport
    public static void mouseMove(final float x, final float y, final float xrel, final float yrel) {
        SDLBridge.mouseMove(x, y, xrel, yrel);
    }

    @JSExport
    public static void mouseButton(final int button, final int down, final boolean shift, final boolean ctrl,
            final boolean alt, final boolean meta) {
        SDLBridge.mouseButton(button, down, shift, ctrl, alt, meta);
    }

    @JSExport
    public static void mouseWheel(final float wheelX, final float wheelY) {
        SDLBridge.mouseWheel(wheelX, wheelY);
    }

    @JSExport
    public static void resize(final int width, final int height) {
        SDLBridge.resize(width, height);
    }

    @JSExport
    public static void focus(final boolean focused) {
        SDLBridge.focus(focused);
    }

    @JSExport
    public static void cursorEnter(final boolean entered) {
        SDLBridge.cursorEnter(entered);
    }

    @JSExport
    public static void closeRequested() {
        SDLBridge.closeRequested();
    }

    @JSExport
    public static boolean relativeMouse() {
        return SDLBridge.relativeMouse();
    }

    @JSExport
    public static String takeClipboardWrite() {
        return SDLBridge.takeClipboardWrite();
    }

    @JSExport
    public static void setClipboard(final String value) {
        SDLBridge.setClipboard(value);
    }

    @JSExport
    public static void tridentFrame(double timeSeconds) {
        if (!ready) {
            return;
        }
        Js.setNumber(Js.global(), "__tridentFrameTime", timeSeconds);
        if (minecraft == null) {
            return;
        }
        JSObject status = Js.call(Js.global(), "getTridentStatus");
        if (!titleReady && minecraft.gui.screen() instanceof TitleScreen) {
            titleReady = true;
            Js.set(status, "titleReady", "true");
            Js.setNumber(status, "titleReadyAt", Js.now());
            Js.log("title screen ready");
        }
        if (minecraft.level != null && !"true".equals(Js.getString(status, "levelReady"))) {
            Js.set(status, "levelReady", "true");
            setStatusNumber("levelAt", Js.now());
        }
        if (minecraft.level != null && minecraft.gui.screen() == null && !"true".equals(Js.getString(status, "worldReady"))) {
            Js.set(status, "worldReady", "true");
            Js.setNumber(status, "worldReadyAt", Js.now());
            Js.log("world ready");
        }
    }
}
