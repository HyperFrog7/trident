package dev.trident.web;

import dev.trident.browser.Js;
import net.minecraft.SharedConstants;
import net.minecraft.client.ClientBootstrap;
import net.minecraft.server.Bootstrap;

/** Diagnostic entry point that runs the vanilla bootstrap without a window. */
public final class BootProbe {
    private BootProbe() {
    }

    public static void main(final String[] args) {
        try {
            SharedConstants.tryDetectVersion();
            Js.log("version " + SharedConstants.getCurrentVersion().name());
            long start = System.currentTimeMillis();
            Bootstrap.bootStrap();
            Js.log("bootstrap " + (System.currentTimeMillis() - start) + " ms");
            ClientBootstrap.bootstrap();
            Js.log("client bootstrap " + (System.currentTimeMillis() - start) + " ms");
            Js.set(Js.call(Js.global(), "getTridentStatus"), "diagnostic", "bootstrap-ok");
        } catch (Throwable throwable) {
            Js.error("BootProbe failed: " + throwable);
            throw throwable;
        }
    }
}
