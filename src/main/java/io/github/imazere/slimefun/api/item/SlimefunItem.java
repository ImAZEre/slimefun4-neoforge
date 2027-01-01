package io.github.imazere.slimefun.api.item;

import java.util.Objects;
import java.util.Optional;

/**
 * Base type for Slimefun-registered items (addon-facing).
 *
 * <p>This is the NeoForge counterpart to Bukkit Slimefun's {@code SlimefunItem}: a logical item
 * definition keyed by {@link SlimefunItemId}, not yet bound to a concrete Minecraft {@code Item}.
 * Binding to registry objects happens in a later content wave.
 */
public class SlimefunItem {
    private final SlimefunItemId id;
    private final String displayName;
    private boolean enabled = true;
    private boolean enchantable = true;
    private String wikiUrl;

    public SlimefunItem(SlimefunItemId id, String displayName) {
        this.id = Objects.requireNonNull(id, "id");
        this.displayName = Objects.requireNonNull(displayName, "displayName");
        if (displayName.isBlank()) {
            throw new IllegalArgumentException("displayName must not be blank");
        }
    }

    public final SlimefunItemId getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Enables or disables the item at runtime. Disabled items remain registered but should not
     * be craftable or placeable once those systems exist.
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /** Whether enchantment / soulbound runes and auto-enchanter may target this item (upstream default true). */
    public boolean isEnchantable() {
        return enchantable;
    }

    public void setEnchantable(boolean enchantable) {
        this.enchantable = enchantable;
    }

    /** Optional official wiki page URL shown in the guide recipe page. */
    public Optional<String> wikiUrl() {
        return Optional.ofNullable(wikiUrl);
    }

    public void setWikiUrl(String wikiUrl) {
        if (wikiUrl != null && wikiUrl.isBlank()) {
            throw new IllegalArgumentException("wikiUrl must not be blank");
        }
        this.wikiUrl = wikiUrl;
    }

    /**
     * Called after the item is accepted into the {@link ItemRegistry}. Override for post-register hooks.
     */
    public void onRegister() {
        // default: no-op
    }

    @Override
    public String toString() {
        return "SlimefunItem[" + id + "]";
    }
}
