package dev.sacdj.scdcc;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Owns the actual combined-actionbar send. A per-player, insertion-ordered
 * map of sourceId -> fragment; every second, joins whatever's currently
 * registered for a player and sends it as one actionbar line. Runs on its
 * own fixed 1/sec cadence independent of when any individual product last
 * updated its own fragment, so the combined bar stays continuously
 * refreshed (and doesn't fade) regardless of timing offsets between
 * products' own update cycles.
 */
public final class FamilyStatusService implements FamilyStatusApi, Listener {

    private final JavaPlugin plugin;
    private final Map<UUID, Map<String, Component>> statuses = new ConcurrentHashMap<>();
    private final Map<UUID, Map<String, Component>> releaseFragments = new ConcurrentHashMap<>();
    private BukkitTask task;

    public FamilyStatusService(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 0L, 20L);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
        }
        statuses.clear();
        releaseFragments.clear();
    }

    @Override
    public void setStatus(Player player, String sourceId, Component fragment) {
        statuses.computeIfAbsent(player.getUniqueId(), id -> new LinkedHashMap<>()).put(sourceId, fragment);
    }

    @Override
    public void clearStatus(Player player, String sourceId) {
        Map<String, Component> playerStatuses = statuses.get(player.getUniqueId());
        if (playerStatuses == null) {
            return;
        }
        playerStatuses.remove(sourceId);
        if (playerStatuses.isEmpty()) {
            statuses.remove(player.getUniqueId());
        }
    }

    @Override
    public boolean hasAnyStatus(Player player) {
        Map<String, Component> playerStatuses = statuses.get(player.getUniqueId());
        return playerStatuses != null && !playerStatuses.isEmpty();
    }

    @Override
    public void announceTag(Player player, String sourceId, Component fragment) {
        setStatus(player, sourceId, fragment);
        Component combined = buildCombined(player.getUniqueId());
        if (combined != null) {
            player.showTitle(Title.title(titleMain(), combined, titleTimes()));
        }
    }

    @Override
    public void announceRelease(Player player, String sourceId, Component fragment) {
        UUID id = player.getUniqueId();
        releaseFragments.computeIfAbsent(id, key -> new LinkedHashMap<>()).put(sourceId, fragment);
        if (hasAnyStatus(player)) {
            // a sibling product still has this player tagged - wait for
            // IT to also release before actually showing anything, so the
            // combined line ends up naming every product that was part of
            // the encounter instead of firing early with only this one.
            return;
        }
        Map<String, Component> collected = releaseFragments.remove(id);
        if (collected == null || collected.isEmpty()) {
            return;
        }
        Component combined = joinFragments(collected.values());
        player.sendActionBar(Component.text("✔ Combat over - ").color(NamedTextColor.GREEN).append(combined));
        if (plugin.getConfig().getBoolean("display.title-on-release", false)) {
            player.showTitle(Title.title(titleRelease(), combined, titleTimes()));
        }
    }

    @Override
    public boolean claimTagFlashLabel(Player player) {
        if (!plugin.getConfig().getBoolean("display.combine-tag-flash-label", false)) {
            return true;
        }
        return !hasAnyStatus(player);
    }

    private Component titleRelease() {
        String text = plugin.getConfig().getString("display.title-release-text", "✔ Safe!");
        NamedTextColor color = NamedTextColor.NAMES.value(
                plugin.getConfig().getString("display.title-release-color", "green").toLowerCase(java.util.Locale.ROOT));
        return Component.text(text).color(color != null ? color : NamedTextColor.GREEN).decorate(TextDecoration.BOLD);
    }

    /** The ⚠ glyph, if present in the configured text, always renders
     * yellow regardless of display.title-main-color - the standard
     * "warning" color, kept legible/consistent even if an admin picks an
     * unusual main title color like DARK_PURPLE. */
    private Component titleMain() {
        String text = plugin.getConfig().getString("display.title-main-text", "⚠ In Combat!");
        NamedTextColor color = NamedTextColor.NAMES.value(
                plugin.getConfig().getString("display.title-main-color", "red").toLowerCase(java.util.Locale.ROOT));
        NamedTextColor resolvedColor = color != null ? color : NamedTextColor.RED;
        int warningIndex = text.indexOf('⚠');
        if (warningIndex < 0) {
            return Component.text(text).color(resolvedColor).decorate(TextDecoration.BOLD);
        }
        return Component.empty().decorate(TextDecoration.BOLD)
                .append(Component.text(text.substring(0, warningIndex)).color(resolvedColor))
                .append(Component.text("⚠").color(NamedTextColor.YELLOW))
                .append(Component.text(text.substring(warningIndex + 1)).color(resolvedColor));
    }

    private Title.Times titleTimes() {
        return Title.Times.times(
                Duration.ofMillis(Math.max(0, plugin.getConfig().getLong("display.title-fade-in-ms", 0))),
                Duration.ofMillis(Math.max(0, plugin.getConfig().getLong("display.title-stay-ms", 1000))),
                Duration.ofMillis(Math.max(0, plugin.getConfig().getLong("display.title-fade-out-ms", 250))));
    }

    private String fragmentSeparator() {
        return plugin.getConfig().getString("display.fragment-separator", " ");
    }

    /** No product-specific cleanup call is guaranteed to fire before a
     * player fully disconnects (each product clears its own entry on its
     * own release/quit path, but belt-and-suspenders here too) - drops the
     * player's whole entry outright so nothing lingers into their next
     * session if some path was missed. */
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        statuses.remove(event.getPlayer().getUniqueId());
        releaseFragments.remove(event.getPlayer().getUniqueId());
    }

    private void tick() {
        if (statuses.isEmpty()) {
            return;
        }
        for (UUID id : statuses.keySet()) {
            Component combined = buildCombined(id);
            if (combined == null) {
                continue;
            }
            Player player = plugin.getServer().getPlayer(id);
            if (player != null) {
                player.sendActionBar(combined);
            }
        }
    }

    /** Joins every currently-registered fragment for a player into one
     * space-separated line - shared by the actionbar's 1/sec {@link #tick}
     * and {@link #announceTag}'s combined title, so both always agree on
     * what's actually active for that player right now. Null if nothing's
     * registered (nothing to show). */
    private Component buildCombined(UUID id) {
        Map<String, Component> playerStatuses = statuses.get(id);
        if (playerStatuses == null || playerStatuses.isEmpty()) {
            return null;
        }
        return joinFragments(playerStatuses.values());
    }

    /** Shared by {@link #buildCombined} and {@link #announceRelease} -
     * joins any collection of fragments into one line with the configured
     * separator between each. */
    private Component joinFragments(java.util.Collection<Component> fragments) {
        Component separator = Component.text(fragmentSeparator());
        Component combined = Component.empty();
        boolean first = true;
        for (Component fragment : fragments) {
            if (!first) {
                combined = combined.append(separator);
            }
            first = false;
            combined = combined.append(fragment);
        }
        return combined;
    }
}
