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
        SlimefunApi api = SlimefunApi.createDefault();
        CoreItemFidelity.Snapshot snap = CoreItemFidelity.analyze(api);

        System.out.printf(
                "CORE_ITEM_FIDELITY recipes=%d matcherOk=%d matcherFail=%d obtainable=%d FULL=%d PARTIAL=%d MISSING=%d INTENTIONAL=%d%n",
                snap.recipeCount(),
                snap.matcherOk(),
                snap.matcherFail(),
                snap.obtainable(),
                snap.counts().get(Status.FULL),
                snap.counts().get(Status.PARTIAL),
                snap.counts().get(Status.MISSING),
                snap.counts().get(Status.INTENTIONAL));
        assertTrue(snap.recipeCount() >= 450, "upstream ItemSetup graph");
        assertEquals(0, snap.matcherFail(), "registry recipes must self-match RecipeMatcher");
        assertEquals(35, snap.counts().get(Status.INTENTIONAL));
        assertEquals(0, snap.counts().get(Status.MISSING));
        assertTrue(snap.counts().get(Status.FULL) >= 100, "FULL should materially exceed zero after recipe port");
        assertTrue(snap.obtainable() >= 350, "survival BFS baseline with geo + vanilla crafts");
        assertTrue(snap.counts().get(Status.PARTIAL) == 0, "no PARTIAL after cluster obtainability closure");
        assertTrue(snap.counts().get(Status.FULL) >= 490, "FULL after obtainability graph closure");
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
        report.notObtainable().stream().sorted().limit(40).forEach(p -> System.out.println("NOT_OBT\t" + p));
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