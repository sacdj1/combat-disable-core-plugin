package dev.sacdj.scdcc;

import net.kyori.adventure.text.Component;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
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
 * Owns exactly one real {@link TextDisplay} per player with at least one
 * registered fragment - joins them into one line every pass and
 * teleports it to follow the player, same 4-tick cadence and visual
 * treatment SCDI's own (now-delegating) floating timer used standalone.
 */
public final class FamilyTimerDisplayService implements FamilyTimerDisplayApi, Listener {

    private final JavaPlugin plugin;
    private final Map<UUID, Map<String, Component>> fragments = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> displays = new ConcurrentHashMap<>();
    private BukkitTask task;

    public FamilyTimerDisplayService(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 0L, 4L);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
        }
        for (UUID displayId : displays.values()) {
            Entity entity = plugin.getServer().getEntity(displayId);
            if (entity != null) {
                entity.remove();
            }
        }
        displays.clear();
        fragments.clear();
    }

    @Override
    public void setTimerFragment(Player player, String sourceId, Component fragment) {
        fragments.computeIfAbsent(player.getUniqueId(), id -> new LinkedHashMap<>()).put(sourceId, fragment);
    }

    @Override
    public void clearTimerFragment(Player player, String sourceId) {
        UUID id = player.getUniqueId();
        Map<String, Component> playerFragments = fragments.get(id);
        if (playerFragments == null) {
            return;
        }
        playerFragments.remove(sourceId);
        if (playerFragments.isEmpty()) {
            fragments.remove(id);
            removeDisplay(id);
        }
    }

    /** No product-specific cleanup call is guaranteed to fire before a
     * player fully disconnects - belt-and-suspenders, same as {@link
     * FamilyStatusService#onQuit}. */
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        fragments.remove(id);
        removeDisplay(id);
    }

    private void removeDisplay(UUID id) {
        UUID displayId = displays.remove(id);
        if (displayId != null) {
            Entity entity = plugin.getServer().getEntity(displayId);
            if (entity != null) {
                entity.remove();
            }
        }
    }

    private void tick() {
        if (fragments.isEmpty()) {
            return;
        }
        for (Map.Entry<UUID, Map<String, Component>> entry : fragments.entrySet()) {
            if (entry.getValue().isEmpty()) {
                continue;
            }
            Player player = plugin.getServer().getPlayer(entry.getKey());
            if (player == null) {
                removeDisplay(entry.getKey());
                continue;
            }
            // a floating TextDisplay is a real in-world entity, entirely
            // independent of the player's own visibility - it would keep
            // rendering right above them regardless of Invisibility,
            // silently giving away their exact location.
            if (player.hasPotionEffect(org.bukkit.potion.PotionEffectType.INVISIBILITY)) {
                removeDisplay(entry.getKey());
                continue;
            }
            Component separator = Component.text(plugin.getConfig().getString("display.fragment-separator", " "));
            Component combined = Component.empty();
            boolean first = true;
            for (Component fragment : entry.getValue().values()) {
                if (!first) {
                    combined = combined.append(separator);
                }
                first = false;
                combined = combined.append(fragment);
            }
            TextDisplay display = displayFor(entry.getKey());
            if (display == null) {
                display = spawn(player);
                displays.put(entry.getKey(), display.getUniqueId());
            }
            display.setTeleportDuration(teleportDurationTicks());
            display.text(combined);
            display.teleport(player.getLocation().add(0, 2.6, 0));
        }
    }

    private int teleportDurationTicks() {
        return Math.max(0, plugin.getConfig().getInt("display.timer-teleport-duration-ticks", 3));
    }

    private TextDisplay displayFor(UUID playerId) {
        UUID displayId = displays.get(playerId);
        if (displayId == null) {
            return null;
        }
        Entity entity = plugin.getServer().getEntity(displayId);
        return entity instanceof TextDisplay display ? display : null;
    }

    private TextDisplay spawn(Player player) {
        Location loc = player.getLocation().add(0, 2.6, 0);
        return player.getWorld().spawn(loc, TextDisplay.class, td -> {
            td.setBillboard(Display.Billboard.CENTER);
            td.setAlignment(TextDisplay.TextAlignment.CENTER);
            td.setSeeThrough(false);
            td.setDefaultBackground(false);
            td.setBackgroundColor(Color.fromARGB(64, 0, 0, 0));
            td.setInterpolationDuration(4);
            td.setInterpolationDelay(0);
        });
    }
}
