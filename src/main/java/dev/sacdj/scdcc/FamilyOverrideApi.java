package dev.sacdj.scdcc;

import java.util.Map;

/**
 * Optional, cross-plugin config override - registered via {@link
 * org.bukkit.plugin.ServicesManager}, same pattern as every other Family*
 * API here. Unlike the rest of the Family* APIs (which unify specific,
 * predetermined behaviors), this one is deliberately generic: SCDCC's own
 * {@code overrides:} section in config.yml is keyed by product then by
 * ANY config key that product's own config.yml recognizes, e.g.
 *
 * <pre>
 * overrides:
 *   scdi:
 *     combat.duration-ms: 10000
 *     combat.retag-resets-timer: true
 * </pre>
 *
 * Each listed key forces that value on that product's config, in memory,
 * regardless of what the product's own config.yml says for it - anything
 * NOT explicitly listed stays fully independent, matching the flexibility
 * a server that only wants e.g. SCDE reacting to proximity (and SCDI only
 * to direct hits) already relies on. Not the same as the earlier-rejected
 * "unify all combat-trigger rules" idea - that would have forced a fixed
 * set of booleans to always agree; this is admin-opt-in, per-key, and
 * spans any setting, not just combat-trigger rules.
 */
public interface FamilyOverrideApi {

    /** @return the configured overrides for {@code sourceId} ("scdi",
     * "scde", "scci", ...) as a flat key -&gt; value map, ready to be
     * applied directly on top of that product's own config via {@code
     * cfg.set(key, value)} for each entry. Empty (never null) if none
     * configured for that product. */
    Map<String, Object> overridesFor(String sourceId);
}
