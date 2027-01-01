package net.minecraft.server.packs;

import dev.trident.browser.ResourceStore;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.ResourceMetadata;
import org.jspecify.annotations.Nullable;

/** PackResources backed by the packed vanilla assets served to the browser. */
final class TridentPackResources extends AbstractPackMetadataResources implements PackResources {
    private final ResourceMetadata builtInMetadata;
    private final Set<String> namespaces;

    TridentPackResources(final PackLocationInfo location, final ResourceMetadata builtInMetadata,
            final Set<String> namespaces) {
        super(location);
        this.builtInMetadata = builtInMetadata;
        this.namespaces = Set.copyOf(namespaces);
    }

    private static @Nullable InputStream open(final String path) {
        String encoded = ResourceStore.get(path);
        if (encoded == null) {
            return null;
        }
        if (encoded.isEmpty()) {
            return new ByteArrayInputStream(new byte[0]);
        }
        try {
            return new ByteArrayInputStream(Base64.getDecoder().decode(encoded));
        } catch (RuntimeException error) {
            return null;
        }
    }

    @Override
    public @Nullable IoSupplier<InputStream> getRootResource(final String... path) {
        String joined = String.join("/", path);
        if (ResourceStore.get(joined) == null) {
            return null;
        }
        return () -> open(joined);
    }

    void listRawPaths(final PackType type, final Identifier resource, final java.util.function.Consumer<java.nio.file.Path> output) {
        // Virtual paths have no java.nio.file.Path representation; built-in packs are fixed.
    }

    @Override
    public void listResources(final PackType type, final String namespace, final String directory,
            final PackResources.ResourceOutput output) {
        String prefix = type.getDirectory() + "/" + namespace + "/" + directory + "/";
        String listed = ResourceStore.list(prefix);
        if (listed.isEmpty()) {
            return;
        }
        for (String line : listed.split("\n")) {
            if (!line.startsWith(prefix)) {
                continue;
            }
            String relative = line.substring(prefix.length());
            Identifier id = Identifier.fromNamespaceAndPath(namespace, directory.isEmpty() ? relative : directory + "/" + relative);
            output.accept(id, () -> open(line));
        }
    }

    @Override
    public @Nullable IoSupplier<InputStream> getResource(final PackType type, final Identifier location) {
        String path = type.getDirectory() + "/" + location.getNamespace() + "/" + location.getPath();
        if (ResourceStore.get(path) == null) {
            return null;
        }
        return () -> open(path);
    }

    @Override
    public Set<String> getNamespaces(final PackType type) {
        if (!this.namespaces.isEmpty()) {
            return this.namespaces;
        }
        String listed = ResourceStore.namespaces(type.getDirectory());
        if (listed.isEmpty()) {
            return Set.of();
        }
        Set<String> result = new LinkedHashSet<>();
        for (String name : listed.split("\n")) {
            if (!name.isEmpty()) {
                result.add(name);
            }
        }
        return result;
    }

    @Override
    public <T> @Nullable T getMetadataSection(final MetadataSectionType<T> metadataSerializer) throws IOException {
        try {
            T loaded = super.getMetadataSection(metadataSerializer);
            if (loaded != null) {
                return loaded;
            }
        } catch (Exception ignored) {
            // Fall through to the built-in metadata supplied by ClientPackSource.
        }
        return this.builtInMetadata.getSection(metadataSerializer).orElse(null);
    }

    @Override
    public void close() {
    }
}
