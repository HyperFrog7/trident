package dev.trident.webgl2;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendOp;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.IndexType;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.StencilTest;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;

final class GlConst {
    private GlConst() {
    }

    static final int READ_FRAMEBUFFER = 36008;
    static final int DRAW_FRAMEBUFFER = 36009;
    static final int FRAMEBUFFER = 36160;
    static final int RENDERBUFFER = 36161;
    static final int COLOR_ATTACHMENT0 = 36064;
    static final int DEPTH_ATTACHMENT = 36096;
    static final int STENCIL_ATTACHMENT = 36128;
    static final int DEPTH_STENCIL_ATTACHMENT = 33306;
    static final int NONE = 0;
    static final int BACK = 1029;

    static final int ARRAY_BUFFER = 34962;
    static final int ELEMENT_ARRAY_BUFFER = 34963;
    static final int UNIFORM_BUFFER = 35345;
    static final int COPY_READ_BUFFER = 36662;
    static final int COPY_WRITE_BUFFER = 36663;
    static final int PIXEL_PACK_BUFFER = 35051;
    static final int PIXEL_UNPACK_BUFFER = 35052;
    static final int TEXTURE_2D = 3553;
    static final int TEXTURE_CUBE_MAP = 34067;
    static final int ACTIVE_TEXTURE = 34016;
    static final int TEXTURE_BINDING_2D = 32873;
    static final int TEXTURE_BINDING_CUBE_MAP = 34068;
    static final int PIXEL_UNPACK_BUFFER_BINDING = 35053;
    static final int[] CUBEMAP_TARGETS = { 34069, 34070, 34071, 34072, 34073, 34074 };

    static final int STATIC_DRAW = 35044;
    static final int DYNAMIC_DRAW = 35048;
    static final int STREAM_DRAW = 35040;

    static final int COLOR_BUFFER_BIT = 16384;
    static final int DEPTH_BUFFER_BIT = 256;
    static final int STENCIL_BUFFER_BIT = 1024;

    static final int DEPTH_TEST = 2929;
    static final int CULL_FACE = 2884;
    static final int BLEND = 3042;
    static final int SCISSOR_TEST = 3089;
    static final int POLYGON_OFFSET_FILL = 32823;
    static final int STENCIL_TEST = 2960;

    static final int TEXTURE_MAG_FILTER = 10240;
    static final int TEXTURE_MIN_FILTER = 10241;
    static final int TEXTURE_WRAP_S = 10242;
    static final int TEXTURE_WRAP_T = 10243;
    static final int TEXTURE_BASE_LEVEL = 33084;
    static final int TEXTURE_MAX_LEVEL = 33085;
    static final int TEXTURE_MIN_LOD = 33082;
    static final int TEXTURE_MAX_LOD = 33083;
    static final int TEXTURE_COMPARE_MODE = 34892;
    static final int NEAREST = 9728;
    static final int LINEAR = 9729;
    static final int NEAREST_MIPMAP_LINEAR = 9986;
    static final int LINEAR_MIPMAP_LINEAR = 9987;
    static final int CLAMP_TO_EDGE = 33071;
    static final int REPEAT = 10497;

    static final int FRAMEBUFFER_COMPLETE = 36053;
    static final int LINK_STATUS = 35714;
    static final int COMPILE_STATUS = 35713;
    static final int VERTEX_SHADER = 35633;
    static final int FRAGMENT_SHADER = 35632;
    static final int TEXTURE0 = 33984;
    static final int MAX_TEXTURE_IMAGE_UNITS = 34930;
    static final int MAX_COMBINED_TEXTURE_IMAGE_UNITS = 35661;
    static final int MAX_UNIFORM_BUFFER_BINDINGS = 35375;
    static final int UNIFORM_BUFFER_OFFSET_ALIGNMENT = 35380;
    static final int UNIFORM_BLOCK_DATA_SIZE = 35382;
    static final int MAX_TEXTURE_SIZE = 3379;
    static final int MAX_VERTEX_ATTRIBS = 34921;
    static final int MAX_DRAW_BUFFERS = 34852;
    static final int MAX_3D_TEXTURE_SIZE = 32883;
    static final int MAX_ARRAY_TEXTURE_LAYERS = 35071;
    static final int UNPACK_ALIGNMENT = 3317;
    static final int UNPACK_ROW_LENGTH = 3314;
    static final int UNPACK_IMAGE_HEIGHT = 32878;
    static final int UNPACK_SKIP_PIXELS = 3316;
    static final int UNPACK_SKIP_ROWS = 3315;
    static final int PACK_ALIGNMENT = 3333;
    static final int PACK_ROW_LENGTH = 3330;
    static final int PACK_SKIP_PIXELS = 3332;
    static final int PACK_SKIP_ROWS = 3331;
    static final int QUERY_RESULT = 34918;
    static final int QUERY_RESULT_AVAILABLE = 34919;
    static final int TIMESTAMP_EXT = 36392;
    static final int TIME_ELAPSED_EXT = 35007;
    static final int SYNC_GPU_COMMANDS_COMPLETE = 37143;
    static final int SYNC_FLUSH_COMMANDS_BIT = 1;
    static final int ALREADY_SIGNALED = 37146;
    static final int CONDITION_SATISFIED = 37148;
    static final int TIMEOUT_EXPIRED = 37147;
    static final int MAX_CLIENT_WAIT_TIMEOUT_WEBGL = 37447;
    static final int WAIT_FAILED = 37149;

    static final int RED = 6403;
    static final int RG = 33319;
    static final int RGB = 6407;
    static final int RGBA = 6408;
    static final int RED_INTEGER = 36244;
    static final int RG_INTEGER = 33320;
    static final int RGB_INTEGER = 36248;
    static final int RGBA_INTEGER = 36249;
    static final int DEPTH_COMPONENT = 6402;
    static final int DEPTH_STENCIL = 34041;
    static final int STENCIL_INDEX = 6401;

    static final int BYTE = 5120;
    static final int UNSIGNED_BYTE = 5121;
    static final int SHORT = 5122;
    static final int UNSIGNED_SHORT = 5123;
    static final int INT = 5124;
    static final int UNSIGNED_INT = 5125;
    static final int FLOAT = 5126;
    static final int HALF_FLOAT = 5131;
    static final int UNSIGNED_INT_2_10_10_10_REV = 33640;
    static final int UNSIGNED_INT_24_8 = 34042;
    static final int FLOAT_32_UNSIGNED_INT_24_8_REV = 36269;
    static final int UNSIGNED_INT_10F_11F_11F_REV = 35899;
    static final int STENCIL_INDEX8 = 36168;

    static final int R8 = 33321;
    static final int R8_SNORM = 36756;
    static final int RG8 = 33323;
    static final int RG8_SNORM = 36757;
    static final int RGB8 = 32849;
    static final int RGB8_SNORM = 36758;
    static final int RGBA8 = 32856;
    static final int RGBA8_SNORM = 36759;
    static final int R16 = 33322;
    static final int R16_SNORM = 36760;
    static final int RG16 = 33324;
    static final int RG16_SNORM = 36761;
    static final int RGB16 = 32852;
    static final int RGB16_SNORM = 36762;
    static final int RGBA16 = 32859;
    static final int RGBA16_SNORM = 36763;
    static final int R8UI = 33330;
    static final int R8I = 33329;
    static final int RG8UI = 33336;
    static final int RG8I = 33335;
    static final int RGB8UI = 36208;
    static final int RGB8I = 36239;
    static final int RGBA8UI = 36220;
    static final int RGBA8I = 36238;
    static final int R16UI = 33332;
    static final int R16I = 33331;
    static final int RG16UI = 33338;
    static final int RG16I = 33337;
    static final int RGB16UI = 36214;
    static final int RGB16I = 36232;
    static final int RGBA16UI = 36214;
    static final int RGBA16I = 36232;
    static final int R32UI = 33334;
    static final int R32I = 33333;
    static final int RG32UI = 33340;
    static final int RG32I = 33339;
    static final int RGB32UI = 36209;
    static final int RGB32I = 36227;
    static final int RGBA32UI = 36208;
    static final int RGBA32I = 36226;
    static final int R16F = 33325;
    static final int RG16F = 33327;
    static final int RGB16F = 34843;
    static final int RGBA16F = 34842;
    static final int R32F = 33326;
    static final int RG32F = 33328;
    static final int RGB32F = 34837;
    static final int RGBA32F = 34836;
    static final int RGB10_A2 = 32857;
    static final int RGB10_A2UI = 36975;
    static final int R11F_G11F_B10F = 35898;
    static final int DEPTH_COMPONENT16 = 33189;
    static final int DEPTH_COMPONENT24 = 33190;
    static final int DEPTH_COMPONENT32F = 36012;
    static final int DEPTH24_STENCIL8 = 35056;
    static final int DEPTH32F_STENCIL8 = 36013;

    static int toGl(final CompareOp op) {
        return switch (op) {
            case ALWAYS_PASS -> 519;
            case LESS_THAN -> 513;
            case LESS_THAN_OR_EQUAL -> 515;
            case EQUAL -> 514;
            case NOT_EQUAL -> 517;
            case GREATER_THAN_OR_EQUAL -> 518;
            case GREATER_THAN -> 516;
            case NEVER_PASS -> 512;
        };
    }

    static int toGl(final BlendFactor factor) {
        return switch (factor) {
            case CONSTANT_ALPHA -> 32771;
            case CONSTANT_COLOR -> 32769;
            case DST_ALPHA -> 772;
            case DST_COLOR -> 774;
            case ONE -> 1;
            case ONE_MINUS_CONSTANT_ALPHA -> 32772;
            case ONE_MINUS_CONSTANT_COLOR -> 32770;
            case ONE_MINUS_DST_ALPHA -> 773;
            case ONE_MINUS_DST_COLOR -> 775;
            case ONE_MINUS_SRC_ALPHA -> 771;
            case ONE_MINUS_SRC_COLOR -> 769;
            case SRC_ALPHA -> 770;
            case SRC_ALPHA_SATURATE -> 776;
            case SRC_COLOR -> 768;
            case ZERO -> 0;
        };
    }

    static int toGl(final BlendOp op) {
        return switch (op) {
            case ADD -> 32774;
            case SUBTRACT -> 32778;
            case REVERSE_SUBTRACT -> 32779;
            case MIN -> 32775;
            case MAX -> 32776;
        };
    }

    static int toGl(final PrimitiveTopology topology) {
        return switch (topology) {
            case LINES, DEBUG_LINES -> 1;
            case DEBUG_LINE_STRIP -> 3;
            case POINTS -> 0;
            case TRIANGLES, QUADS -> 4;
            case TRIANGLE_STRIP -> 5;
            case TRIANGLE_FAN -> 6;
        };
    }

    static int toGl(final IndexType type) {
        return type == IndexType.SHORT ? UNSIGNED_SHORT : UNSIGNED_INT;
    }

    static int toGl(final AddressMode mode) {
        return mode == AddressMode.REPEAT ? REPEAT : CLAMP_TO_EDGE;
    }

    static int toGl(final StencilTest.Op op) {
        return switch (op) {
            case KEEP -> 7680;
            case ZERO -> 0;
            case REPLACE -> 7681;
            case INCREMENT_CLAMP -> 7682;
            case DECREEMENT_CLAMP -> 7683;
            case INVERT -> 5386;
            case INCREMENT_WRAP -> 34055;
            case DECREMENT_WRAP -> 34056;
        };
    }

    static final class FormatInfo {
        final int internalFormat;
        final int format;
        final int type;
        final boolean depth;
        final boolean stencil;
        final boolean integer;
        final boolean normalized;

        FormatInfo(final int internalFormat, final int format, final int type, final boolean depth, final boolean stencil,
            final boolean integer, final boolean normalized) {
            this.internalFormat = internalFormat;
            this.format = format;
            this.type = type;
            this.depth = depth;
            this.stencil = stencil;
            this.integer = integer;
            this.normalized = normalized;
        }
    }

    static FormatInfo formatInfo(final GpuFormat format) {
        return switch (format) {
            case R8_UNORM -> new FormatInfo(R8, RED, UNSIGNED_BYTE, false, false, false, true);
            case R8_SNORM -> new FormatInfo(R8_SNORM, RED, BYTE, false, false, false, true);
            case RG8_UNORM -> new FormatInfo(RG8, RG, UNSIGNED_BYTE, false, false, false, true);
            case RG8_SNORM -> new FormatInfo(RG8_SNORM, RG, BYTE, false, false, false, true);
            case RGB8_UNORM -> new FormatInfo(RGB8, RGB, UNSIGNED_BYTE, false, false, false, true);
            case RGB8_SNORM -> new FormatInfo(RGB8_SNORM, RGB, BYTE, false, false, false, true);
            case RGBA8_UNORM -> new FormatInfo(RGBA8, RGBA, UNSIGNED_BYTE, false, false, false, true);
            case RGBA8_SNORM -> new FormatInfo(RGBA8_SNORM, RGBA, BYTE, false, false, false, true);
            case R16_UNORM -> new FormatInfo(R16, RED, UNSIGNED_SHORT, false, false, false, true);
            case R16_SNORM -> new FormatInfo(R16_SNORM, RED, SHORT, false, false, false, true);
            case RG16_UNORM -> new FormatInfo(RG16, RG, UNSIGNED_SHORT, false, false, false, true);
            case RG16_SNORM -> new FormatInfo(RG16_SNORM, RG, SHORT, false, false, false, true);
            case RGB16_UNORM -> new FormatInfo(RGB16, RGB, UNSIGNED_SHORT, false, false, false, true);
            case RGB16_SNORM -> new FormatInfo(RGB16_SNORM, RGB, SHORT, false, false, false, true);
            case RGBA16_UNORM -> new FormatInfo(RGBA16, RGBA, UNSIGNED_SHORT, false, false, false, true);
            case RGBA16_SNORM -> new FormatInfo(RGBA16_SNORM, RGBA, SHORT, false, false, false, true);
            case R8_UINT -> new FormatInfo(R8UI, RED_INTEGER, UNSIGNED_BYTE, false, false, true, false);
            case R8_SINT -> new FormatInfo(R8I, RED_INTEGER, BYTE, false, false, true, false);
            case RG8_UINT -> new FormatInfo(RG8UI, RG_INTEGER, UNSIGNED_BYTE, false, false, true, false);
            case RG8_SINT -> new FormatInfo(RG8I, RG_INTEGER, BYTE, false, false, true, false);
            case RGB8_UINT -> new FormatInfo(RGB8UI, RGB_INTEGER, UNSIGNED_BYTE, false, false, true, false);
            case RGB8_SINT -> new FormatInfo(RGB8I, RGB_INTEGER, BYTE, false, false, true, false);
            case RGBA8_UINT -> new FormatInfo(RGBA8UI, RGBA_INTEGER, UNSIGNED_BYTE, false, false, true, false);
            case RGBA8_SINT -> new FormatInfo(RGBA8I, RGBA_INTEGER, BYTE, false, false, true, false);
            case R16_UINT -> new FormatInfo(R16UI, RED_INTEGER, UNSIGNED_SHORT, false, false, true, false);
            case R16_SINT -> new FormatInfo(R16I, RED_INTEGER, SHORT, false, false, true, false);
            case RG16_UINT -> new FormatInfo(RG16UI, RG_INTEGER, UNSIGNED_SHORT, false, false, true, false);
            case RG16_SINT -> new FormatInfo(RG16I, RG_INTEGER, SHORT, false, false, true, false);
            case RGB16_UINT -> new FormatInfo(RGB16UI, RGB_INTEGER, UNSIGNED_SHORT, false, false, true, false);
            case RGB16_SINT -> new FormatInfo(RGB16I, RGB_INTEGER, SHORT, false, false, true, false);
            case RGBA16_UINT -> new FormatInfo(RGBA16UI, RGBA_INTEGER, UNSIGNED_SHORT, false, false, true, false);
            case RGBA16_SINT -> new FormatInfo(RGBA16I, RGBA_INTEGER, SHORT, false, false, true, false);
            case R32_UINT -> new FormatInfo(R32UI, RED_INTEGER, UNSIGNED_INT, false, false, true, false);
            case R32_SINT -> new FormatInfo(R32I, RED_INTEGER, INT, false, false, true, false);
            case RG32_UINT -> new FormatInfo(RG32UI, RG_INTEGER, UNSIGNED_INT, false, false, true, false);
            case RG32_SINT -> new FormatInfo(RG32I, RG_INTEGER, INT, false, false, true, false);
            case RGB32_UINT -> new FormatInfo(RGB32UI, RGB_INTEGER, UNSIGNED_INT, false, false, true, false);
            case RGB32_SINT -> new FormatInfo(RGB32I, RGB_INTEGER, INT, false, false, true, false);
            case RGBA32_UINT -> new FormatInfo(RGBA32UI, RGBA_INTEGER, UNSIGNED_INT, false, false, true, false);
            case RGBA32_SINT -> new FormatInfo(RGBA32I, RGBA_INTEGER, INT, false, false, true, false);
            case R16_FLOAT -> new FormatInfo(R16F, RED, HALF_FLOAT, false, false, false, false);
            case RG16_FLOAT -> new FormatInfo(RG16F, RG, HALF_FLOAT, false, false, false, false);
            case RGB16_FLOAT -> new FormatInfo(RGB16F, RGB, HALF_FLOAT, false, false, false, false);
            case RGBA16_FLOAT -> new FormatInfo(RGBA16F, RGBA, HALF_FLOAT, false, false, false, false);
            case R32_FLOAT -> new FormatInfo(R32F, RED, FLOAT, false, false, false, false);
            case RG32_FLOAT -> new FormatInfo(RG32F, RG, FLOAT, false, false, false, false);
            case RGB32_FLOAT -> new FormatInfo(RGB32F, RGB, FLOAT, false, false, false, false);
            case RGBA32_FLOAT -> new FormatInfo(RGBA32F, RGBA, FLOAT, false, false, false, false);
            case RGB10A2_UNORM -> new FormatInfo(RGB10_A2, RGBA, UNSIGNED_INT_2_10_10_10_REV, false, false, false, true);
            case RGB10A2_UINT -> new FormatInfo(RGB10_A2UI, RGBA_INTEGER, UNSIGNED_INT_2_10_10_10_REV, false, false, true, false);
            case RG11B10_FLOAT -> new FormatInfo(R11F_G11F_B10F, RGB, FLOAT, false, false, false, false);
            case D16_UNORM -> new FormatInfo(DEPTH_COMPONENT16, DEPTH_COMPONENT, UNSIGNED_SHORT, true, false, false, true);
            case D32_FLOAT -> new FormatInfo(DEPTH_COMPONENT32F, DEPTH_COMPONENT, FLOAT, true, false, false, false);
            case D24_UNORM_S8_UINT -> new FormatInfo(DEPTH24_STENCIL8, DEPTH_STENCIL, UNSIGNED_INT_24_8, true, true, false, true);
            case D32_FLOAT_S8_UINT -> new FormatInfo(DEPTH32F_STENCIL8, DEPTH_STENCIL, FLOAT_32_UNSIGNED_INT_24_8_REV, true, true, false, false);
            case S8_UINT -> new FormatInfo(STENCIL_INDEX8, STENCIL_INDEX, UNSIGNED_BYTE, false, true, true, false);
        };
    }

    static int attributeCount(final GpuFormat format) {
        return format.componentCount();
    }

    static int attributeType(final GpuFormat format) {
        return switch (format) {
            case R8_UNORM, RG8_UNORM, RGB8_UNORM, RGBA8_UNORM, R8_UINT, RG8_UINT, RGB8_UINT, RGBA8_UINT, S8_UINT -> UNSIGNED_BYTE;
            case R8_SNORM, RG8_SNORM, RGB8_SNORM, RGBA8_SNORM, R8_SINT, RG8_SINT, RGB8_SINT, RGBA8_SINT -> BYTE;
            case R16_UNORM, RG16_UNORM, RGB16_UNORM, RGBA16_UNORM, D16_UNORM, R16_UINT, RG16_UINT, RGB16_UINT, RGBA16_UINT -> UNSIGNED_SHORT;
            case R16_SNORM, RG16_SNORM, RGB16_SNORM, RGBA16_SNORM, R16_SINT, RG16_SINT, RGB16_SINT, RGBA16_SINT -> SHORT;
            case RGB10A2_UNORM, RGB10A2_UINT -> UNSIGNED_INT_2_10_10_10_REV;
            case R32_UINT, RG32_UINT, RGB32_UINT, RGBA32_UINT -> UNSIGNED_INT;
            case R32_SINT, RG32_SINT, RGB32_SINT, RGBA32_SINT -> INT;
            case R16_FLOAT, RG16_FLOAT, RGB16_FLOAT, RGBA16_FLOAT -> HALF_FLOAT;
            case R32_FLOAT, RG32_FLOAT, RGB32_FLOAT, RGBA32_FLOAT, D32_FLOAT -> FLOAT;
            case RG11B10_FLOAT -> UNSIGNED_INT_10F_11F_11F_REV;
            case D24_UNORM_S8_UINT -> UNSIGNED_INT_24_8;
            case D32_FLOAT_S8_UINT -> FLOAT_32_UNSIGNED_INT_24_8_REV;
        };
    }

    static boolean attributeInteger(final GpuFormat format) {
        return switch (format.componentType()) {
            case UINT_8, SINT_8, UINT_16, SINT_16, UINT_32, SINT_32 -> true;
            default -> false;
        };
    }

    static boolean attributeNormalized(final GpuFormat format) {
        return switch (format) {
            case R8_UNORM, R8_SNORM, RG8_UNORM, RG8_SNORM, RGB8_UNORM, RGB8_SNORM, RGBA8_UNORM, RGBA8_SNORM,
                 R16_UNORM, R16_SNORM, RG16_UNORM, RG16_SNORM, RGB16_UNORM, RGB16_SNORM, RGBA16_UNORM, RGBA16_SNORM,
                 RGB10A2_UNORM, D16_UNORM -> true;
            default -> false;
        };
    }
}
