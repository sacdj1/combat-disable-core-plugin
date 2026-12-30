package dev.sacdj.scdcc.menu;

import dev.sacdj.scdcc.util.ChatInputManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.java.JavaPlugin;

/** display.* - the shared frame around every installed product's own
 * actionbar fragment/floating timer: the combined title, the separator
 * between fragments, and the floating timer's teleport smoothing. Each
 * product's own icon/color/wording for ITS OWN fragment stays in that
 * product's own config, not here. */
public final class DisplayMenu implements MenuScreen {

    private final JavaPlugin plugin;
    private final ChatInputManager chatInput;

    public DisplayMenu(JavaPlugin plugin, ChatInputManager chatInput) {
        this.plugin = plugin;
        this.chatInput = chatInput;
    }

    @Override
    public Inventory build(Player player) {
        ScdccMenuHolder holder = new ScdccMenuHolder(this);
        Inventory inv = Bukkit.createInventory(holder, 27, "Combined Display");
        for (int i = 0; i < 27; i++) {
            inv.setItem(i, MenuItems.filler());
        }
        inv.setItem(0, MenuItems.nav(Material.ARROW, "<- Back"));
        var cfg = plugin.getConfig();
        inv.setItem(9, MenuItems.editable(Material.NAME_TAG, "Fragment separator",
                cfg.getString("display.fragment-separator", " "), "The gap between two products' fragments, e.g.", "\"⚔ 8s  ✦ 3s\". Try \" | \" to separate more visibly."));
        inv.setItem(10, MenuItems.editable(Material.OAK_SIGN, "Title main text",
                cfg.getString("display.title-main-text", "⚠ In Combat!")));
        inv.setItem(11, MenuItems.editable(Material.NAME_TAG, "Title main color",
                cfg.getString("display.title-main-color", "red"), "A ⚠ in the text always renders yellow regardless of this."));
        inv.setItem(12, MenuItems.editable(Material.CLOCK, "Title fade-in (ms)", String.valueOf(cfg.getLong("display.title-fade-in-ms"))));
        inv.setItem(13, MenuItems.editable(Material.CLOCK, "Title stay (ms)", String.valueOf(cfg.getLong("display.title-stay-ms"))));
        inv.setItem(14, MenuItems.editable(Material.CLOCK, "Title fade-out (ms)", String.valueOf(cfg.getLong("display.title-fade-out-ms"))));
        inv.setItem(15, MenuItems.editable(Material.CLOCK, "Timer teleport duration (ticks)",
                String.valueOf(cfg.getLong("display.timer-teleport-duration-ticks")), "Ticks the shared floating timer glides over on each", "reposition instead of snapping instantly. 0 disables."));
        inv.setItem(16, MenuItems.toggle("Title on release", cfg.getBoolean("display.title-on-release", false),
                "Off by default - shows one combined title (naming every", "product involved) the moment a player is fully out of",
                "combat, same idea as the tag title above."));
        inv.setItem(17, MenuItems.editable(Material.OAK_SIGN, "Title release text",
                cfg.getString("display.title-release-text", "✔ Safe!")));
        inv.setItem(18, MenuItems.editable(Material.NAME_TAG, "Title release color",
                cfg.getString("display.title-release-color", "green")));
        return inv;
    }

    @Override
    public void onClick(Player player, int slot, MenuManager manager) {
        switch (slot) {
            case 0 -> manager.open(player, new MainMenu(plugin, chatInput));
            case 9 -> editString(player, manager, "display.fragment-separator", "fragment separator");
            case 10 -> editString(player, manager, "display.title-main-text", "title main text");
            case 11 -> editString(player, manager, "display.title-main-color", "title main color (e.g. red, gold, aqua)");
            case 12 -> editLong(player, manager, "display.title-fade-in-ms", "title fade-in (ms)");
            case 13 -> editLong(player, manager, "display.title-stay-ms", "title stay (ms)");
            case 14 -> editLong(player, manager, "display.title-fade-out-ms", "title fade-out (ms)");
            case 15 -> editLong(player, manager, "display.timer-teleport-duration-ticks", "timer teleport duration (ticks)");
            case 16 -> {
                plugin.getConfig().set("display.title-on-release", !plugin.getConfig().getBoolean("display.title-on-release", false));
                plugin.saveConfig();
                manager.open(player, new DisplayMenu(plugin, chatInput));
            }
            case 17 -> editString(player, manager, "display.title-release-text", "title release text");
            case 18 -> editString(player, manager, "display.title-release-color", "title release color (e.g. green, aqua)");
            default -> {
            }
        }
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
            manager.open(player, new DisplayMenu(plugin, chatInput));
        });
    }

    private void editString(Player player, MenuManager manager, String path, String label) {
        player.closeInventory();
        player.sendMessage(ChatColor.YELLOW + "Type the new " + label + ":");
        chatInput.awaitInput(player, input -> {
            plugin.getConfig().set(path, input.trim());
            plugin.saveConfig();
            player.sendMessage(ChatColor.GREEN + "Updated.");
            manager.open(player, new DisplayMenu(plugin, chatInput));
        });
    }
}
