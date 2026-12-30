package dev.sacdj.scdcc;

import dev.sacdj.scdcc.menu.MainMenu;
import dev.sacdj.scdcc.menu.MenuManager;
import dev.sacdj.scdcc.util.ChatInputManager;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;

import java.util.Arrays;

/** SCDCC has no combat logic of its own - everything it provides is
 * consumed transparently by whichever SCDI-family products are installed -
 * but its own shared settings (dummy.*, one-shot.*, display.*, sounds.*,
 * teams.*) are configurable in-game here, same GUI pattern as SCDI/SCDE/
 * SCCI. */
public final class ScdccCommand implements CommandExecutor {

    private final ScdccPlugin plugin;
    private final MenuManager menuManager;
    private final ChatInputManager chatInput;
    private final FamilyDummyApi dummies;

    public ScdccCommand(ScdccPlugin plugin, MenuManager menuManager, ChatInputManager chatInput, FamilyDummyApi dummies) {
        this.plugin = plugin;
        this.menuManager = menuManager;
        this.chatInput = chatInput;
        this.dummies = dummies;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("scdcc.admin")) {
            sender.sendMessage(ChatColor.RED + "You don't have permission to do that.");
            return true;
        }
        if (command.getName().equalsIgnoreCase("dummy")) {
            handleDummy(sender, args, "/dummy");
            return true;
        }
        if (args.length > 0 && args[0].equalsIgnoreCase("dummy")) {
            handleDummy(sender, Arrays.copyOfRange(args, 1, args.length), "/scdcc dummy");
            return true;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("menu")) {
            if (sender instanceof Player player) {
                menuManager.open(player, new MainMenu(plugin, chatInput));
            } else {
                sender.sendMessage(ChatColor.RED + "Only players can open the menu.");
            }
            return true;
        }
        if (args[0].equalsIgnoreCase("reload")) {
            plugin.reloadConfig();
            sender.sendMessage(ChatColor.GREEN + "Reloaded config.yml.");
            return true;
        }
        if (!args[0].equalsIgnoreCase("status")) {
            sender.sendMessage(ChatColor.GRAY + "/scdcc <menu|status|reload|dummy>");
            return true;
        }
        sender.sendMessage(ChatColor.GOLD + "SCDCC (Combat Disable/Cooldown Core) v" + plugin.getDescription().getVersion());
        sender.sendMessage(ChatColor.GRAY + "Providing: combined actionbar/title, combined floating timer, "
                + "unified teams, unified one-shot tracking, shared test dummies.");
        sender.sendMessage(ChatColor.GRAY + "Installed SCDI-family products use these automatically when present - "
                + "run /scdcc menu to configure teams.*/one-shot.*/dummy.*/display.*/sounds.* in-game.");
        return true;
    }

    private void handleDummy(CommandSender sender, String[] args, String usagePrefix) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can manage dummies.");
            return;
        }
        if (args.length == 0) {
            sender.sendMessage(ChatColor.GRAY + usagePrefix + " <spawn|remove|removeall|invincible|mortal>");
            return;
        }
        switch (args[0].toLowerCase()) {
            case "spawn" -> {
                String error = dummies.spawn(player);
                if (error != null) {
                    sender.sendMessage(ChatColor.RED + error);
                } else {
                    sender.sendMessage(ChatColor.GREEN + "Dummy spawned.");
                }
            }
            case "remove" -> {
                Mannequin nearest = nearestDummy(player);
                if (nearest == null) {
                    sender.sendMessage(ChatColor.RED + "No dummy nearby.");
                    return;
                }
                dummies.remove(nearest);
                sender.sendMessage(ChatColor.GREEN + "Dummy removed.");
            }
            case "removeall" -> {
                int count = dummies.removeAll();
                sender.sendMessage(ChatColor.GREEN + "Removed " + count + " dummies.");
            }
            case "invincible" -> {
                Mannequin nearest = nearestDummy(player);
                if (nearest == null) {
                    sender.sendMessage(ChatColor.RED + "No dummy nearby.");
                    return;
                }
                dummies.setInvincible(nearest, true);
                sender.sendMessage(ChatColor.GREEN + "Dummy made invincible.");
            }
            case "mortal" -> {
                Mannequin nearest = nearestDummy(player);
                if (nearest == null) {
                    sender.sendMessage(ChatColor.RED + "No dummy nearby.");
                    return;
                }
                dummies.setInvincible(nearest, false);
                sender.sendMessage(ChatColor.GREEN + "Dummy made mortal.");
            }
            default -> sender.sendMessage(ChatColor.RED + "Unknown dummy subcommand.");
        }
    }

    private Mannequin nearestDummy(Player player) {
        Mannequin nearest = null;
        double nearestDistSq = 16 * 16;
        for (Entity entity : player.getNearbyEntities(16, 16, 16)) {
            if (entity instanceof Mannequin mannequin && dummies.isDummy(mannequin)) {
                double distSq = mannequin.getLocation().distanceSquared(player.getLocation());
                if (distSq < nearestDistSq) {
                    nearestDistSq = distSq;
                    nearest = mannequin;
                }
            }
        }
        return nearest;
    }
}
