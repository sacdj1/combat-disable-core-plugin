package dev.sacdj.scdcc;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.LinkedHashMap;
import java.util.Map;

public final class FamilyOverrideService implements FamilyOverrideApi {

    private final JavaPlugin plugin;

    public FamilyOverrideService(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public Map<String, Object> overridesFor(String sourceId) {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("overrides." + sourceId);
        if (section == null) {
            return Map.of();
        }
        // shallow only - each override key is a literal flat string (e.g.
        // "combat.duration-ms") stored directly as a map key in this
        // section, not a path to walk further into; every value here is a
        // plain scalar (boolean/number/string), never a nested section.
        Map<String, Object> result = new LinkedHashMap<>();
        for (String key : section.getKeys(false)) {
            result.put(key, section.get(key));
        }
        return result;
    }
}
