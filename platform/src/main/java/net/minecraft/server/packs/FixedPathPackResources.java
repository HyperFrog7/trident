package net.minecraft.server.packs;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.ResourceMetadata;
import org.jspecify.annotations.Nullable;

/** Browser replacement for the path-backed vanilla pack. */
public class FixedPathPackResources implements PackResources {
    private final PackLocationInfo location;
    private final TridentPackResources delegate;

    public FixedPathPackResources(final PackLocationInfo location, final ResourceMetadata metadata,
            final Set<String> namespaces) {
        this.location = location;
        this.delegate = new TridentPackResources(location, metadata, namespaces);
    }

    public void listRawPaths(final PackType type, final Identifier resource, final Consumer<Path> output) {
        this.delegate.listRawPaths(type, resource, output);
    }

    @Override
    public @Nullable IoSupplier<InputStream> getRootResource(final String... path) {
        return this.delegate.getRootResource(path);
    }

    @Override
    public void listResources(final PackType type, final String namespace, final String directory,
            final PackResources.ResourceOutput output) {
        this.delegate.listResources(type, namespace, directory, output);
    }

    @Override
    public @Nullable IoSupplier<InputStream> getResource(final PackType type, final Identifier location) {
        return this.delegate.getResource(type, location);
    }

    @Override
    public Set<String> getNamespaces(final PackType type) {
        return this.delegate.getNamespaces(type);
    }

    @Override
    public <T> @Nullable T getMetadataSection(final MetadataSectionType<T> metadataSerializer) throws IOException {
        return this.delegate.getMetadataSection(metadataSerializer);
    }

    @Override
    public PackLocationInfo location() {
        return this.location;
    }

    @Override
    public void close() {
        this.delegate.close();
    }
}
