package io.github.imazere.slimefun.api.catalog;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.SlimefunApi;

/** Logs audited independent_strict gaps (gear vs other). */
class CoreAuditedStrictSnapshotTest {
    @Test
    void logAuditedGameplayGaps() {
        CoreAuditedWorldEffectProofRegistry.clearCachesForTests();
        SlimefunApi api = SlimefunApi.createDefault();
        CoreItemFidelity.Snapshot strict = CoreItemFidelity.analyzeIndependentStrict(api);
        CoreItemFidelity.GapReport gaps = CoreItemFidelity.gapReport(api);
        System.out.printf(
                "AUDITED_STRICT FULL=%d PARTIAL=%d%n",
                strict.counts().get(CoreItemFidelity.Status.FULL),
                strict.counts().get(CoreItemFidelity.Status.PARTIAL));
        gaps.noGameplay().stream()
                .sorted()
                .forEach(
                        path -> {
                            boolean gear =
                                    path.contains("jetpack")
                                            || path.contains("jetboots")
                                            || path.contains("talisman")
                                            || path.endsWith("_helmet")
                                            || path.endsWith("_chestplate")
                                            || path.endsWith("_leggings")
                                            || path.endsWith("_boots")
                                            || path.contains("backpack")
                                            || path.equals("parachute")
                                            || path.equals("elytra_cap")
                                            || path.equals("infused_elytra")
                                            || path.equals("soulbound_elytra")
                                            || path.equals("bee_wings");
                            System.out.println((gear ? "GEAR_GAP\t" : "OTHER_GAP\t") + path);
                        });
    }
}