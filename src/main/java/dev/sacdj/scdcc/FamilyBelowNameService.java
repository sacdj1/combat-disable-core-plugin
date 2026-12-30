package dev.sacdj.scdcc;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Owns exactly ONE below_name {@link Objective} for the whole server -
 * joins whatever fragments are currently registered for a player and
 * shows the combined text as THAT PLAYER's score via Paper's per-score
 * {@link NumberFormat#fixed}, instead of a real number. A player with no
 * registered fragments simply has no score in this objective at all, so
 * nothing shows below their name.
 */
public final class FamilyBelowNameService implements FamilyBelowNameApi, Listener {

    private final JavaPlugin plugin;
    private final Map<UUID, Map<String, Component>> fragments = new ConcurrentHashMap<>();
    private Objective objective;
    private BukkitTask task;

    public FamilyBelowNameService(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 0L, 20L);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
        }
        fragments.clear();
        releaseObjective();
    }

    @Override
    public void setBelowNameFragment(Player player, String sourceId, Component fragment) {
        fragments.computeIfAbsent(player.getUniqueId(), id -> new LinkedHashMap<>()).put(sourceId, fragment);
        refresh(player);
    }

    @Override
    public void clearBelowNameFragment(Player player, String sourceId) {
        UUID id = player.getUniqueId();
        Map<String, Component> playerFragments = fragments.get(id);
        if (playerFragments == null) {
            return;
        }
        playerFragments.remove(sourceId);
        if (playerFragments.isEmpty()) {
            fragments.remove(id);
            if (objective != null) {
                objective.getScore(player.getName()).resetScore();
            }
        } else {
            refresh(player);
        }
    }

    /** No product-specific cleanup call is guaranteed to fire before a
     * player fully disconnects - belt-and-suspenders, same as {@link
     * FamilyStatusService#onQuit}. */
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        fragments.remove(id);
        if (objective != null) {
            objective.getScore(event.getPlayer().getName()).resetScore();
        }
    }

    private void tick() {
        if (fragments.isEmpty()) {
            return;
        }
        for (UUID id : fragments.keySet()) {
            Player player = plugin.getServer().getPlayer(id);
            if (player != null) {
                refresh(player);
            }
        }
    }

    private void refresh(Player player) {
        Map<String, Component> playerFragments = fragments.get(player.getUniqueId());
        if (playerFragments == null || playerFragments.isEmpty()) {
            return;
        }
        ensureObjective();
        Component combined = joinFragments(playerFragments.values());
        Score score = objective.getScore(player.getName());
        score.setScore(0);
        score.numberFormat(NumberFormat.fixed(combined));
    }

    private Component joinFragments(Collection<Component> values) {
        Component separator = Component.text(plugin.getConfig().getString("display.fragment-separator", " "));
        Component combined = Component.empty();
        boolean first = true;
        for (Component fragment : values) {
            if (!first) {
                combined = combined.append(separator);
            }
            first = false;
            combined = combined.append(fragment);
        }
        return combined;
    }

    private void ensureObjective() {
        if (objective != null) {
            return;
        }
        var scoreboard = plugin.getServer().getScoreboardManager().getMainScoreboard();
        Objective existing = scoreboard.getObjective("scdcc_sec");
        objective = existing != null ? existing : scoreboard.registerNewObjective("scdcc_sec", "dummy", Component.text(""));
        objective.setDisplaySlot(DisplaySlot.BELOW_NAME);
    }

    private void releaseObjective() {
        if (objective == null) {
            return;
        }
        objective.unregister();
        objective = null;
    }
}
