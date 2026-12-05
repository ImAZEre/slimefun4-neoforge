/**
 * Public API for Slimefun NeoForge addons.
 *
 * <p>This package (and its subpackages) is the stable surface addons should depend on.
 * Implementation details live under {@code io.github.imazere.slimefun} outside {@code api}.
 *
 * <h2>Surfaces</h2>
 * <ul>
 *   <li>{@link io.github.imazere.slimefun.api.item} — item ids, {@code SlimefunItem}, registry</li>
 *   <li>{@link io.github.imazere.slimefun.api.recipe} — recipe types and registration stubs</li>
 *   <li>{@link io.github.imazere.slimefun.api.tick} — machine tick queue with per-tick budget</li>
 *   <li>{@link io.github.imazere.slimefun.api.energy} — energy nodes and network transfer stubs</li>
 *   <li>{@link io.github.imazere.slimefun.api.persistence} — versioned world persistence hooks</li>
 * </ul>
 *
 * <p>Gameplay content (machines, items, recipes) is intentionally out of scope for the first API cut.
 */
package io.github.imazere.slimefun.api;
