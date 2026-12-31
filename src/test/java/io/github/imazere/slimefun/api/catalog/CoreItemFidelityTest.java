package io.github.imazere.slimefun.api.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
        assertTrue(snap.obtainable() >= 170, "survival BFS baseline with geo + vanilla crafts");
    }
}