package net.minecraft.client.renderer.texture;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableList.Builder;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.io.IOException;
import java.io.Writer;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Map.Entry;
import net.minecraft.SharedConstants;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;

public class TextureAtlas implements AutoCloseable {
   private static final Logger LOGGER = LogUtils.getLogger();
   @Deprecated
   public static final Identifier LOCATION_BLOCKS = Identifier.withDefaultNamespace("textures/atlas/blocks.png");
   @Deprecated
   public static final Identifier LOCATION_ITEMS = Identifier.withDefaultNamespace("textures/atlas/items.png");
   @Deprecated
   public static final Identifier LOCATION_PARTICLES = Identifier.withDefaultNamespace("textures/atlas/particles.png");
   private List<TextureAtlasSprite> sprites = List.of();
   private List<SpriteContents.AnimationState> animatedTexturesStates = List.of();
   private Map<Identifier, TextureAtlasSprite> texturesByName = Map.of();
   private @Nullable TextureAtlasSprite missingSprite;
   private @Nullable TextureResources texture = null;
   private final TextureManager textureManager;
   private final Identifier location;
   private final int maxSupportedTextureSize;
   private int width;
   private int height;
   private int maxMipLevel;
   private int mipLevelCount;
   private GpuTextureView[] mipViews = new GpuTextureView[0];
   private @Nullable GpuBuffer spriteUbos;

   public TextureAtlas(final TextureManager textureManager, final Identifier location) {
      this.textureManager = textureManager;
      this.location = location;
      this.maxSupportedTextureSize = RenderSystem.getDevice().getDeviceInfo().limits().maxTextureSizeForFormat(GpuFormat.RGBA8_UNORM);
   }

   private void createTexture(final int newWidth, final int newHeight, final int newMipLevel) {
      LOGGER.info("Created: {}x{}x{} {}-atlas", new Object[]{newWidth, newHeight, newMipLevel, this.location});
      GpuDevice device = RenderSystem.getDevice();
      GpuTexture texture = device.createTexture(this.location::toString, 15, GpuFormat.RGBA8_UNORM, newWidth, newHeight, 1, newMipLevel + 1);
      GpuTextureView textureView = device.createTextureView(texture);
      GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
      this.texture = new TextureResources(texture, textureView, sampler);
      this.textureManager.registerProvider(this.location, new ExternalTextureProvider(this.texture));
      this.width = newWidth;
      this.height = newHeight;
      this.maxMipLevel = newMipLevel;
      this.mipLevelCount = newMipLevel + 1;
      this.mipViews = new GpuTextureView[this.mipLevelCount];

      for (int level = 0; level <= this.maxMipLevel; level++) {
         this.mipViews[level] = device.createTextureView(texture, level, 1);
      }
   }

   public void upload(final SpriteLoader.Preparations preparations) {
      this.clearTextureData();
      this.createTexture(preparations.width(), preparations.height(), preparations.mipLevel());
      this.texturesByName = Map.copyOf(preparations.regions());
      this.missingSprite = this.texturesByName.get(MissingTextureAtlasSprite.getLocation());
      if (this.missingSprite == null) {
         throw new IllegalStateException("Atlas '" + this.location + "' (" + this.texturesByName.size() + " sprites) has no missing texture sprite");
      }

      Builder<TextureAtlasSprite> spritesBuilder = ImmutableList.builder();
      int animatedSpriteCount = 0;

      for (TextureAtlasSprite sprite : preparations.regions().values()) {
         spritesBuilder.add(sprite);
         if (sprite.isAnimated()) {
            animatedSpriteCount++;
         }
      }

      this.sprites = spritesBuilder.build();
      if (animatedSpriteCount > 0) {
         Builder<SpriteContents.AnimationState> animationStates = ImmutableList.builder();
         int spriteUboSize = Mth.roundToward(SpriteContents.UBO_SIZE, RenderSystem.getDevice().getDeviceInfo().limits().minUniformOffsetAlignment());
         int uboBlockSize = spriteUboSize * this.mipLevelCount;
         ByteBuffer spriteUboBuffer = MemoryUtil.memAlloc(animatedSpriteCount * uboBlockSize);
         int animationIndex = 0;

         for (TextureAtlasSprite sprite : this.sprites) {
            if (sprite.isAnimated()) {
               sprite.uploadSpriteUbo(spriteUboBuffer, animationIndex * uboBlockSize, this.maxMipLevel, this.width, this.height, spriteUboSize);
               animationIndex++;
            }
         }

         GpuBuffer spriteUbos = RenderSystem.getDevice().createBuffer(() -> this.location + " sprite UBOs", 128, spriteUboBuffer);
         animationIndex = 0;

         for (TextureAtlasSprite sprite : this.sprites) {
            if (sprite.isAnimated()) {
               SpriteContents.AnimationState animationState = sprite.createAnimationState(
                  spriteUbos.slice(animationIndex * uboBlockSize, uboBlockSize), spriteUboSize
               );
               animationIndex++;
               if (animationState != null) {
                  animationStates.add(animationState);
               }
            }
         }

         this.spriteUbos = spriteUbos;
         this.animatedTexturesStates = animationStates.build();
         MemoryUtil.memFree(spriteUboBuffer);
      }

      this.uploadInitialContents();
      if (SharedConstants.DEBUG_DUMP_TEXTURE_ATLAS) {
         Path dumpDir = TextureUtil.getDebugTexturePath();

         try {
            Files.createDirectories(dumpDir);
            this.dumpSpriteNames(this.location, dumpDir);
            if (this.texture != null) {
               this.texture.dumpContents(this.location, dumpDir);
            }
         } catch (Exception e) {
            LOGGER.warn("Failed to dump atlas contents to {}", dumpDir);
         }
      }
   }

   private void uploadInitialContents() {
      CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
      List<TextureAtlasSprite> staticSprites = this.sprites.stream().filter(s -> !s.isAnimated()).toList();

      for (int level = 0; level <= this.maxMipLevel; level++) {
         int levelWidth = this.width >> level;
         int levelHeight = this.height >> level;
         if (levelWidth <= 0 || levelHeight <= 0) {
            continue;
         }
         NativeImage atlasImage = new NativeImage(levelWidth, levelHeight, false);

         try {
            blitStaticSprites(staticSprites, level, atlasImage);
            encoder.writeToTexture(
               this.texture.texture(), atlasImage.getPixelBytes(), level, 0, 0, 0, levelWidth, levelHeight
            );
         } finally {
            atlasImage.close();
         }
      }

      this.uploadAnimationFrames();
   }

   private static void blitStaticSprites(final List<TextureAtlasSprite> sprites, final int level, final NativeImage atlasImage) {
      int atlasWidth = atlasImage.getWidth();
      int[] destination = atlasImage.getPixelsABGR();

      for (TextureAtlasSprite sprite : sprites) {
         SpriteContents contents = sprite.contents();
         NativeImage sourceImage = contents.getMipLevelImage(level);
         int sourceWidth = sourceImage.getWidth();
         int sourceHeight = sourceImage.getHeight();
         int[] source = sourceImage.getPixelsABGR();
         int padding = sprite.getPadding() >> level;
         int destinationWidth = (contents.width() + sprite.getPadding() * 2) >> level;
         int destinationHeight = (contents.height() + sprite.getPadding() * 2) >> level;
         int destinationX = sprite.getX() >> level;
         int destinationY = sprite.getY() >> level;

         for (int dy = 0; dy < destinationHeight; dy++) {
            int sy = dy - padding;
            if (sy < 0) {
               sy = 0;
            } else if (sy >= sourceHeight) {
               sy = sourceHeight - 1;
            }
            int sourceRow = sy * sourceWidth;
            int destinationRow = (destinationY + dy) * atlasWidth + destinationX;
            if (padding > 0) {
               Arrays.fill(destination, destinationRow, destinationRow + padding, source[sourceRow]);
            }
            int middle = Math.min(sourceWidth, destinationWidth - padding);
            if (middle > 0) {
               System.arraycopy(source, sourceRow, destination, destinationRow + padding, middle);
            }
            int rightStart = padding + middle;
            if (rightStart < destinationWidth) {
               Arrays.fill(
                  destination, destinationRow + rightStart, destinationRow + destinationWidth, source[sourceRow + sourceWidth - 1]
               );
            }
         }
      }

      atlasImage.setPixelsABGR(destination);
   }

   public void dumpSpriteNames(final Identifier selfId, final Path dir) {
      String outputId = selfId.toDebugFileName();
      Path outputPath = dir.resolve(outputId + ".txt");

      try (Writer output = Files.newBufferedWriter(outputPath)) {
         for (Entry<Identifier, TextureAtlasSprite> e : this.texturesByName.entrySet().stream().sorted(Entry.comparingByKey()).toList()) {
            TextureAtlasSprite value = e.getValue();
            output.write(
               String.format(
                  Locale.ROOT, "%s\tx=%d\ty=%d\tw=%d\th=%d%n", e.getKey(), value.getX(), value.getY(), value.contents().width(), value.contents().height()
               )
            );
         }
      } catch (IOException e) {
         LOGGER.warn("Failed to write file {}", outputPath, e);
      }
   }

   public void cycleAnimationFrames() {
      if (this.texture != null) {
         for (SpriteContents.AnimationState animationState : this.animatedTexturesStates) {
            animationState.tick();
         }

         this.uploadAnimationFrames();
      }
   }

   private void uploadAnimationFrames() {
      if (this.animatedTexturesStates.stream().anyMatch(SpriteContents.AnimationState::needsToDraw)) {
         for (int level = 0; level <= this.maxMipLevel; level++) {
            try (RenderPass renderPass = RenderSystem.getDevice()
                  .createCommandEncoder()
                  .createRenderPass(() -> "Animate " + this.location, RenderPassLayouts.COLOR_ONLY, this.mipViews[level])) {
               RenderSystem.bindDefaultUniforms(renderPass);

               for (SpriteContents.AnimationState animationState : this.animatedTexturesStates) {
                  if (animationState.needsToDraw()) {
                     animationState.drawToAtlas(renderPass, animationState.getDrawUbo(level));
                  }
               }
            }
         }
      }
   }

   public TextureAtlasSprite getSprite(final Identifier location) {
      TextureAtlasSprite result = this.texturesByName.getOrDefault(location, this.missingSprite);
      if (result == null) {
         throw new IllegalStateException("Tried to lookup sprite, but atlas is not initialized");
      } else {
         return result;
      }
   }

   public TextureAtlasSprite missingSprite() {
      return Objects.requireNonNull(this.missingSprite, "Atlas not initialized");
   }

   public void clearTextureData() {
      for (GpuTextureView view : this.mipViews) {
         view.close();
      }

      this.mipViews = new GpuTextureView[0];
      this.sprites.forEach(TextureAtlasSprite::close);
      this.sprites = List.of();
      this.animatedTexturesStates.forEach(SpriteContents.AnimationState::close);
      this.animatedTexturesStates = List.of();
      this.texturesByName = Map.of();
      if (this.texture != null) {
         this.textureManager.release(this.location);
         this.texture.close();
         this.texture = null;
      }

      this.missingSprite = null;
      if (this.spriteUbos != null) {
         this.spriteUbos.close();
         this.spriteUbos = null;
      }
   }

   @Override
   public void close() {
      this.clearTextureData();
   }

   public Identifier location() {
      return this.location;
   }

   public int maxSupportedTextureSize() {
      return this.maxSupportedTextureSize;
   }

   public TextureResources getTexture() {
      if (this.texture == null) {
         throw new IllegalStateException("Texture not initialized");
      } else {
         return this.texture;
      }
   }
}
