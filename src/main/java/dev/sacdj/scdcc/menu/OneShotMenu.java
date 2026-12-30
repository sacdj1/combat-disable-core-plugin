package dev.sacdj.scdcc.menu;

import dev.sacdj.scdcc.util.ChatInputManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.java.JavaPlugin;

/** one-shot.* - shared across every installed SCDI-family product, so a
 * hit via one product and the kill via another still count as the same
 * fresh encounter. */
public final class OneShotMenu implements MenuScreen {

    private final JavaPlugin plugin;
    private final ChatInputManager chatInput;

    public OneShotMenu(JavaPlugin plugin, ChatInputManager chatInput) {
        this.plugin = plugin;
        this.chatInput = chatInput;
    }

    @Override
    public Inventory build(Player player) {
        ScdccMenuHolder holder = new ScdccMenuHolder(this);
        Inventory inv = Bukkit.createInventory(holder, 27, "One-Shot");
        for (int i = 0; i < 27; i++) {
            inv.setItem(i, MenuItems.filler());
        }
        inv.setItem(0, MenuItems.nav(Material.ARROW, "<- Back"));
        var cfg = plugin.getConfig();
        inv.setItem(9, MenuItems.toggle("Announce", cfg.getBoolean("one-shot.announce"),
                "Broadcasts \"NAME was ONE-SHOT!\" server-wide."));
        inv.setItem(10, MenuItems.toggle("Ignore tag", cfg.getBoolean("one-shot.ignore-tag"),
                "On: any hit stays eligible, not just a fresh", "untagged encounter's first hit."));
        inv.setItem(11, MenuItems.toggle("Cooldown enabled", cfg.getBoolean("one-shot.cooldown-enabled")));
        inv.setItem(12, MenuItems.editable(Material.CLOCK, "Cooldown (s)", String.valueOf(cfg.getLong("one-shot.cooldown-seconds"))));
        inv.setItem(13, MenuItems.editable(Material.NOTE_BLOCK, "Sound",
                cfg.getString("one-shot.sound", ""), "Empty = no sound - opt-in, not on by default."));
        inv.setItem(14, MenuItems.editable(Material.CLOCK, "Sound pitch", String.valueOf(cfg.getDouble("one-shot.sound-pitch"))));
        inv.setItem(15, MenuItems.editable(Material.CLOCK, "Sound volume", String.valueOf(cfg.getDouble("one-shot.sound-volume"))));
        inv.setItem(16, MenuItems.toggle("Sound global", cfg.getBoolean("one-shot.sound-global"),
                "Off: only players near the death location hear it.", "On: every online player hears it."));
        inv.setItem(17, MenuItems.editable(Material.OAK_SIGN, "Message",
                cfg.getString("one-shot.message", "").isBlank() ? "(default) ⚔ <player> was ONE-SHOT!" : cfg.getString("one-shot.message"),
                "{player} = victim's name, {attacker} = attacker's name,",
                "& = color codes. Type a single space to clear back to",
                "the default line."));
        return inv;
    }

    @Override
    public void onClick(Player player, int slot, MenuManager manager) {
        switch (slot) {
            case 0 -> manager.open(player, new MainMenu(plugin, chatInput));
            case 9 -> toggleAndRefresh(player, manager, "one-shot.announce");
            case 10 -> toggleAndRefresh(player, manager, "one-shot.ignore-tag");
            case 11 -> toggleAndRefresh(player, manager, "one-shot.cooldown-enabled");
            case 12 -> editLong(player, manager, "one-shot.cooldown-seconds", "cooldown (seconds)");
            case 13 -> editString(player, manager, "one-shot.sound", "sound id (e.g. entity.wither.spawn), or blank for none");
            case 14 -> editDouble(player, manager, "one-shot.sound-pitch", "sound pitch");
            case 15 -> editDouble(player, manager, "one-shot.sound-volume", "sound volume");
            case 16 -> toggleAndRefresh(player, manager, "one-shot.sound-global");
            case 17 -> editString(player, manager, "one-shot.message", "message ({player}/{attacker} placeholders, & color codes, space to clear)");
            default -> {
            }
        }
    }

    private void toggleAndRefresh(Player player, MenuManager manager, String path) {
        plugin.getConfig().set(path, !plugin.getConfig().getBoolean(path));
        plugin.saveConfig();
        manager.open(player, new OneShotMenu(plugin, chatInput));
    }

    private void editLong(Player player, MenuManager manager, String path, String label) {
        player.closeInventory();
        player.sendMessage(ChatColor.YELLOW + "Type the new " + label + ":");
        chatInput.awaitInput(player, input -> {
            try {
                plugin.getConfig().set(path, Long.parseLong(input.trim()));
                plugin.saveConfig();
                player.sendMessage(ChatColor.GREEN + "Updated.");
            } catch (NumberFormatException e) {
                player.sendMessage(ChatColor.RED + "Not a number - unchanged.");
            }
            manager.open(player, new OneShotMenu(plugin, chatInput));
        });
    }

    private void editDouble(Player player, MenuManager manager, String path, String label) {
        player.closeInventory();
        player.sendMessage(ChatColor.YELLOW + "Type the new " + label + ":");
        chatInput.awaitInput(player, input -> {
            try {
                plugin.getConfig().set(path, Double.parseDouble(input.trim()));
                plugin.saveConfig();
                player.sendMessage(ChatColor.GREEN + "Updated.");
            } catch (NumberFormatException e) {
                player.sendMessage(ChatColor.RED + "Not a number - unchanged.");
            }
            manager.open(player, new OneShotMenu(plugin, chatInput));
        });
    }

    private void editString(Player player, MenuManager manager, String path, String label) {
        player.closeInventory();
        player.sendMessage(ChatColor.YELLOW + "Type the new " + label + ":");
        chatInput.awaitInput(player, input -> {
            plugin.getConfig().set(path, input.trim());
            plugin.saveConfig();
            player.sendMessage(ChatColor.GREEN + "Updated.");
            manager.open(player, new OneShotMenu(plugin, chatInput));
        });
    }
}
