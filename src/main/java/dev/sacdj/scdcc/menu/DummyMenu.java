package dev.sacdj.scdcc.menu;

import dev.sacdj.scdcc.util.ChatInputManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.java.JavaPlugin;

/** dummy.* - shared across every installed SCDI-family product. Per-product
 * dummy.allow-player-spawn/tagging/proximity-tagging stay in each
 * product's own config (need that product's own permission checks), not
 * here. */
public final class DummyMenu implements MenuScreen {

    private final JavaPlugin plugin;
    private final ChatInputManager chatInput;

    public DummyMenu(JavaPlugin plugin, ChatInputManager chatInput) {
        this.plugin = plugin;
        this.chatInput = chatInput;
    }

    @Override
    public Inventory build(Player player) {
        ScdccMenuHolder holder = new ScdccMenuHolder(this);
        Inventory inv = Bukkit.createInventory(holder, 54, "Dummy Settings");
        for (int i = 0; i < 54; i++) {
            inv.setItem(i, MenuItems.filler());
        }
        inv.setItem(0, MenuItems.nav(Material.ARROW, "<- Back"));
        var cfg = plugin.getConfig();
        int slot = 9;
        inv.setItem(slot++, MenuItems.editable(Material.CLOCK, "Spawn cooldown (s)", String.valueOf(cfg.getLong("dummy.spawn-cooldown-seconds"))));
        inv.setItem(slot++, MenuItems.editable(Material.PLAYER_HEAD, "Max per player", String.valueOf(cfg.getLong("dummy.max-per-player"))));
        inv.setItem(slot++, MenuItems.editable(Material.CHEST, "Max total", String.valueOf(cfg.getLong("dummy.max-total"))));
        inv.setItem(slot++, MenuItems.editable(Material.GOLDEN_APPLE, "Max health (buffer)", String.valueOf(cfg.getDouble("dummy.max-health"))));
        inv.setItem(slot++, MenuItems.editable(Material.DIAMOND_SWORD, "One-shot damage", String.valueOf(cfg.getDouble("dummy.one-shot-damage"))));
        inv.setItem(slot++, MenuItems.toggle("Invincible by default", cfg.getBoolean("dummy.invincible-default")));
        inv.setItem(slot++, MenuItems.toggle("Immobile", cfg.getBoolean("dummy.immobile")));
        inv.setItem(slot++, MenuItems.toggle("Pinned by default", cfg.getBoolean("dummy.pinned-default"),
                "Snaps back to spawn location instead of being knocked around."));
        inv.setItem(slot++, MenuItems.toggle("No gravity", cfg.getBoolean("dummy.no-gravity")));
        inv.setItem(slot++, MenuItems.toggle("Look at player", cfg.getBoolean("dummy.look-at-player")));
        inv.setItem(slot++, MenuItems.editable(Material.SPYGLASS, "Look range", String.valueOf(cfg.getDouble("dummy.look-range"))));
        inv.setItem(slot++, MenuItems.toggle("Regen enabled", cfg.getBoolean("dummy.regen-enabled")));
        inv.setItem(slot++, MenuItems.editable(Material.CLOCK, "Regen delay (s)", String.valueOf(cfg.getLong("dummy.regen-delay-seconds"))));
        inv.setItem(slot++, MenuItems.editable(Material.GOLDEN_CARROT, "Regen amount", String.valueOf(cfg.getDouble("dummy.regen-amount"))));
        inv.setItem(slot++, MenuItems.editable(Material.CLOCK, "Regen interval (ticks)", String.valueOf(cfg.getLong("dummy.regen-interval-ticks"))));
        inv.setItem(slot++, MenuItems.toggle("Show health", cfg.getBoolean("dummy.show-health")));
        inv.setItem(slot++, MenuItems.toggle("Damage numbers", cfg.getBoolean("dummy.damage-numbers")));
        inv.setItem(slot++, MenuItems.toggle("Announce one-shot", cfg.getBoolean("dummy.announce-one-shot")));
        inv.setItem(slot++, MenuItems.toggle("Announce time-to-kill", cfg.getBoolean("dummy.announce-time-to-kill")));
        inv.setItem(slot++, MenuItems.toggle("Pickup items", cfg.getBoolean("dummy.pickup-items")));
        inv.setItem(slot++, MenuItems.editable(Material.SPYGLASS, "Announce range",
                String.valueOf(cfg.getDouble("dummy.announce-range")), "0 or negative = server-wide broadcast."));
        inv.setItem(slot++, MenuItems.toggle("Announce cheated death", cfg.getBoolean("dummy.announce-cheated-death")));
        inv.setItem(slot++, MenuItems.toggle("Extinguish in combat", cfg.getBoolean("dummy.extinguish-in-combat")));
        inv.setItem(slot++, MenuItems.toggle("Extinguish on cheat death", cfg.getBoolean("dummy.extinguish-on-cheat-death")));
        inv.setItem(slot++, MenuItems.toggle("Cheat-death invulnerability", cfg.getBoolean("dummy.cheat-death-invulnerability")));
        inv.setItem(slot++, MenuItems.editable(Material.CLOCK, "Cheat-death invuln. (ticks)", String.valueOf(cfg.getLong("dummy.cheat-death-invulnerability-ticks"))));
        inv.setItem(slot++, MenuItems.toggle("Cheat-death totem sound", cfg.getBoolean("dummy.cheat-death-sound-totem")));
        inv.setItem(slot++, MenuItems.toggle("Cheat-death allay sound", cfg.getBoolean("dummy.cheat-death-sound-allay")));
        inv.setItem(slot++, MenuItems.editable(Material.BLAZE_POWDER, "Cheat-death particle", cfg.getString("dummy.cheat-death-particle")));
        inv.setItem(slot++, MenuItems.editable(Material.CLOCK, "DPS window (ticks)", String.valueOf(cfg.getLong("dummy.dps-window-ticks"))));
        return inv;
    }

    @Override
    public void onClick(Player player, int slot, MenuManager manager) {
        switch (slot) {
            case 0 -> manager.open(player, new MainMenu(plugin, chatInput));
            case 9 -> editLong(player, manager, "dummy.spawn-cooldown-seconds", "spawn cooldown (seconds)");
            case 10 -> editLong(player, manager, "dummy.max-per-player", "max per player");
            case 11 -> editLong(player, manager, "dummy.max-total", "max total");
            case 12 -> editDouble(player, manager, "dummy.max-health", "max health");
            case 13 -> editDouble(player, manager, "dummy.one-shot-damage", "one-shot damage");
            case 14 -> toggleAndRefresh(player, manager, "dummy.invincible-default");
            case 15 -> toggleAndRefresh(player, manager, "dummy.immobile");
            case 16 -> toggleAndRefresh(player, manager, "dummy.pinned-default");
            case 17 -> toggleAndRefresh(player, manager, "dummy.no-gravity");
            case 18 -> toggleAndRefresh(player, manager, "dummy.look-at-player");
            case 19 -> editDouble(player, manager, "dummy.look-range", "look range");
            case 20 -> toggleAndRefresh(player, manager, "dummy.regen-enabled");
            case 21 -> editLong(player, manager, "dummy.regen-delay-seconds", "regen delay (seconds)");
            case 22 -> editDouble(player, manager, "dummy.regen-amount", "regen amount");
            case 23 -> editLong(player, manager, "dummy.regen-interval-ticks", "regen interval (ticks)");
            case 24 -> toggleAndRefresh(player, manager, "dummy.show-health");
            case 25 -> toggleAndRefresh(player, manager, "dummy.damage-numbers");
            case 26 -> toggleAndRefresh(player, manager, "dummy.announce-one-shot");
            case 27 -> toggleAndRefresh(player, manager, "dummy.announce-time-to-kill");
            case 28 -> toggleAndRefresh(player, manager, "dummy.pickup-items");
            case 29 -> editDouble(player, manager, "dummy.announce-range", "announce range");
            case 30 -> toggleAndRefresh(player, manager, "dummy.announce-cheated-death");
            case 31 -> toggleAndRefresh(player, manager, "dummy.extinguish-in-combat");
            case 32 -> toggleAndRefresh(player, manager, "dummy.extinguish-on-cheat-death");
            case 33 -> toggleAndRefresh(player, manager, "dummy.cheat-death-invulnerability");
            case 34 -> editLong(player, manager, "dummy.cheat-death-invulnerability-ticks", "cheat-death invulnerability (ticks)");
            case 35 -> toggleAndRefresh(player, manager, "dummy.cheat-death-sound-totem");
            case 36 -> toggleAndRefresh(player, manager, "dummy.cheat-death-sound-allay");
            case 37 -> editString(player, manager, "dummy.cheat-death-particle", "cheat-death particle id (e.g. minecraft:electric_spark)");
            case 38 -> editLong(player, manager, "dummy.dps-window-ticks", "DPS window (ticks)");
            default -> {
            }
        }
    }

    private void toggleAndRefresh(Player player, MenuManager manager, String path) {
        plugin.getConfig().set(path, !plugin.getConfig().getBoolean(path));
        plugin.saveConfig();
        manager.open(player, new DummyMenu(plugin, chatInput));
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
            manager.open(player, new DummyMenu(plugin, chatInput));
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
            manager.open(player, new DummyMenu(plugin, chatInput));
        });
    }

    private void editString(Player player, MenuManager manager, String path, String label) {
        player.closeInventory();
        player.sendMessage(ChatColor.YELLOW + "Type the new " + label + ":");
        chatInput.awaitInput(player, input -> {
            plugin.getConfig().set(path, input.trim());
            plugin.saveConfig();
            player.sendMessage(ChatColor.GREEN + "Updated.");
            manager.open(player, new DummyMenu(plugin, chatInput));
        });
    }
}
