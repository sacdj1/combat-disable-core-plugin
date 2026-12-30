package dev.sacdj.scdcc;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/**
 * Optional, cross-plugin combined actionbar - registered via {@link
 * org.bukkit.plugin.ServicesManager} (the standard optional-API pattern,
 * same mechanism Vault/PlaceholderAPI use). Any SCDI-family product looks
 * this up fresh each time it needs it
 * ({@code Bukkit.getServicesManager().load(FamilyStatusApi.class)}), never
 * cached - null-safe, falls back to sending its own independent actionbar
 * if SCDCC isn't installed.
 *
 * <p>{@code sourceId} is a short stable id per product ("scdi", "scde",
 * ...). {@code fragment} is that product's own pre-rendered icon + text for
 * THIS instant - already colored/phased by the product itself. SCDCC just
 * concatenates whatever fragments are currently registered for a player
 * into one actionbar line; it has no idea what a combat duration or phase
 * color even is.
 */
public interface FamilyStatusApi {

    void setStatus(Player player, String sourceId, Component fragment);

    void clearStatus(Player player, String sourceId);

    /** True if any product currently has a registered fragment for this
     * player, from ANY sourceId - including the caller's own, if it hasn't
     * cleared yet. Lets a product tell whether it's the last one still
     * holding a tag on this player before playing its own "combat over"
     * sound/message, so two products expiring on the same tick don't each
     * independently announce combat ending and double up the sound/text. */
    boolean hasAnyStatus(Player player);

    /** Sets {@code sourceId}'s fragment (same as {@link #setStatus}), then
     * shows one combined title on the player built from EVERY currently
     * registered fragment (icon + time, one per active product) - instead
     * of each product popping its own separate title on a fresh tag and
     * the last one to fire silently winning, which is all a player used to
     * see when two products tagged them close together. */
    void announceTag(Player player, String sourceId, Component fragment);

    /** Same accumulate-until-everyone's-out idea as {@link #announceTag},
     * mirrored for combat ENDING: registers sourceId's own "combat over"
     * fragment (e.g. {@code Component.text("items re-enabled")}) for this
     * player. A product should call this on EVERY one of its own releases,
     * unconditionally - even one whose own countdown finishes several
     * seconds before a sibling product's does, and even though nothing is
     * shown yet at that point. Once the last product still holding a tag
     * on this player also calls this (i.e. {@link #hasAnyStatus} is now
     * false), every fragment registered since the encounter began is
     * combined into one "Combat over" actionbar line (and, if
     * {@code display.title-on-release} is on, one title) and shown -
     * naming every product that was actually part of the encounter,
     * instead of a direct per-product {@code player.sendActionBar} call
     * where only whichever product happened to release last would
     * silently win with its own generic text while the rest went
     * unmentioned. Sound is deliberately NOT handled here - each product
     * keeps playing its own configured safe sound, gated on {@link
     * #hasAnyStatus} exactly as before, since {@link FamilySoundApi}'s
     * category-based dedupe already prevents that from doubling up. */
    void announceRelease(Player player, String sourceId, Component fragment);

    /** Whether the caller should be the one to show the "Tagged!" flash
     * label/symbol for a fresh tag - true if no OTHER product already has
     * a live status fragment registered for this player at this instant
     * (i.e. the caller is first, or the only one currently tagging them).
     * Always true if {@code display.combine-tag-flash-label} is off
     * (default - today's independent-per-product behavior, every product's
     * own flash always shows its own label, so two or three products
     * tagging the same player at once each show their own "(Tagged!)"
     * back to back in the combined actionbar). Call this ONCE per fresh
     * tag, before registering this product's own status via {@link
     * #announceTag}/{@link #setStatus} - not per flash frame, since once
     * the caller's own status is registered {@link #hasAnyStatus} would
     * always see at least itself. */
    boolean claimTagFlashLabel(Player player);
}
