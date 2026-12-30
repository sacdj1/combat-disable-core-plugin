package dev.sacdj.scdcc;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/**
 * Optional, cross-plugin combined below_name countdown - same lazy-lookup,
 * null-safe-fallback pattern as {@link FamilyStatusApi}/{@link
 * FamilyTimerDisplayApi}. {@code sourceId} is a short stable id per
 * product ("scdi", "scde", ...). {@code fragment} is that product's own
 * pre-rendered icon + seconds for THIS instant.
 *
 * <p>Unlike the actionbar or the floating TextDisplay, below_name is a
 * SINGLE global scoreboard slot AND a single per-player score - only one
 * product's own objective can ever actually occupy it, so without this,
 * two products both turning their own "timer under nametag" on doesn't
 * show both (there's no room to), it silently makes whichever one
 * registered its objective LAST boot the other out of the slot entirely,
 * even though the other keeps updating a score nobody can see. SCDCC owns
 * exactly ONE shared objective and uses Paper's per-score {@code
 * numberFormat(FixedFormat)} to show arbitrary combined TEXT in place of
 * a plain number, so every installed product's fragment actually shows,
 * joined on one line, instead of only whichever was configured last.
 */
public interface FamilyBelowNameApi {

    void setBelowNameFragment(Player player, String sourceId, Component fragment);

    void clearBelowNameFragment(Player player, String sourceId);
}
