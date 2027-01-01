package net.minecraft.server.packs;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.server.packs.resources.ResourceMetadata;

/** Builds the vanilla pack over the browser resource archive. */
public class VanillaPackResourcesBuilder {
    public static Consumer<VanillaPackResourcesBuilder> developmentConfig = builder -> {};

    private static final class Layer {
        private ResourceMetadata metadata = ResourceMetadata.EMPTY;
        private final Set<String> namespaces = new HashSet<>();
    }

    private final Layer fullLayer = new Layer();
    private final List<Layer> layers = new ArrayList<>();

    public VanillaPackResourcesBuilder() {
        this.layers.add(new Layer());
    }

    public VanillaPackResourcesBuilder pushJarResources() {
        return this;
    }

    public VanillaPackResourcesBuilder pushClasspathResources(final PackType packType, final Class<?> source) {
        return this;
    }

    public VanillaPackResourcesBuilder applyDevelopmentConfig() {
        developmentConfig.accept(this);
        return this;
    }

    public VanillaPackResourcesBuilder pushUniversalPath(final Path path) {
        return this;
    }

    public VanillaPackResourcesBuilder pushAssetPath(final PackType packType, final Path path) {
        return this;
    }

    public VanillaPackResourcesBuilder setMetadata(final ResourceMetadata metadata) {
        this.fullLayer.metadata = metadata;
        for (Layer layer : this.layers) {
            layer.metadata = metadata;
        }
        return this;
    }

    public VanillaPackResourcesBuilder exposeNamespace(final String... namespaces) {
        List<String> list = List.of(namespaces);
        this.fullLayer.namespaces.addAll(list);
        for (Layer layer : this.layers) {
            layer.namespaces.addAll(list);
        }
        return this;
    }

    public VanillaPackResourcesBuilder pushLayer() {
        Layer layer = new Layer();
        layer.metadata = this.fullLayer.metadata;
        layer.namespaces.addAll(this.fullLayer.namespaces);
        this.layers.add(layer);
        return this;
    }

    public VanillaPackResources build(final PackLocationInfo location) {
        FixedPathPackResources full = new FixedPathPackResources(location, this.fullLayer.metadata,
                this.fullLayer.namespaces);
        List<PackResources> resourceLayers = new ArrayList<>();
        for (Layer layer : this.layers) {
            resourceLayers.add(new FixedPathPackResources(location, layer.metadata, layer.namespaces));
        }
        return new VanillaPackResources(full, resourceLayers);
    }
}
