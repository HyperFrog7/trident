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

    private static final byte[] BASE64_VALUES = new byte[128];

    static {
        java.util.Arrays.fill(BASE64_VALUES, (byte) -1);
        for (int i = 0; i < 26; i++) {
            BASE64_VALUES['A' + i] = (byte) i;
            BASE64_VALUES['a' + i] = (byte) (26 + i);
        }
        for (int i = 0; i < 10; i++) {
            BASE64_VALUES['0' + i] = (byte) (52 + i);
        }
        BASE64_VALUES['+'] = 62;
        BASE64_VALUES['/'] = 63;
    }

    private static @Nullable byte[] decodeBase64(final String text) {
        int length = text.length();
        if (length == 0) {
            return new byte[0];
        }
        if ((length & 3) != 0) {
            return null;
        }
        int padding = 0;
        if (text.charAt(length - 1) == '=') {
            padding++;
            if (length > 1 && text.charAt(length - 2) == '=') {
                padding++;
            }
        }
        int groups = length >> 2;
        byte[] output = new byte[groups * 3 - padding];
        int dst = 0;
        for (int i = 0; i < length; i += 4) {
            int c0 = text.charAt(i);
            int c1 = text.charAt(i + 1);
            int c2 = text.charAt(i + 2);
            int c3 = text.charAt(i + 3);
            if (c0 >= 128 || c1 >= 128 || c2 >= 128 || c3 >= 128) {
                return null;
            }
            int v0 = BASE64_VALUES[c0];
            int v1 = BASE64_VALUES[c1];
            int v2 = c2 == '=' ? 0 : BASE64_VALUES[c2];
            int v3 = c3 == '=' ? 0 : BASE64_VALUES[c3];
            if ((v0 | v1 | v2 | v3) < 0) {
                return null;
            }
            int bits = (v0 << 18) | (v1 << 12) | (v2 << 6) | v3;
            if (dst < output.length) {
                output[dst++] = (byte) (bits >> 16);
            }
            if (dst < output.length) {
                output[dst++] = (byte) (bits >> 8);
            }
            if (dst < output.length) {
                output[dst++] = (byte) bits;
            }
        }
        return output;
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
            byte[] decoded = decodeBase64(encoded);
            return decoded == null ? null : new ByteArrayInputStream(decoded);
        } catch (RuntimeException error) {
            return null;
        }
    }

    @Override
    public @Nullable IoSupplier<InputStream> getRootResource(final String... path) {
        String joined = String.join("/", path);
        if (!ResourceStore.has(joined)) {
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
        if (!ResourceStore.has(path)) {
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
