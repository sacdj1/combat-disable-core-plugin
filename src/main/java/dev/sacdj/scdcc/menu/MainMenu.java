package dev.sacdj.scdcc.menu;

import dev.sacdj.scdcc.util.ChatInputManager;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.java.JavaPlugin;

public final class MainMenu implements MenuScreen {

    private final JavaPlugin plugin;
    private final ChatInputManager chatInput;

    public MainMenu(JavaPlugin plugin, ChatInputManager chatInput) {
        this.plugin = plugin;
        this.chatInput = chatInput;
    }

    @Override
    public Inventory build(Player player) {
        ScdccMenuHolder holder = new ScdccMenuHolder(this);
        Inventory inv = Bukkit.createInventory(holder, 27, "SCDCC (Combat Disable/Cooldown Core)");
        for (int i = 0; i < 27; i++) {
            inv.setItem(i, MenuItems.filler());
        }
        inv.setItem(11, MenuItems.nav(Material.ARMOR_STAND, "Dummy",
                "Test-dummy spawn limits, health/regen, cheat-death.", "Shared across every SCDI-family product."));
        inv.setItem(12, MenuItems.nav(Material.DIAMOND_SWORD, "One-Shot",
                "Shared instant-kill detection/announcement/sound."));
        inv.setItem(13, MenuItems.nav(Material.OAK_SIGN, "Combined Display",
                "The shared title/separator/timer-smoothing that", "wraps every product's own actionbar fragment."));
        inv.setItem(14, MenuItems.nav(Material.NOTE_BLOCK, "Misc",
                "Combined-sound arbitration, team request timeout."));
        // shortcuts straight into each installed sibling product's OWN
        // menu - only shown for whichever of the three is actually
        // installed, so this row is empty on a server that only has
        // SCDCC itself plus one product. Opened by just running that
        // product's own /menu command as the player (see onClick) rather
        // than instantiating its MenuScreen directly - SCDCC has no
        // compile-time dependency on SCDI/SCDE/SCCI at all today, and
        // this keeps it that way instead of reversing the dependency
        // direction the whole family is built on.
        if (Bukkit.getPluginManager().isPluginEnabled("CombatDisabledItems")) {
            inv.setItem(20, MenuItems.nav(Material.FIREWORK_ROCKET, "Open SCDI Menu",
                    "Runs /scdi menu for you."));
        }
        if (Bukkit.getPluginManager().isPluginEnabled("CombatDisabledEffects")) {
            inv.setItem(21, MenuItems.nav(Material.POTION, "Open SCDE Menu",
                    "Runs /scde menu for you."));
        }
        if (Bukkit.getPluginManager().isPluginEnabled("CombatCooldownItems")) {
            inv.setItem(22, MenuItems.nav(Material.CLOCK, "Open SCCI Menu",
                    "Runs /scci menu for you."));
        }
        return inv;
    }

    @Override
    public void onClick(Player player, int slot, MenuManager manager) {
        if (slot == 20 || slot == 21 || slot == 22) {
            String command = switch (slot) {
                case 20 -> "scdi menu";
                case 21 -> "scde menu";
                default -> "scci menu";
            };
            player.closeInventory();
            player.performCommand(command);
            return;
        }
        MenuScreen next = switch (slot) {
            case 11 -> new DummyMenu(plugin, chatInput);
            case 12 -> new OneShotMenu(plugin, chatInput);
            case 13 -> new DisplayMenu(plugin, chatInput);
            case 14 -> new MiscMenu(plugin, chatInput);
            default -> null;
        };
        if (next != null) {
            manager.open(player, next);
        }
    }
}
