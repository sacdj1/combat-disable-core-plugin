package dev.sacdj.scdcc;

import org.bukkit.entity.Player;

/**
 * Optional, cross-plugin one-shot-kill tracker/announcer - same lazy-lookup,
 * null-safe-fallback pattern as {@link FamilyStatusApi}/{@link
 * FamilyTeamApi}. Exact same method shape as each product's own local
 * OneShotTracker, deliberately, so no caller changes are needed anywhere:
 * each product's tracker becomes a thin delegator to this when SCDCC is
 * present (so a server running only SCDE, without SCDI, still gets
 * one-shot detection/announcements, and a hit routed through either
 * product counts toward the same fresh-encounter state), falling back to
 * its own independent local tracker when SCDCC isn't installed.
 */
public interface FamilyOneShotApi {

    /**
     * Called for every player-vs-player hit, victim's side.
     *
     * @param attacker whoever landed this hit - only used to fill the
     *                 {player}/{attacker} placeholders when {@code
     *                 one-shot.message} is customized, never affects
     *                 detection itself
     * @param victimWasTagged whether the victim was already tagged going
     *                        INTO this specific hit (before this hit's own
     *                        tagging is applied)
     * @param postDamageHealth victim's health after this hit's damage is
     *                         subtracted, computed by the caller since the
     *                         event fires before Bukkit applies it
     * @return true if this hit was announced as a one-shot
     */
    boolean onPlayerHit(Player victim, Player attacker, boolean victimWasTagged, double postDamageHealth);

    /** Fresh-encounter boundary - lets the next encounter's first hit count
     * again. */
    void onCombatEnd(Player player);

    /** A real death is always a fresh-encounter boundary, independent of
     * combat-end (e.g. reset-on-death off but the player still died). */
    void onDeath(Player player);
}
