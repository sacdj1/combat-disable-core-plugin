package dev.sacdj.scdcc;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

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

    /** No product-specific cleanup call is guaranteed to fire before a
     * player fully disconnects (each product clears its own entry on its
     * own release/quit path, but belt-and-suspenders here too) - drops the
     * player's whole entry outright so nothing lingers into their next
     * session if some path was missed. */
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        statuses.remove(event.getPlayer().getUniqueId());
    }

    private void tick() {
        if (statuses.isEmpty()) {
            return;
        }
        for (Map.Entry<UUID, Map<String, Component>> entry : statuses.entrySet()) {
            if (entry.getValue().isEmpty()) {
                continue;
            }
            Player player = plugin.getServer().getPlayer(entry.getKey());
            if (player == null) {
                continue;
            }
            Component combined = Component.empty();
            boolean first = true;
            for (Component fragment : entry.getValue().values()) {
                if (!first) {
                    combined = combined.append(Component.text(" "));
                }
                first = false;
                combined = combined.append(fragment);
            }
            player.sendActionBar(combined);
        }
    }
}
