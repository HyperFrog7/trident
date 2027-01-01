package net.minecraft.client;

import com.mojang.renderpearl.api.device.GpuBackend;
import com.mojang.serialization.Codec;
import dev.trident.webgl2.WebGl2Backend;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

public enum PreferredGraphicsApi implements StringRepresentable {
   DEFAULT("default", "options.graphicsApi.default"),
   OPENGL("opengl", "options.graphicsApi.opengl"),
   VULKAN("vulkan", "options.graphicsApi.vulkanNonExperimental");

   public static final Codec<PreferredGraphicsApi> CODEC = StringRepresentable.fromEnum(PreferredGraphicsApi::values);
   private final String serializedName;
   private final Component key;

   PreferredGraphicsApi(final String serializedName, final String key) {
      this.serializedName = serializedName;
      this.key = Component.translatable(key);
   }

   public Component caption() {
      return this.key;
   }

   @Override
   public String getSerializedName() {
      return this.serializedName;
   }

   public GpuBackend[] getBackendsToTry() {
      return new GpuBackend[] { new WebGl2Backend() };
   }
}
