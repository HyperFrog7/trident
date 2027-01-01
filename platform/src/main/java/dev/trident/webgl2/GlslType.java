package dev.trident.webgl2;

import java.util.Map;

final class GlslType {
    enum Base {
        VOID,
        BOOL,
        INT,
        UINT,
        FLOAT,
        STRUCT,
        SAMPLER,
        UNKNOWN
    }

    static final GlslType VOID = scalar(Base.VOID, "void");
    static final GlslType BOOL = scalar(Base.BOOL, "bool");
    static final GlslType INT = scalar(Base.INT, "int");
    static final GlslType UINT = scalar(Base.UINT, "uint");
    static final GlslType FLOAT = scalar(Base.FLOAT, "float");
    static final GlslType UNKNOWN = scalar(Base.UNKNOWN, "unknown");

    final Base base;
    final int cols;
    final int rows;
    final boolean matrix;
    final boolean array;
    final GlslType element;
    final String name;
    final boolean bufferSampler;
    final boolean subpassInput;
    final boolean shadowSampler;
    final Map<String, GlslType> fields;

    private GlslType(final Base base, final int cols, final int rows, final boolean matrix, final boolean array,
        final GlslType element, final String name, final boolean bufferSampler, final boolean subpassInput,
        final boolean shadowSampler, final Map<String, GlslType> fields) {
        this.base = base;
        this.cols = cols;
        this.rows = rows;
        this.matrix = matrix;
        this.array = array;
        this.element = element;
        this.name = name;
        this.bufferSampler = bufferSampler;
        this.subpassInput = subpassInput;
        this.shadowSampler = shadowSampler;
        this.fields = fields;
    }

    static GlslType scalar(final Base base, final String name) {
        return new GlslType(base, 1, 1, false, false, null, name, false, false, false, null);
    }

    static GlslType vector(final Base base, final int size) {
        String prefix = switch (base) {
            case FLOAT -> "vec";
            case INT -> "ivec";
            case UINT -> "uvec";
            case BOOL -> "bvec";
            default -> throw new IllegalArgumentException("Not a vector base: " + base);
        };
        return new GlslType(base, 1, size, false, false, null, prefix + size, false, false, false, null);
    }

    static GlslType matrix(final int columns, final int rows) {
        String name = columns == rows ? "mat" + columns : "mat" + columns + "x" + rows;
        return new GlslType(Base.FLOAT, columns, rows, true, false, null, name, false, false, false, null);
    }

    static GlslType struct(final String name, final Map<String, GlslType> fields) {
        return new GlslType(Base.STRUCT, 1, 1, false, false, null, name, false, false, false, fields);
    }

    static GlslType sampler(final Base base, final String name, final boolean bufferSampler,
        final boolean subpassInput, final boolean shadowSampler) {
        return new GlslType(Base.SAMPLER, 1, 1, false, false, null, name, bufferSampler, subpassInput,
            shadowSampler, null);
    }

    static GlslType arrayOf(final GlslType element) {
        return new GlslType(element.base, element.cols, element.rows, element.matrix, true, element,
            element.name + "[]", element.bufferSampler, element.subpassInput, element.shadowSampler,
            element.fields);
    }

    boolean isUnknown() {
        return base == Base.UNKNOWN;
    }

    boolean isScalar() {
        return !array && !matrix && cols == 1 && rows == 1;
    }

    boolean isVector() {
        return !array && !matrix && rows > 1 && cols == 1;
    }

    boolean isMatrix() {
        return matrix && !array;
    }

    boolean isNumeric() {
        return !array && (base == Base.INT || base == Base.UINT || base == Base.FLOAT);
    }

    boolean isFloatScalarOrVector() {
        return !array && !matrix && base == Base.FLOAT;
    }

    boolean isIntegerScalarOrVector() {
        return !array && !matrix && (base == Base.INT || base == Base.UINT);
    }

    GlslType withBase(final Base newBase) {
        if (array || matrix) {
            return this;
        }
        if (cols == 1 && rows == 1) {
            return newBase == Base.FLOAT ? FLOAT : newBase == Base.INT ? INT : newBase == Base.UINT ? UINT : BOOL;
        }
        return vector(newBase, rows);
    }

    GlslType elementOfArray() {
        return array && element != null ? element : UNKNOWN;
    }

    int componentCount() {
        return array ? element == null ? 0 : element.componentCount() * 4 : matrix ? cols * rows : rows;
    }

    String floatConstructorName() {
        if (matrix) {
            return name;
        }
        return rows == 1 ? "float" : "vec" + rows;
    }
}
