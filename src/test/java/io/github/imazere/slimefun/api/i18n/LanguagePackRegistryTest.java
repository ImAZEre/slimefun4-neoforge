package io.github.imazere.slimefun.api.i18n;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LanguagePackRegistryTest {
    @Test
    void loadsBuiltinPacksFromClasspath() {
        LanguagePackRegistry registry = new LanguagePackRegistry();
        assertTrue(registry.size() >= 4);
        assertEquals("English", registry.require("en_us").displayName());
        assertEquals("Deutsch", registry.require("de_de").displayName());
        assertEquals("Français", registry.require("fr_fr").displayName());
        assertEquals("简体中文", registry.require("zh_cn").displayName());
    }

    @Test
    void translatesWithFallbackToEnglishThenKey() {
        LanguagePackRegistry registry = new LanguagePackRegistry();
        assertEquals("Back", registry.translate("en_us", GuideKeys.BACK));
        assertEquals("Zurück", registry.translate("de_de", GuideKeys.BACK));
        // Unknown key falls through to English miss, then raw key.
        assertEquals("guide.totally.missing", registry.translate("fr_fr", "guide.totally.missing"));
    }

    @Test
    void parseJsonReadsFlatStringMap() {
        LanguagePack pack = LanguagePackRegistry.parseJson(
                "es_es",
                """
                {
                  "guide.language.name": "Español",
                  "guide.back": "Atrás"
                }
                """);
        assertEquals("es_es", pack.code());
        assertEquals("Español", pack.displayName());
        assertEquals("Atrás", pack.getOrDefault(GuideKeys.BACK, "?"));
    }
}
