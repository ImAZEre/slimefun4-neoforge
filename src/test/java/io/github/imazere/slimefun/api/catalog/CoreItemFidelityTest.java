package io.github.imazere.slimefun.api.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import io.github.imazere.slimefun.api.SlimefunApi;
import io.github.imazere.slimefun.api.catalog.CoreItemFidelity.Status;

class CoreItemFidelityTest {
    @Test
    void upstreamRecipeGraphAndStrictItemBar() {
        CoreAuditedWorldEffectProofRegistry.clearCachesForTests();
        SlimefunApi apiProbe = SlimefunApi.createDefault();
        CoreItemFidelity.Snapshot probe = CoreItemFidelity.analyzeProbe(apiProbe);
        CoreAuditedWorldEffectProofRegistry.clearCachesForTests();
        SlimefunApi apiStrict = SlimefunApi.createDefault();
        CoreItemFidelity.Snapshot strict = CoreItemFidelity.analyzeIndependentStrict(apiStrict);

        System.out.printf(
                "CORE_ITEM_FIDELITY probe recipes=%d matcherOk=%d matcherFail=%d obtainable=%d FULL=%d PARTIAL=%d MISSING=%d INTENTIONAL=%d%n",
                probe.recipeCount(),
                probe.matcherOk(),
                probe.matcherFail(),
                probe.obtainable(),
                probe.counts().get(Status.FULL),
                probe.counts().get(Status.PARTIAL),
                probe.counts().get(Status.MISSING),
                probe.counts().get(Status.INTENTIONAL));
        System.out.printf(
                "CORE_ITEM_FIDELITY independent_strict recipes=%d matcherOk=%d matcherFail=%d obtainable=%d FULL=%d PARTIAL=%d MISSING=%d INTENTIONAL=%d%n",
                strict.recipeCount(),
                strict.matcherOk(),
                strict.matcherFail(),
                strict.obtainable(),
                strict.counts().get(Status.FULL),
                strict.counts().get(Status.PARTIAL),
                strict.counts().get(Status.MISSING),
                strict.counts().get(Status.INTENTIONAL));
        assertTrue(probe.recipeCount() >= 450, "upstream ItemSetup graph");
        assertEquals(0, probe.matcherFail(), "registry recipes must self-match RecipeMatcher");
        assertEquals(35, probe.counts().get(Status.INTENTIONAL));
        assertEquals(0, probe.counts().get(Status.MISSING));
        assertEquals(35, strict.counts().get(Status.INTENTIONAL));
        assertEquals(0, strict.counts().get(Status.MISSING));
        assertTrue(probe.obtainable() >= 150, "honest survival BFS without harness inflation");
        assertTrue(
                strict.counts().get(Status.FULL) > 81,
                "independent_strict must exceed fourteenth independent confirm FULL (81); target bar remains 320 without proof-registry inflation");
        assertTrue(strict.counts().get(Status.FULL) <= 360, "independent_strict must not log false 499 FULL closure");
        // Probe PARTIAL/FULL are log-only; authoritative progress is independent_strict (not harness closure).
    }

    @Disabled("Manual audit export")
    @Test
    void printPartialGapReasons() {
        SlimefunApi api = SlimefunApi.createDefault();
        CoreItemFidelity.GapReport report = CoreItemFidelity.gapReport(api);
        System.out.printf(
                "PARTIAL_GAPS total=%d notObtainable=%d noRecipe=%d noGameplay=%d recipeMismatch=%d%n",
                report.partialCount(),
                report.notObtainable().size(),
                report.noRecipe().size(),
                report.noGameplay().size(),
                report.recipeMismatch().size());
        report.noRecipe().forEach(p -> System.out.println("NO_RECIPE\t" + p));
        report.noGameplay().stream().sorted().forEach(p -> System.out.println("NO_GAMEPLAY\t" + p));
    }

    @Disabled("Manual audit export — removes 534-line CI stdout spam")
    @Test
    void printPerItemClassification() {
        SlimefunApi api = SlimefunApi.createDefault();
        CoreItemFidelity.Snapshot snap = CoreItemFidelity.analyze(api);
        snap.byPath().entrySet().stream()
                .sorted(java.util.Map.Entry.comparingByKey())
                .forEach(e -> System.out.println(e.getValue() + "\t" + e.getKey()));
    }
}