package dev.sacdj.scdcc;

import net.md_5.bungee.api.ChatColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Straight port of SCDI's own OneShotTracker logic - "one-shot" = a
 * player's first hit of a fresh encounter (not already tagged going in) is
 * also the killing blow. Own {@code one-shot.*} config in SCDCC's
 * config.yml, independent of either product's own (now-unused-when-this-
 * is-present) one-shot settings.
 */
public final class FamilyOneShotService implements FamilyOneShotApi {

    private final JavaPlugin plugin;

    private final Map<UUID, Boolean> freshEncounter = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastCombatEndMillis = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastHitProcessedMillis = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> lastHitResult = new ConcurrentHashMap<>();

    /** Same-instant window for two calls to count as the SAME physical hit
     * - every installed SCDI-family product has its own CombatListener
     * independently listening to the same EntityDamageByEntityEvent/
     * ProjectileHitEvent and each calls {@link #onPlayerHit} once for it.
     * A bit wider than one server tick (50ms) since different plugins'
     * own listeners firing "on the same tick" can still land a few ms
     * apart, same reasoning as {@link FamilySoundService}'s own dedupe. */
    private static final long HIT_DEDUPE_WINDOW_MILLIS = 100L;

    public FamilyOneShotService(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
    }

    public void stop() {
        freshEncounter.clear();
        lastCombatEndMillis.clear();
        lastHitProcessedMillis.clear();
        lastHitResult.clear();
    }

    @Override
    public boolean onPlayerHit(Player victim, Player attacker, boolean victimWasTagged, double postDamageHealth) {
        UUID id = victim.getUniqueId();
        long now = System.currentTimeMillis();
        // without this, only whichever installed product's own listener
        // happens to fire FIRST for a given hit would ever see
        // wasOneShot=true (the state-consuming checks below only give a
        // real answer once) - every OTHER installed product would see a
        // false negative for the exact same hit, silently breaking their
        // own one-shot.no-tag-attacker/victim-on-kill for it even though
        // it genuinely was a one-shot for them too. Callers within the
        // window get the SAME cached answer the first caller computed,
        // instead of each re-consuming (and mostly failing) the
        // underlying fresh-encounter/cooldown state a second and third
        // time.
        Long lastProcessed = lastHitProcessedMillis.get(id);
        if (lastProcessed != null && now - lastProcessed < HIT_DEDUPE_WINDOW_MILLIS) {
            return Boolean.TRUE.equals(lastHitResult.get(id));
        }
        boolean result = resolveOneShot(victim, attacker, victimWasTagged, postDamageHealth);
        lastHitProcessedMillis.put(id, now);
        lastHitResult.put(id, result);
        return result;
    }

    private boolean resolveOneShot(Player victim, Player attacker, boolean victimWasTagged, double postDamageHealth) {
        boolean ignoreTag = plugin.getConfig().getBoolean("one-shot.ignore-tag", false);
        if (!ignoreTag) {
            if (victimWasTagged) {
                return false;
            }
            // only a fresh, untagged encounter's FIRST hit is eligible - the
            // very first hit (even a non-lethal one) permanently consumes
            // this slot for the rest of the encounter. With ignoreTag on,
            // this whole gate is skipped instead, so every hit stays
            // eligible - otherwise ignoreTag would only ever matter on a
            // player's literal first hit ever taken, making it a no-op in
            // practice for the "already mid-fight" scenario it exists for.
            boolean isFreshHit = freshEncounter.putIfAbsent(victim.getUniqueId(), Boolean.FALSE) == null;
            if (!isFreshHit) {
                return false;
            }
        }

        if (postDamageHealth > 0) {
            return false;
        }
        if (!plugin.getConfig().getBoolean("one-shot.announce", true)) {
            return false;
        }
        if (plugin.getConfig().getBoolean("one-shot.cooldown-enabled", false)) {
            Long lastEnd = lastCombatEndMillis.get(victim.getUniqueId());
            if (lastEnd != null) {
                long elapsedSeconds = (System.currentTimeMillis() - lastEnd) / 1000;
                if (elapsedSeconds < plugin.getConfig().getLong("one-shot.cooldown-seconds", 10)) {
                    return false;
                }
            }
        }

        announce(victim, attacker);
        return true;
    }

    @Override
    public void onCombatEnd(Player player) {
        freshEncounter.remove(player.getUniqueId());
        lastCombatEndMillis.put(player.getUniqueId(), System.currentTimeMillis());
    }

    @Override
    public void onDeath(Player player) {
        freshEncounter.remove(player.getUniqueId());
    }

    private void announce(Player victim, Player attacker) {
        Bukkit.broadcastMessage(oneShotMessage(victim, attacker));
        String sound = plugin.getConfig().getString("one-shot.sound", "");
        if (sound == null || sound.isBlank()) {
            return;
        }
        sound = sound.trim();
        float volume = (float) plugin.getConfig().getDouble("one-shot.sound-volume", 1.0);
        float pitch = (float) plugin.getConfig().getDouble("one-shot.sound-pitch", 1.0);
        if (plugin.getConfig().getBoolean("one-shot.sound-global", false)) {
            for (Player online : Bukkit.getOnlinePlayers()) {
                online.playSound(online.getLocation(), sound, volume, pitch);
            }
        } else {
            victim.getWorld().playSound(victim.getLocation(), sound, volume, pitch);
        }
    }

    /** {@code one-shot.message} (default blank) - blank keeps the original
     * built-in line exactly as it always was; any other value is used
     * as-is with {@code &}-color codes translated and {@code {player}}/
     * {@code {attacker}} substituted for the victim's/attacker's name, so
     * the original stays available (just type nothing/clear the field to
     * fall back to it) instead of being lost the moment someone
     * customizes the line. */
    private String oneShotMessage(Player victim, Player attacker) {
        String template = plugin.getConfig().getString("one-shot.message", "");
        if (template == null || template.isBlank()) {
            return ChatColor.RED + "⚔ " + ChatColor.RESET + victim.getName()
                    + ChatColor.GRAY + " was " + ChatColor.RED + "" + ChatColor.BOLD + "ONE-SHOT" + ChatColor.RESET + ChatColor.GRAY + "!";
        }
        return org.bukkit.ChatColor.translateAlternateColorCodes('&',
                template.replace("{player}", victim.getName()).replace("{attacker}", attacker.getName()));
    }
}
