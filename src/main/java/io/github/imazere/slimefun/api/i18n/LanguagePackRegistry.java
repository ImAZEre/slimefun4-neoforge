package io.github.imazere.slimefun.api.i18n;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Discovers and holds resource-loadable language packs for Guide switching.
 *
 * <p>Built-in packs are listed in {@link #BUILTIN_CODES} and loaded from
 * {@code assets/slimefun/lang/&lt;code&gt;.json}. Additional packs may be registered at runtime
 * (datapack / addon resource overlays can drop matching classpath files before bootstrap).
 */
public final class LanguagePackRegistry {
    /** Shipped NeoForge packs (honest partial Crowdin pipeline). */
    public static final List<String> BUILTIN_CODES = List.of("en_us", "de_de", "fr_fr", "zh_cn");

    private final Map<String, LanguagePack> packs = new ConcurrentHashMap<>();

    public LanguagePackRegistry() {
        reloadBuiltins();
    }

    public void reloadBuiltins() {
        for (String code : BUILTIN_CODES) {
            loadClasspath("assets/slimefun/lang/" + code + ".json")
                    .ifPresent(pack -> packs.put(pack.code(), pack));
        }
        if (!packs.containsKey(LanguagePack.DEFAULT_CODE)) {
            packs.put(
                    LanguagePack.DEFAULT_CODE,
                    new LanguagePack(
                            LanguagePack.DEFAULT_CODE,
                            "English",
                            Map.of(GuideKeys.LANGUAGE_NAME, "English")));
        }
    }

    public void register(LanguagePack pack) {
        Objects.requireNonNull(pack, "pack");
        packs.put(pack.code(), pack);
    }

    public Optional<LanguagePack> get(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(packs.get(LanguagePack.normalizeCode(code)));
    }

    public LanguagePack require(String code) {
        return get(code).orElseGet(() -> packs.get(LanguagePack.DEFAULT_CODE));
    }

    public List<LanguagePack> list() {
        List<LanguagePack> ordered = new ArrayList<>();
        for (String code : BUILTIN_CODES) {
            LanguagePack pack = packs.get(code);
            if (pack != null) {
                ordered.add(pack);
            }
        }
        for (LanguagePack pack : packs.values()) {
            if (!BUILTIN_CODES.contains(pack.code())) {
                ordered.add(pack);
            }
        }
        return List.copyOf(ordered);
    }

    public int size() {
        return packs.size();
    }

    /**
     * Translates {@code key} using {@code code}, falling back to {@code en_us}, then {@code key}.
     */
    public String translate(String code, String key) {
        Objects.requireNonNull(key, "key");
        Optional<String> direct = get(code).flatMap(pack -> pack.get(key));
        if (direct.isPresent()) {
            return direct.get();
        }
        if (!LanguagePack.DEFAULT_CODE.equals(LanguagePack.normalizeCode(code == null ? "" : code))) {
            Optional<String> english = get(LanguagePack.DEFAULT_CODE).flatMap(pack -> pack.get(key));
            if (english.isPresent()) {
                return english.get();
            }
        }
        return key;
    }

    public static Optional<LanguagePack> loadClasspath(String resourcePath) {
        Objects.requireNonNull(resourcePath, "resourcePath");
        String path = resourcePath.startsWith("/") ? resourcePath.substring(1) : resourcePath;
        try (InputStream in = LanguagePackRegistry.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                return Optional.empty();
            }
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                StringBuilder sb = new StringBuilder();
                char[] buf = new char[2048];
                int n;
                while ((n = reader.read(buf)) >= 0) {
                    sb.append(buf, 0, n);
                }
                return Optional.of(parseJson(guessCode(path), sb.toString()));
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read language pack " + path, ex);
        }
    }

    public static LanguagePack parseJson(String code, String json) {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(json, "json");
        JsonElement root = JsonParser.parseString(json);
        if (!root.isJsonObject()) {
            throw new IllegalArgumentException("Language pack must be a JSON object: " + code);
        }
        JsonObject object = root.getAsJsonObject();
        Map<String, String> entries = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
            if (entry.getValue().isJsonPrimitive()) {
                entries.put(entry.getKey(), entry.getValue().getAsString());
            }
        }
        String display = entries.getOrDefault(GuideKeys.LANGUAGE_NAME, code);
        return new LanguagePack(code, display, entries);
    }

    private static String guessCode(String path) {
        String name = path;
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        if (name.endsWith(".json")) {
            name = name.substring(0, name.length() - 5);
        }
        return LanguagePack.normalizeCode(name);
    }
}
