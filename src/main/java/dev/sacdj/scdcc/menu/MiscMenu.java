package dev.sacdj.scdcc.menu;

import dev.sacdj.scdcc.util.ChatInputManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.java.JavaPlugin;

/** sounds.combine-sounds and teams.request-timeout-seconds - small,
 * standalone settings that don't warrant their own screen each. */
public final class MiscMenu implements MenuScreen {

    private final JavaPlugin plugin;
    private final ChatInputManager chatInput;

    public MiscMenu(JavaPlugin plugin, ChatInputManager chatInput) {
        this.plugin = plugin;
        this.chatInput = chatInput;
    }

    @Override
    public Inventory build(Player player) {
        ScdccMenuHolder holder = new ScdccMenuHolder(this);
        Inventory inv = Bukkit.createInventory(holder, 27, "Misc");
        for (int i = 0; i < 27; i++) {
            inv.setItem(i, MenuItems.filler());
        }
        inv.setItem(0, MenuItems.nav(Material.ARROW, "<- Back"));
        var cfg = plugin.getConfig();
        inv.setItem(9, MenuItems.toggle("Combine sounds", cfg.getBoolean("sounds.combine-sounds"),
                "Off: every product plays its own combat/retag/safe sound",
                "independently - two products tagging the same player at",
                "once stacks both sounds. On: only the first to trigger a",
                "given sound wins the claim, the rest stay silent."));
        inv.setItem(10, MenuItems.editable(Material.WHITE_BANNER, "Team request timeout (s)",
                String.valueOf(cfg.getLong("teams.request-timeout-seconds"))));
        inv.setItem(11, MenuItems.toggle("Combine tag flash label", cfg.getBoolean("display.combine-tag-flash-label"),
                "Off: every product's own \"Tagged!\"/symbol flash label",
                "shows in the combined actionbar - two or three products",
                "tagging the same player at once repeats it back to back.",
                "On: only the first product to tag them shows the label,",
                "the rest still show their own icon+countdown."));
        return inv;
    }

    @Override
    public void onClick(Player player, int slot, MenuManager manager) {
        switch (slot) {
            case 0 -> manager.open(player, new MainMenu(plugin, chatInput));
            case 9 -> {
                plugin.getConfig().set("sounds.combine-sounds", !plugin.getConfig().getBoolean("sounds.combine-sounds"));
                plugin.saveConfig();
                manager.open(player, new MiscMenu(plugin, chatInput));
            }
            case 10 -> {
                player.closeInventory();
                player.sendMessage(ChatColor.YELLOW + "Type the new team request timeout (seconds):");
                chatInput.awaitInput(player, input -> {
                    try {
                        plugin.getConfig().set("teams.request-timeout-seconds", Long.parseLong(input.trim()));
                        plugin.saveConfig();
                        player.sendMessage(ChatColor.GREEN + "Updated.");
                    } catch (NumberFormatException e) {
                        player.sendMessage(ChatColor.RED + "Not a number - unchanged.");
                    }
                    manager.open(player, new MiscMenu(plugin, chatInput));
                });
            }
            case 11 -> {
                plugin.getConfig().set("display.combine-tag-flash-label",
                        !plugin.getConfig().getBoolean("display.combine-tag-flash-label"));
                plugin.saveConfig();
                manager.open(player, new MiscMenu(plugin, chatInput));
            }
            default -> {
            }
        }
    }
}
