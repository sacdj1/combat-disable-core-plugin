package dev.sacdj.scdcc;

import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * SCDCC (Combat Disable/Cooldown Core) - shared, entirely optional
 * infrastructure for the SCDI-family products (Combat Disabled Items,
 * Combat Disabled Effects, and eventually Combat Cooldown Items). No
 * combat logic, no commands, no permissions of its own - just registers
 * {@link FamilyStatusApi} and {@link FamilyTeamApi} via {@link
 * org.bukkit.plugin.ServicesManager} for any installed product to look up.
 * A server running only one SCDI-family product has no reason to install
 * this at all - every product works completely standalone without it.
 */
public final class ScdccPlugin extends JavaPlugin {

    private FamilyStatusService statusService;
    private FamilyTeamService teamService;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        statusService = new FamilyStatusService(this);
        teamService = new FamilyTeamService(this);

        getServer().getPluginManager().registerEvents(statusService, this);
        getServer().getServicesManager().register(FamilyStatusApi.class, statusService, this, ServicePriority.Normal);
        getServer().getServicesManager().register(FamilyTeamApi.class, teamService, this, ServicePriority.Normal);

        statusService.start();
        teamService.start();
        getLogger().info("SCDCC (Combat Disable/Cooldown Core) enabled.");
    }

    @Override
    public void onDisable() {
        getServer().getServicesManager().unregisterAll(this);
        if (statusService != null) {
            statusService.stop();
        }
        if (teamService != null) {
            teamService.stop();
        }
        getLogger().info("SCDCC (Combat Disable/Cooldown Core) disabled.");
    }
}
