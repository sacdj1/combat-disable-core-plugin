package dev.sacdj.scdcc;

import org.bukkit.entity.Player;

/**
 * Optional, cross-plugin sound arbitration - registered via {@link
 * org.bukkit.plugin.ServicesManager}, same pattern as every other Family*
 * API here. Each product still owns its own sound/pitch/volume choice
 * (this API never plays a sound itself) - it just decides, per player and
 * per category, whether THIS call is the one that gets to actually play.
 *
 * <p>Controlled by SCDCC's own {@code sounds.combine-sounds} (default
 * false): off keeps today's behavior, every product plays its own sound
 * completely independently, so two products tagging the same player at
 * once means two sounds stack. On makes {@link #claimSound} dedupe within
 * the same short instant, so only the first product to call for a given
 * player+category actually plays - the rest silently lose the claim
 * instead of layering an audibly-doubled sound.
 */
public interface FamilySoundApi {

    /**
     * @param category a short stable id for what's about to play
     *                 ("combat-tag", "retag", "safe" - i.e. "combat over")
     * @return true if the caller should go ahead and play its sound now;
     *         false if another product already claimed this exact
     *         player+category within this same instant and this call
     *         should stay silent
     */
    boolean claimSound(Player player, String category);
}
