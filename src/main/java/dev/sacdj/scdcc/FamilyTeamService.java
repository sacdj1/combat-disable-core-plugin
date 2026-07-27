package dev.sacdj.scdcc;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * In-memory team assignment (not persisted across restarts, same as each
 * product's own local team manager this replaces when installed) - shared
 * across every SCDI-family product that looks it up, so teaming up via one
 * product's command counts for all of them.
 */
public final class FamilyTeamService implements FamilyTeamApi {

    private final JavaPlugin plugin;
    private final Map<UUID, Integer> teamOf = new ConcurrentHashMap<>();
    private final Map<UUID, PendingRequest> pendingRequests = new ConcurrentHashMap<>();
    private final AtomicInteger nextTeamId = new AtomicInteger(1);
    private BukkitTask expiryTask;

    public FamilyTeamService(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        expiryTask = plugin.getServer().getScheduler().runTaskTimer(plugin, this::expireStale, 20L, 20L);
    }

    public void stop() {
        if (expiryTask != null) {
            expiryTask.cancel();
        }
    }

    @Override
    public int teamOf(Player player) {
        return teamOf.getOrDefault(player.getUniqueId(), 0);
    }

    @Override
    public boolean sameTeam(Player a, Player b) {
        int teamA = teamOf(a);
        int teamB = teamOf(b);
        return teamA != 0 && teamA == teamB;
    }

    @Override
    public String request(Player requester, Player target) {
        if (requester.getUniqueId().equals(target.getUniqueId())) {
            return "You can't team up with yourself.";
        }
        pendingRequests.put(target.getUniqueId(), new PendingRequest(requester.getUniqueId(), System.currentTimeMillis()));
        return null;
    }

    @Override
    public String confirm(Player target) {
        PendingRequest request = pendingRequests.remove(target.getUniqueId());
        if (request == null) {
            return "You don't have a pending team request.";
        }
        Player requester = Bukkit.getPlayer(request.requesterId());
        if (requester == null || !requester.isOnline()) {
            return "That player isn't online anymore.";
        }
        int requesterTeam = teamOf(requester);
        if (requesterTeam == 0) {
            requesterTeam = nextTeamId.getAndIncrement();
            teamOf.put(requester.getUniqueId(), requesterTeam);
        }
        teamOf.put(target.getUniqueId(), requesterTeam);
        return null;
    }

    @Override
    public void reset(Player player) {
        teamOf.remove(player.getUniqueId());
    }

    private void expireStale() {
        long timeoutMs = plugin.getConfig().getLong("teams.request-timeout-seconds", 30) * 1000;
        long now = System.currentTimeMillis();
        pendingRequests.entrySet().removeIf(entry -> now - entry.getValue().sentAtMillis() > timeoutMs);
    }

    private record PendingRequest(UUID requesterId, long sentAtMillis) {
    }
}
