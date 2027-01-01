package org.teavm.classlib.java.net.http;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Browser classlib mapping for java.net.http.HttpHeaders. */
public final class THttpHeaders {
    private final Map<String, List<String>> map;

    private THttpHeaders(Map<String, List<String>> map) {
        this.map = map;
    }

    public static THttpHeaders of(Map<String, List<String>> headerMap, java.util.function.BiPredicate<String, String> filter) {
        return new THttpHeaders(headerMap == null ? Collections.emptyMap() : Collections.unmodifiableMap(headerMap));
    }

    public Map<String, List<String>> map() {
        return map;
    }

    public List<String> allValues(String name) {
        return map.getOrDefault(name.toLowerCase(), Collections.emptyList());
    }

    public java.util.Optional<String> firstValue(String name) {
        List<String> values = allValues(name);
        return values.isEmpty() ? java.util.Optional.empty() : java.util.Optional.of(values.get(0));
    }

    public java.util.OptionalLong firstValueAsLong(String name) {
        List<String> values = allValues(name);
        if (values.isEmpty()) {
            return java.util.OptionalLong.empty();
        }
        try {
            return java.util.OptionalLong.of(Long.parseLong(values.get(0).trim()));
        } catch (NumberFormatException e) {
            return java.util.OptionalLong.empty();
        }
    }
}
