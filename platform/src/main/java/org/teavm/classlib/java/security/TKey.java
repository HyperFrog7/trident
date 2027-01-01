package org.teavm.classlib.java.security;

import java.security.spec.AlgorithmParameterSpec;

/** Browser classlib mapping for java.security.Key. */
public interface TKey {
    String getAlgorithm();

    String getFormat();

    byte[] getEncoded();

    default AlgorithmParameterSpec getParams() {
        return null;
    }
}
