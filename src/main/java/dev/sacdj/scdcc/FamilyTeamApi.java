package dev.sacdj.scdcc;

import org.bukkit.entity.Player;

/**
 * Optional, cross-plugin shared team roster - same lazy-lookup,
 * null-safe-fallback pattern as {@link FamilyStatusApi}. Exact same method
 * shape as each product's own local team manager, deliberately, so no
 * command or caller changes are needed anywhere: each product's team
 * manager becomes a thin delegator to this when SCDCC is present, falling
 * back to its own independent local roster when it isn't.
 */
public interface FamilyTeamApi {

    int teamOf(Player player);

    boolean sameTeam(Player a, Player b);

    /** @return an error message, or null on success (a request was sent). */
    String request(Player requester, Player target);

    /** @return an error message, or null on success (target joined the requester's team). */
    String confirm(Player target);

    void reset(Player player);
}
