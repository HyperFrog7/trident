package dev.trident.webgl2;

import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.api.pipeline.SpvModule;
import com.mojang.renderpearl.util.ShaderCompileException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

public final class GlslModule implements SpvModule {
    private static final byte[] MAGIC = "TRGLSL01".getBytes(StandardCharsets.US_ASCII);
    private final String name;
    private final String source;
    private final ShaderType type;
    private final String entryPoint;
    private final ByteBuffer spvBytes;
    private Reflection reflection;
    private boolean closed;

    public GlslModule(final String name, final String source, final ShaderType type, final String entryPoint) {
        this.name = name;
        this.source = source;
        this.type = type;
        this.entryPoint = entryPoint;
        byte[] text = source.getBytes(StandardCharsets.UTF_8);
        byte[] bytes = new byte[MAGIC.length + text.length];
        System.arraycopy(MAGIC, 0, bytes, 0, MAGIC.length);
        System.arraycopy(text, 0, bytes, MAGIC.length, text.length);
        this.spvBytes = ByteBuffer.wrap(bytes);
    }

    public static boolean isGlslModule(final ByteBuffer buffer) {
        if (buffer == null || buffer.remaining() < MAGIC.length) {
            return false;
        }
        int pos = buffer.position();
        for (int i = 0; i < MAGIC.length; i++) {
            if (buffer.get(pos + i) != MAGIC[i]) {
                return false;
            }
        }
        return true;
    }

    public static GlslModule fromBuffer(final String name, final ByteBuffer buffer, final ShaderType type, final String entryPoint)
        throws ShaderCompileException {
        if (!isGlslModule(buffer)) {
            throw new ShaderCompileException("Shader module '" + name + "' is not GLSL/ES source (SPIR-V is not consumed by the WebGL2 backend)");
        }
        byte[] bytes = new byte[buffer.remaining()];
        int pos = buffer.position();
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = buffer.get(pos + i);
        }
        String source = new String(bytes, MAGIC.length, bytes.length - MAGIC.length, StandardCharsets.UTF_8);
        return new GlslModule(name, source, type, entryPoint);
    }

    public String source() {
        return source;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public ByteBuffer spv() {
        return spvBytes.duplicate();
    }

    @Override
    public ShaderType type() {
        return type;
    }

    @Override
    public String entryPoint() {
        return entryPoint;
    }

    @Override
    public Reflection reflect() throws ShaderCompileException {
        if (reflection == null) {
            reflection = GlslReflection.parse(source, type);
        }
        return reflection;
    }

    @Override
    public Reflection getReflectionInfoIfAvailable() {
        if (reflection == null) {
            try {
                reflection = GlslReflection.parse(source, type);
            } catch (ShaderCompileException ignored) {
                return null;
            }
        }
        return reflection;
    }

    @Override
    public void close() {
        closed = true;
    }

    public boolean isClosed() {
        return closed;
    }

    public static final class Reflection implements SpvModule.Reflection {
        final List<SpvModule.Reflection.InterfaceVariable> inputs;
        final List<SpvModule.Reflection.InterfaceVariable> outputs;
        final List<SpvModule.Reflection.Descriptor> descriptors;
        final List<SpvModule.Reflection.PushConstant> pushConstants;

        Reflection(final List<SpvModule.Reflection.InterfaceVariable> inputs, final List<SpvModule.Reflection.InterfaceVariable> outputs,
            final List<SpvModule.Reflection.Descriptor> descriptors, final List<SpvModule.Reflection.PushConstant> pushConstants) {
            this.inputs = Collections.unmodifiableList(inputs);
            this.outputs = Collections.unmodifiableList(outputs);
            this.descriptors = Collections.unmodifiableList(descriptors);
            this.pushConstants = Collections.unmodifiableList(pushConstants);
        }

        @Override
        public List<SpvModule.Reflection.InterfaceVariable> inputs() {
            return inputs;
        }

        @Override
        public List<SpvModule.Reflection.InterfaceVariable> outputs() {
            return outputs;
        }

        @Override
        public List<SpvModule.Reflection.Descriptor> descriptors(final int resourceType) {
            java.util.ArrayList<SpvModule.Reflection.Descriptor> filtered = new java.util.ArrayList<>();
            for (SpvModule.Reflection.Descriptor descriptor : descriptors) {
                if (descriptor.resourceType() == resourceType) {
                    filtered.add(descriptor);
                }
            }
            return Collections.unmodifiableList(filtered);
        }

        @Override
        public List<SpvModule.Reflection.Descriptor> descriptors() {
            return descriptors;
        }

        @Override
        public List<SpvModule.Reflection.PushConstant> pushConstants() {
            return pushConstants;
        }

        static final class InterfaceVariable implements SpvModule.Reflection.InterfaceVariable {
            String name;
            Type type;
            int location;
            int decoration;

            InterfaceVariable(final String name, final int location, final Type type) {
                this.name = name;
                this.location = location;
                this.type = type;
            }

            @Override
            public String name() {
                return name;
            }

            @Override
            public SpvModule.Reflection.Type type() {
                return type;
            }

            @Override
            public int location() {
                return location;
            }

            @Override
            public void location(final int location) {
                this.location = location;
            }

            @Override
            public boolean hasDecoration(final int decoration) {
                return (this.decoration & decoration) != 0;
            }

            @Override
            public int decoration(final int decoration) {
                return this.decoration;
            }
        }

        static final class Descriptor implements SpvModule.Reflection.Descriptor {
            final String name;
            final Type type;
            final int resourceType;
            int setIndex;
            int binding;
            int inputAttachmentIndex;

            Descriptor(final String name, final int resourceType, final Type type, final int inputAttachmentIndex) {
                this.name = name;
                this.resourceType = resourceType;
                this.type = type;
                this.inputAttachmentIndex = inputAttachmentIndex;
            }

            @Override
            public String name() {
                return name;
            }

            @Override
            public SpvModule.Reflection.Type type() {
                return type;
            }

            @Override
            public int resourceType() {
                return resourceType;
            }

            @Override
            public int descriptorSetIndex() {
                return setIndex;
            }

            @Override
            public void descriptorSetIndex(final int index) {
                this.setIndex = index;
            }

            @Override
            public int binding() {
                return binding;
            }

            @Override
            public void binding(final int location) {
                this.binding = location;
            }

            @Override
            public int inputAttachmentIndex() {
                return inputAttachmentIndex;
            }
        }

        static final class Type implements SpvModule.Reflection.Type {
            final int baseType;
            final int dimensions;
            final int vectorSize;
            final int arrayDimensions;

            Type(final int baseType, final int dimensions, final int vectorSize, final int arrayDimensions) {
                this.baseType = baseType;
                this.dimensions = dimensions;
                this.vectorSize = vectorSize;
                this.arrayDimensions = arrayDimensions;
            }

            @Override
            public int baseType() {
                return baseType;
            }

            @Override
            public int dimensions() {
                return dimensions;
            }

            @Override
            public int vectorSize() {
                return vectorSize;
            }

            @Override
            public int arrayDimensions() {
                return arrayDimensions;
            }

            @Override
            public int arrayLength(final int dimensionIndex) {
                return 1;
            }
        }

        static final class PushConstant implements SpvModule.Reflection.PushConstant {
            final int size;

            PushConstant(final int size) {
                this.size = size;
            }

            @Override
            public int size() {
                return size;
            }
        }
    }
}
