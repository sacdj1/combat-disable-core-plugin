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
}
