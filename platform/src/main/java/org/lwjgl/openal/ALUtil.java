package org.lwjgl.openal;

import java.util.ArrayList;
import java.util.List;
import org.lwjgl.system.MemoryUtil;

/** Browser-side stand-in for OpenAL utility calls. */
public class ALUtil {
    protected ALUtil() {
    }

    public static List<String> getStringList(final long device, final int parameter) {
        return new ArrayList<>();
    }

    public static String getEnumeratedValue(final int parameter, final int value) {
        return null;
    }

    public static float[] getVector(final int value) {
        return new float[6];
    }
}
