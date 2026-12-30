package dev.sacdj.scdcc;

import dev.sacdj.scdcc.menu.MenuManager;
import dev.sacdj.scdcc.util.ChatInputManager;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * SCDCC (Combat Disable/Cooldown Core) - shared, entirely optional
 * infrastructure for the SCDI-family products (Combat Disabled Items,
 * Combat Disabled Effects, and eventually Combat Cooldown Items). No
 * combat logic, no commands, no permissions of its own - just registers
 * {@link FamilyStatusApi}, {@link FamilyTeamApi}, {@link
 * FamilyOneShotApi}, and {@link FamilyTimerDisplayApi} via {@link
 * org.bukkit.plugin.ServicesManager} for any installed product to look
 * up. A server running only one SCDI-family product has no reason to
 * install this at all - every product works completely standalone
 * without it.
 */
public final class ScdccPlugin extends JavaPlugin {

    private FamilyStatusService statusService;
    private FamilyTeamService teamService;
    private FamilyOneShotService oneShotService;
    private FamilyTimerDisplayService timerDisplayService;
    private FamilyBelowNameService belowNameService;
    private FamilyDummyService dummyService;
    private FamilySoundService soundService;
    private FamilyOverrideService overrideService;
    private MenuManager menuManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        statusService = new FamilyStatusService(this);
        teamService = new FamilyTeamService(this);
        oneShotService = new FamilyOneShotService(this);
        timerDisplayService = new FamilyTimerDisplayService(this);
        belowNameService = new FamilyBelowNameService(this);
        dummyService = new FamilyDummyService(this);
        soundService = new FamilySoundService(this);
        overrideService = new FamilyOverrideService(this);
        menuManager = new MenuManager(this);
        ChatInputManager chatInput = new ChatInputManager(this);

        getServer().getPluginManager().registerEvents(statusService, this);
        getServer().getPluginManager().registerEvents(timerDisplayService, this);
        getServer().getPluginManager().registerEvents(belowNameService, this);
        getServer().getPluginManager().registerEvents(soundService, this);
        getServer().getServicesManager().register(FamilyStatusApi.class, statusService, this, ServicePriority.Normal);
        getServer().getServicesManager().register(FamilyTeamApi.class, teamService, this, ServicePriority.Normal);
        getServer().getServicesManager().register(FamilyOneShotApi.class, oneShotService, this, ServicePriority.Normal);
        getServer().getServicesManager().register(FamilyTimerDisplayApi.class, timerDisplayService, this, ServicePriority.Normal);
        getServer().getServicesManager().register(FamilyBelowNameApi.class, belowNameService, this, ServicePriority.Normal);
        getServer().getServicesManager().register(FamilyDummyApi.class, dummyService, this, ServicePriority.Normal);
        getServer().getServicesManager().register(FamilySoundApi.class, soundService, this, ServicePriority.Normal);
        getServer().getServicesManager().register(FamilyOverrideApi.class, overrideService, this, ServicePriority.Normal);

        statusService.start();
        teamService.start();
        oneShotService.start();
        timerDisplayService.start();
        belowNameService.start();
        dummyService.start();
        menuManager.start();
        ScdccCommand scdccCommand = new ScdccCommand(this, menuManager, chatInput, dummyService);
        getCommand("scdcc").setExecutor(scdccCommand);
        getCommand("dummy").setExecutor(scdccCommand);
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
        if (oneShotService != null) {
            oneShotService.stop();
        }
        if (timerDisplayService != null) {
            timerDisplayService.stop();
        }
        if (belowNameService != null) {
            belowNameService.stop();
        }
        if (dummyService != null) {
            dummyService.stop();
        }
        if (menuManager != null) {
            menuManager.stop();
        }
        getLogger().info("SCDCC (Combat Disable/Cooldown Core) disabled.");
    }
}
