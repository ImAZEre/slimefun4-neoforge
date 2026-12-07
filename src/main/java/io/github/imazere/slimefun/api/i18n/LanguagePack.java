package io.github.imazere.slimefun.api.i18n;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * One resource-loadable localization pack (Minecraft-style flat lang JSON).
 *
 * <p>Full Crowdin catalog coverage is not required: packs may contain only Guide chrome keys
 * (and grow over time). Missing keys fall back to {@code en_us}, then to the raw key.
 */
public final class LanguagePack {
    public static final String DEFAULT_CODE = "en_us";

    private final String code;
    private final String displayName;
    private final Map<String, String> entries;

    public LanguagePack(String code, String displayName, Map<String, String> entries) {
        this.code = normalizeCode(Objects.requireNonNull(code, "code"));
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        this.entries = Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(entries, "entries")));
    }

    public String code() {
        return code;
    }

    public String displayName() {
        return displayName;
    }

    public Map<String, String> entries() {
        return entries;
    }

    public Optional<String> get(String key) {
        Objects.requireNonNull(key, "key");
        return Optional.ofNullable(entries.get(key));
    }

    public String getOrDefault(String key, String fallback) {
        return get(key).orElse(fallback);
    }

    public static String normalizeCode(String code) {
        return code.trim().toLowerCase().replace('-', '_');
    }
}
