package org.example.indicators;

import dev.combatindicators.api.CombatIndicators;
import dev.combatindicators.api.IndicatorSettings;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Minimal host plugin showing the shaded library lifecycle.
 */
public final class ExamplePlugin extends JavaPlugin {

    private CombatIndicators indicators;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        ConfigurationSection config = getConfig().getConfigurationSection("combat-indicators");
        if (config == null) {
            throw new IllegalStateException("combat-indicators config section is missing");
        }

        indicators = CombatIndicators.create(this, IndicatorSettings.from(config));
        getLogger().info("Embedded combat indicators enabled.");
    }

    @Override
    public void onDisable() {
        if (indicators != null) {
            indicators.close();
        }
    }
}
