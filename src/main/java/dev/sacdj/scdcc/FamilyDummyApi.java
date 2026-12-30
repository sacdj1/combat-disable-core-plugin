package dev.sacdj.scdcc;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;

import java.util.List;

/**
 * Optional, cross-plugin test-dummy system - same lazy-lookup, null-safe-
 * fallback pattern as {@link FamilyStatusApi}/{@link FamilyTeamApi}/{@link
 * FamilyOneShotApi}. Exact same method shape as each product's own local
 * dummy manager, deliberately, so a product's own {@code DummyListener}
 * (which decides whether a dummy hit should tag the attacker via ITS OWN
 * CombatManager - that part stays per-product, never centralized here)
 * needs no changes beyond forwarding to this when present. A server
 * running only SCDE (no SCDI) still gets dummy testing as long as SCDCC
 * is installed.
 */
public interface FamilyDummyApi {

    boolean isDummy(Entity entity);

    /** Used by each product's own proximity-tagging check, for dummy.
     * proximity-tagging - a nearby dummy counting as "another player". */
    List<Mannequin> currentDummies();

    /** @return an error message, or null on success. */
    String spawn(Player requester);

    void remove(Mannequin dummy);

    int removeAll();

    void setInvincible(Mannequin dummy, boolean invincible);

    boolean isInvincible(Mannequin dummy);

    /** Pinned dummies snap back to their spawn location instead of being
     * knocked around by hits - see {@code dummy.pinned-default}. */
    void setPinned(Mannequin dummy, boolean pinned);

    boolean isPinned(Mannequin dummy);

    void handleDamage(Mannequin dummy, EntityDamageEvent event);
}
