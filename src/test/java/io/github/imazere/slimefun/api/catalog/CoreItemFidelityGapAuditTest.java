package io.github.imazere.slimefun.api.catalog;

import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.SlimefunApi;

class CoreItemFidelityGapAuditTest {
    @Test
    void logStrictPartialGaps() {
        CoreWorldEffectProofRegistry.clearCachesForTests();
        SlimefunApi api = SlimefunApi.createDefault();
        CoreItemFidelity.GapReport report = CoreItemFidelity.gapReport(api);
        System.out.printf(
                "PARTIAL_GAPS total=%d notObtainable=%d noRecipe=%d noGameplay=%d recipeMismatch=%d%n",
                report.partialCount(),
                report.notObtainable().size(),
                report.noRecipe().size(),
                report.noGameplay().size(),
                report.recipeMismatch().size());
        report.noGameplay().stream().sorted().forEach(p -> System.out.println("NO_GAMEPLAY\t" + p));
    }
}