package io.github.imazere.slimefun.api.catalog.gameplay;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import io.github.imazere.slimefun.api.machine.MachineLocation;
import io.github.imazere.slimefun.api.persistence.NamedWorldStorage;
import io.github.imazere.slimefun.api.tick.TickingMachine;

/**
 * Hologram projector state (upstream {@code HologramProjector} text + Y offset).
 *
 * <p>Idle ticker that keeps text/offset available for NeoForge armor-stand / text-display UX.
 */
public final class HologramProjectorLogic implements TickingMachine {
    public static final String DEFAULT_TEXT = "Edit me via the Projector";
    public static final double DEFAULT_OFFSET = 0.5d;

    private final String name;
    private final Supplier<MachineLocation> location;
    private final NamedWorldStorage storage;
    private String text = DEFAULT_TEXT;
    private double offset = DEFAULT_OFFSET;
    private boolean dirty;

    public HologramProjectorLogic(
            String name, Supplier<MachineLocation> location, NamedWorldStorage storage) {
        this.name = Objects.requireNonNull(name, "name");
        this.location = Objects.requireNonNull(location, "location");
        this.storage = Objects.requireNonNull(storage, "storage");
        load();
    }

    public String name() {
        return name;
    }

    public String text() {
        return text;
    }

    public void setText(String text) {
        this.text = Objects.requireNonNull(text, "text");
        dirty = true;
        persist();
    }

    public double offset() {
        return offset;
    }

    public void adjustOffset(double delta) {
        offset = Math.round((offset + delta) * 10.0d) / 10.0d;
        dirty = true;
        persist();
    }

    public void setOffset(double offset) {
        this.offset = offset;
        dirty = true;
        persist();
    }

    public boolean dirty() {
        return dirty;
    }

    public void clearDirty() {
        dirty = false;
    }

    public String locationKey() {
        MachineLocation loc = location.get();
        return loc.dimension().orElse("minecraft:overworld")
                + "@"
                + loc.x().orElse(0)
                + ","
                + loc.y().orElse(0)
                + ","
                + loc.z().orElse(0);
    }

    @Override
    public int tick() {
        return 0;
    }

    private void load() {
        Optional<String> saved = storage.loadHologram(locationKey());
        if (saved.isEmpty()) {
            return;
        }
        String raw = saved.get();
        int sep = raw.indexOf('\n');
        if (sep < 0) {
            text = raw;
            return;
        }
        text = raw.substring(0, sep);
        try {
            offset = Double.parseDouble(raw.substring(sep + 1));
        } catch (NumberFormatException ignored) {
            offset = DEFAULT_OFFSET;
        }
    }

    private void persist() {
        storage.saveHologram(locationKey(), text + "\n" + offset);
    }
}
