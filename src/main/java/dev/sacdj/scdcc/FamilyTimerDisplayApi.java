package dev.sacdj.scdcc;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/**
 * Optional, cross-plugin combined floating countdown - same lazy-lookup,
 * null-safe-fallback pattern as {@link FamilyStatusApi} (the actionbar
 * equivalent of this). {@code sourceId} is a short stable id per product
 * ("scdi", "scde", ...). {@code fragment} is that product's own
 * pre-rendered icon + seconds for THIS instant. SCDCC owns exactly ONE
 * real {@link org.bukkit.entity.TextDisplay} per player, joining whatever
 * fragments are currently registered into one line and following the
 * player with it - instead of each installed product spawning its own
 * separate floating display that would visually stack/overlap.
 */
public interface FamilyTimerDisplayApi {

    void setTimerFragment(Player player, String sourceId, Component fragment);

    void clearTimerFragment(Player player, String sourceId);
}
