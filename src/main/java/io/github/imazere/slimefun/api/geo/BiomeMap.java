package io.github.imazere.slimefun.api.geo;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;

/**
 * Upstream-style biome → supply value map loaded from Slimefun {@code biome-maps/*.json}.
 *
 * <p>JSON shape: {@code [ { "value": N, "biomes": ["minecraft:ocean", ...] }, ... ]}.
 */
public final class BiomeMap {
    private final Map<String, Integer> values;

    public BiomeMap(Map<String, Integer> values) {
        this.values = Map.copyOf(Objects.requireNonNull(values, "values"));
    }

    public OptionalInt get(String biomeId) {
        Integer value = values.get(normalize(biomeId));
        return value == null ? OptionalInt.empty() : OptionalInt.of(value);
    }

    public int getOrDefault(String biomeId, int defaultValue) {
        return get(biomeId).orElse(defaultValue);
    }

    public Map<String, Integer> asMap() {
        return Collections.unmodifiableMap(values);
    }

    public int size() {
        return values.size();
    }

    public static BiomeMap empty() {
        return new BiomeMap(Map.of());
    }

    public static BiomeMap parseJson(String json) {
        Objects.requireNonNull(json, "json");
        Map<String, Integer> parsed = new LinkedHashMap<>();
        String trimmed = json.trim();
        if (trimmed.isEmpty() || trimmed.equals("[]")) {
            return empty();
        }
        // Minimal array-of-objects parser for the fixed upstream biome-map schema.
        int i = 0;
        while (i < trimmed.length()) {
            int valueIdx = trimmed.indexOf("\"value\"", i);
            if (valueIdx < 0) {
                break;
            }
            int colon = trimmed.indexOf(':', valueIdx);
            int valueEnd = colon + 1;
            while (valueEnd < trimmed.length() && Character.isWhitespace(trimmed.charAt(valueEnd))) {
                valueEnd++;
            }
            int numStart = valueEnd;
            while (valueEnd < trimmed.length()
                    && (Character.isDigit(trimmed.charAt(valueEnd))
                            || trimmed.charAt(valueEnd) == '-')) {
                valueEnd++;
            }
            int supply = Integer.parseInt(trimmed.substring(numStart, valueEnd).trim());
            int biomesIdx = trimmed.indexOf("\"biomes\"", valueEnd);
            if (biomesIdx < 0) {
                break;
            }
            int arrStart = trimmed.indexOf('[', biomesIdx);
            int arrEnd = trimmed.indexOf(']', arrStart);
            if (arrStart < 0 || arrEnd < 0) {
                break;
            }
            String biomesBlob = trimmed.substring(arrStart + 1, arrEnd);
            for (String part : biomesBlob.split(",")) {
                String biome = part.trim().replace("\"", "");
                if (!biome.isEmpty()) {
                    parsed.put(normalize(biome), supply);
                }
            }
            i = arrEnd + 1;
        }
        return new BiomeMap(parsed);
    }

    public static BiomeMap loadClasspath(String resourcePath) {
        Objects.requireNonNull(resourcePath, "resourcePath");
        String path = resourcePath.startsWith("/") ? resourcePath.substring(1) : resourcePath;
        try (InputStream in = BiomeMap.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalArgumentException("Missing biome-map resource: " + path);
            }
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                StringBuilder sb = new StringBuilder();
                char[] buf = new char[2048];
                int n;
                while ((n = reader.read(buf)) >= 0) {
                    sb.append(buf, 0, n);
                }
                return parseJson(sb.toString());
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read biome-map " + path, ex);
        }
    }

    private static String normalize(String biomeId) {
        String trimmed = biomeId.trim();
        return trimmed.contains(":") ? trimmed : "minecraft:" + trimmed;
    }
}
