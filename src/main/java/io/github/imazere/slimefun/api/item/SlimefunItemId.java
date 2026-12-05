package io.github.imazere.slimefun.api.item;

import java.util.Locale;
import java.util.Objects;

/**
 * Namespaced identifier for a registered Slimefun item.
 *
 * <p>Format mirrors Minecraft resource locations: {@code namespace:path}.
 * The core mod uses namespace {@code slimefun}; addons should use their own mod id.
 */
public final class SlimefunItemId {
    private final String namespace;
    private final String path;

    public SlimefunItemId(String namespace, String path) {
        this.namespace = requireToken(namespace, "namespace");
        this.path = requireToken(path, "path");
    }

    /**
     * Parses {@code namespace:path}. If no colon is present, namespace defaults to {@code slimefun}.
     */
    public static SlimefunItemId parse(String raw) {
        Objects.requireNonNull(raw, "raw");
        String trimmed = raw.trim();
        int colon = trimmed.indexOf(':');
        if (colon < 0) {
            return new SlimefunItemId("slimefun", trimmed);
        }
        return new SlimefunItemId(trimmed.substring(0, colon), trimmed.substring(colon + 1));
    }

    public String namespace() {
        return namespace;
    }

    public String path() {
        return path;
    }

    @Override
    public String toString() {
        return namespace + ':' + path;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof SlimefunItemId other)) {
            return false;
        }
        return namespace.equals(other.namespace) && path.equals(other.path);
    }

    @Override
    public int hashCode() {
        return Objects.hash(namespace, path);
    }

    private static String requireToken(String value, String label) {
        Objects.requireNonNull(value, label);
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException(label + " must not be empty");
        }
        for (int i = 0; i < normalized.length(); i++) {
            char c = normalized.charAt(i);
            if (!(c >= 'a' && c <= 'z')
                    && !(c >= '0' && c <= '9')
                    && c != '_'
                    && c != '-'
                    && c != '.') {
                throw new IllegalArgumentException(label + " has invalid character '" + c + "' in: " + value);
            }
        }
        return normalized;
    }
}
