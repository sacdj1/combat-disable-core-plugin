package dev.sacdj.scdcc;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class FamilySoundService implements FamilySoundApi, Listener {

    /** Same-instant window for a claim to count as a duplicate - a bit
     * wider than one server tick (50ms) since two products' own scheduled
     * tasks firing "on the same tick" can still land a few ms apart. */
    private static final long DEDUPE_WINDOW_MILLIS = 100L;

    private final JavaPlugin plugin;
    private final Map<UUID, Map<String, Long>> lastClaimedMillis = new ConcurrentHashMap<>();

    public FamilySoundService(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean claimSound(Player player, String category) {
        if (!plugin.getConfig().getBoolean("sounds.combine-sounds", false)) {
            return true;
        }
        long now = System.currentTimeMillis();
        Map<String, Long> perPlayer = lastClaimedMillis.computeIfAbsent(player.getUniqueId(), id -> new ConcurrentHashMap<>());
        Long last = perPlayer.get(category);
        if (last != null && now - last < DEDUPE_WINDOW_MILLIS) {
            return false;
        }
        perPlayer.put(category, now);
        return true;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastClaimedMillis.remove(event.getPlayer().getUniqueId());
    }
}
